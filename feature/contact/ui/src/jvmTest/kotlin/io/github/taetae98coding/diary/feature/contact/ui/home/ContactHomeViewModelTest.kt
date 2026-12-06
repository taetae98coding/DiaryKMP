@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.contact.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.contact.ContactListEffect
import io.github.taetae98coding.diary.core.model.contact.Contact
import io.github.taetae98coding.diary.core.model.contact.ContactDetail
import io.github.taetae98coding.diary.core.model.contact.ContactFilter
import io.github.taetae98coding.diary.core.model.contact.ContactFilterExistence
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.testing.contact.contactDetail
import io.github.taetae98coding.diary.core.testing.contact.toListItem
import io.github.taetae98coding.diary.domain.contact.usecase.DeleteContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.PageContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.RestoreContactUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ContactHomeViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-ae158c85-2169-44b2-8ac6-954c26974660 조회한 연락처 페이지를 그대로 노출한다") {
            runTest(mainDispatcher) {
                val contactList = listOf(contact(), contact())
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(contactList))))

                flowOf(viewModel.contactPagingData.first()).asSnapshot() shouldBe contactList
            }
        }

        test("TC-9c2309f9-b843-4de1-adb0-fa01300765e7 연락처 페이지 조회에 실패하면 빈 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.failure(IllegalStateException()))),
                    )

                flowOf(viewModel.contactPagingData.first()).asSnapshot().shouldBeEmpty()
            }
        }

        test("TC-132ea7e0-fc17-4feb-a89a-444bce49f3a5 저장된 연락처가 바뀌면 바뀐 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val beforeContactList = listOf(contact())
                val afterContactList = listOf(contact(), contact())
                val contactListFlow = MutableStateFlow(Result.success(beforeContactList))
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase(contactListFlow = contactListFlow))

                viewModel.contactPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe beforeContactList

                    contactListFlow.value = Result.success(afterContactList)

                    flowOf(awaitItem()).asSnapshot() shouldBe afterContactList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-f35bfa00-566f-40a9-9aa6-3723af9465b6 연락처가 새로 저장되면 별도 조작 없이 목록에 나타난다") {
            runTest(mainDispatcher) {
                val shownContactList = listOf(contact())
                val addedContact = contact()
                val contactListFlow = MutableStateFlow(Result.success(shownContactList))
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase(contactListFlow = contactListFlow))

                viewModel.contactPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe shownContactList

                    contactListFlow.value = Result.success(shownContactList + addedContact)

                    flowOf(awaitItem()).asSnapshot() shouldContain addedContact
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("처음 정렬은 이름순이다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(emptyList()))))

                viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.NAME)
            }
        }

        test("TC-2b544859-ade8-4e3d-9fa1-8e260fc0a5b2 정렬을 바꾸면 그 정렬로 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val nameContactList = listOf(contact(), contact())
                val recentlyUpdatedContactList = listOf(contact(), contact())
                val pageContactUseCase = mockk<PageContactUseCase>()
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = ContactFilter())) } returns flowOf(Result.success(PagingData.from(nameContactList)))
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.RECENTLY_UPDATED, filter = ContactFilter())) } returns
                    flowOf(Result.success(PagingData.from(recentlyUpdatedContactList)))
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase)
                collectUiState(viewModel)

                viewModel.contactPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe nameContactList

                    viewModel.select(sort = ListSort.RECENTLY_UPDATED)

                    flowOf(awaitItem()).asSnapshot() shouldBe recentlyUpdatedContactList
                    viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-da6da799-9cd6-4577-a51a-2231c6c1a828 처음에는 세 축이 모두 전체이고 거르지 않는 조건으로 조회한다") {
            runTest(mainDispatcher) {
                val contactList = listOf(contact(), contact())
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(contactList))))

                viewModel.filterUiState.value shouldBe ContactHomeFilterUiState(filter = ContactFilter(birthday = ContactFilterExistence.ALL, birthYear = ContactFilterExistence.ALL, phoneNumber = ContactFilterExistence.ALL))
                viewModel.filterUiState.value.isApplied shouldBe false
                flowOf(viewModel.contactPagingData.first()).asSnapshot() shouldBe contactList
            }
        }

        test("TC-b1b5fded-b545-4d4c-ad99-259ee2f08e9e 유무 필터를 바꾸면 바뀐 기준으로 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val allContactList = listOf(contact(), contact())
                val birthdayContactList = listOf(contact())
                val phoneNumberContactList = listOf(contact())
                val birthdayFilter = ContactFilter(birthday = ContactFilterExistence.EXIST)
                val bothFilter = birthdayFilter.copy(phoneNumber = ContactFilterExistence.NOT_EXIST)
                val allAxisFilter = bothFilter.copy(birthYear = ContactFilterExistence.NOT_EXIST)
                val allAxisContactList = listOf(contact())
                val pageContactUseCase = mockk<PageContactUseCase>()
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = ContactFilter())) } returns
                    flowOf(Result.success(PagingData.from(allContactList)))
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = birthdayFilter)) } returns
                    flowOf(Result.success(PagingData.from(birthdayContactList)))
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = bothFilter)) } returns
                    flowOf(Result.success(PagingData.from(phoneNumberContactList)))
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = allAxisFilter)) } returns
                    flowOf(Result.success(PagingData.from(allAxisContactList)))
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase)
                collectUiState(viewModel)

                viewModel.contactPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allContactList

                    viewModel.setBirthdayExistence(existence = ContactFilterExistence.EXIST)

                    flowOf(awaitItem()).asSnapshot() shouldBe birthdayContactList
                    viewModel.filterUiState.value shouldBe ContactHomeFilterUiState(filter = birthdayFilter)

                    viewModel.setPhoneNumberExistence(existence = ContactFilterExistence.NOT_EXIST)

                    flowOf(awaitItem()).asSnapshot() shouldBe phoneNumberContactList
                    viewModel.filterUiState.value shouldBe ContactHomeFilterUiState(filter = bothFilter)

                    viewModel.setBirthYearExistence(existence = ContactFilterExistence.NOT_EXIST)

                    flowOf(awaitItem()).asSnapshot() shouldBe allAxisContactList
                    viewModel.filterUiState.value shouldBe ContactHomeFilterUiState(filter = allAxisFilter)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("유무 필터를 바꿔도 고른 정렬은 그대로 조회 조건에 남는다") {
            runTest(mainDispatcher) {
                val contactList = listOf(contact())
                val filter = ContactFilter(phoneNumber = ContactFilterExistence.EXIST)
                val pageContactUseCase = mockk<PageContactUseCase>()
                every { pageContactUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.empty()))
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.RECENTLY_UPDATED, filter = filter)) } returns
                    flowOf(Result.success(PagingData.from(contactList)))
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase)

                viewModel.select(sort = ListSort.RECENTLY_UPDATED)
                viewModel.setPhoneNumberExistence(existence = ContactFilterExistence.EXIST)

                flowOf(viewModel.contactPagingData.first()).asSnapshot() shouldBe contactList
            }
        }

        test("TC-852f29ae-df6e-48e7-9930-771159a3ee43 현재 사용자 계정이 바뀌어 목록이 다시 조회되어도 유무 필터 선택을 유지한다") {
            runTest(mainDispatcher) {
                val filter = ContactFilter(birthday = ContactFilterExistence.EXIST)
                val beforeAccountContactList = listOf(contact())
                val afterAccountContactList = listOf(contact())
                val accountContactListFlow = MutableStateFlow(beforeAccountContactList)
                val pageContactUseCase = mockk<PageContactUseCase>()
                every { pageContactUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.empty()))
                every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = filter)) } returns
                    accountContactListFlow.map { contactList -> Result.success(PagingData.from(contactList)) }
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase)
                collectUiState(viewModel)
                viewModel.setBirthdayExistence(existence = ContactFilterExistence.EXIST)

                viewModel.contactPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe beforeAccountContactList

                    accountContactListFlow.value = afterAccountContactList

                    flowOf(awaitItem()).asSnapshot() shouldBe afterAccountContactList
                    viewModel.filterUiState.value shouldBe ContactHomeFilterUiState(filter = filter)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-3ad9d1cc-6efd-461c-b44e-d53ffc2d4c9b 축 중 하나라도 전체가 아니면 필터가 적용된 상태다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(emptyList()))))
                collectUiState(viewModel)

                viewModel.setBirthdayExistence(existence = ContactFilterExistence.EXIST)
                runCurrent()
                viewModel.filterUiState.value.isApplied shouldBe true

                viewModel.setBirthdayExistence(existence = ContactFilterExistence.ALL)
                runCurrent()
                viewModel.filterUiState.value.isApplied shouldBe false

                viewModel.setPhoneNumberExistence(existence = ContactFilterExistence.NOT_EXIST)
                runCurrent()
                viewModel.filterUiState.value.isApplied shouldBe true

                viewModel.setPhoneNumberExistence(existence = ContactFilterExistence.ALL)
                viewModel.setBirthYearExistence(existence = ContactFilterExistence.EXIST)
                runCurrent()
                viewModel.filterUiState.value.isApplied shouldBe true
                viewModel.filterUiState.value.filter shouldBe ContactFilter(birthYear = ContactFilterExistence.EXIST)
            }
        }

        test("TC-5d4e393d-6131-429f-b5e2-cfd4cbe29838 삭제에 성공하면 그 연락처의 삭제를 요청하고 삭제 안내를 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteContactUseCase = mockk<DeleteContactUseCase>()
                coEvery { deleteContactUseCase(parameter = id) } returns Result.success(1)
                val viewModel =
                    viewModel(
                        pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(emptyList()))),
                        deleteContactUseCase = deleteContactUseCase,
                    )

                viewModel.effect.test {
                    viewModel.delete(id = id)

                    awaitItem() shouldBe ContactListEffect.Deleted(id = id)
                    expectNoEvents()
                }
                coVerify(exactly = 1) { deleteContactUseCase(parameter = id) }
            }
        }

        test("TC-7e085cf9-e371-4800-85f8-51a792c67ec1 삭제가 저장되지 못하면 삭제 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteContactUseCase = mockk<DeleteContactUseCase>()
                coEvery { deleteContactUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel =
                    viewModel(
                        pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(emptyList()))),
                        deleteContactUseCase = deleteContactUseCase,
                    )

                viewModel.effect.test {
                    viewModel.delete(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-ce0d1dc4-4bbc-4542-ade4-18e84ed6f8ea 실행 취소를 저장하지 못하면 별도 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreContactUseCase = mockk<RestoreContactUseCase>()
                coEvery { restoreContactUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel =
                    viewModel(
                        pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(emptyList()))),
                        restoreContactUseCase = restoreContactUseCase,
                    )

                viewModel.effect.test {
                    viewModel.restore(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
                coVerify(exactly = 1) { restoreContactUseCase(parameter = id) }
            }
        }

        test("TC-0fbd9855-5efc-4878-8311-9912d98cced0 실행 취소하면 그 연락처의 삭제를 되돌리는 요청을 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreContactUseCase = mockk<RestoreContactUseCase>()
                coEvery { restoreContactUseCase(parameter = id) } returns Result.success(1)
                val viewModel =
                    viewModel(
                        pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(emptyList()))),
                        restoreContactUseCase = restoreContactUseCase,
                    )

                viewModel.restore(id = id)
                advanceUntilIdle()

                coVerify(exactly = 1) { restoreContactUseCase(parameter = id) }
            }
        }
        test("TC-5d4e393d-6131-429f-b5e2-cfd4cbe29838 같은 연락처의 삭제나 실행 취소가 진행 중일 때 다시 요청하면 한 번만 실행한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val gate = CompletableDeferred<Unit>()
                val deleteContactUseCase = mockk<DeleteContactUseCase>()
                coEvery { deleteContactUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val restoreContactUseCase = mockk<RestoreContactUseCase>()
                coEvery { restoreContactUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val viewModel =
                    viewModel(
                        pageContactUseCase = pageContactUseCase(contactListFlow = flowOf(Result.success(emptyList()))),
                        deleteContactUseCase = deleteContactUseCase,
                        restoreContactUseCase = restoreContactUseCase,
                    )

                viewModel.delete(id = id)
                viewModel.delete(id = id)
                viewModel.restore(id = id)
                viewModel.restore(id = id)
                runCurrent()
                gate.complete(Unit)
                advanceUntilIdle()

                coVerify(exactly = 1) { deleteContactUseCase(parameter = id) }
                coVerify(exactly = 1) { restoreContactUseCase(parameter = id) }
            }
        }
    }

    private companion object {
        // UiState는 화면이 구독하는 동안만 갱신되므로, 화면처럼 구독해 둔 채로 값을 읽는다.
        private fun TestScope.collectUiState(viewModel: ContactHomeViewModel) {
            backgroundScope.launch { viewModel.sortUiState.collect {} }
            backgroundScope.launch { viewModel.filterUiState.collect {} }
        }

        private fun viewModel(
            pageContactUseCase: PageContactUseCase,
            deleteContactUseCase: DeleteContactUseCase = mockk(),
            restoreContactUseCase: RestoreContactUseCase = mockk(),
        ): ContactHomeViewModel =
            ContactHomeViewModel(
                savedStateHandle = SavedStateHandle(),
                pageContactUseCase = pageContactUseCase,
                deleteContactUseCase = deleteContactUseCase,
                restoreContactUseCase = restoreContactUseCase,
            )

        private fun pageContactUseCase(contactListFlow: Flow<Result<List<ContactListItem>>>): PageContactUseCase {
            val pageContactUseCase = mockk<PageContactUseCase>()
            every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = ContactFilter())) } returns
                contactListFlow.map { result -> result.map { contactList -> PagingData.from(contactList) } }

            return pageContactUseCase
        }

        private fun contact(): ContactListItem {
            val detail = Arb.contactDetail().next()

            return Contact(
                id = Uuid.random(),
                detail = detail,
                isFavorite = false,
                isDeleted = false,
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            ).toListItem(nameQualifier = Arb.string().next())
        }
    }
}
