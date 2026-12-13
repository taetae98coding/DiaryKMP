@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.contact

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.contact.Contact
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.core.testing.contact.contact
import io.github.taetae98coding.diary.core.testing.contact.toListItem
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RemoveMemoContactUseCase
import io.github.taetae98coding.diary.library.coroutines.flow.INPUT_IDLE_DELAY
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class MemoContactViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-9133bfce-fb60-48f3-b50e-19c52879b177 선택 목록을 열지 않아도 선택할 수 있는 연락처 전체를 빈 검색어로 조회한다") {
            runTest(mainDispatcher) {
                val item = contact()
                val pageMemoSelectableContactUseCase = mockk<PageMemoSelectableContactUseCase>()
                every { pageMemoSelectableContactUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(listOf(item))))
                val viewModel = viewModel(pageMemoSelectableContactUseCase = pageMemoSelectableContactUseCase)

                val itemList = flowOf(viewModel.selectableContactPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe listOf(item)
                verify(exactly = 1) { pageMemoSelectableContactUseCase(parameter = "") }
            }
        }

        test("TC-aeaaf285-fa56-4843-9f4e-3245ff80c70b 연락처 입력에 저장된 연락처 연결이 표시된다") {
            runTest(mainDispatcher) {
                val connectedContact = contact()
                val otherContact = contact()
                val viewModel =
                    viewModel(
                        contactPagingFlow = flowOf(Result.success(PagingData.from(listOf(connectedContact, otherContact)))),
                        memoContactFlow = flowOf(Result.success(listOf(connectedContact))),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = listOf(connectedContact))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-f477fe87-b4f8-469e-9b25-1198beabe60a 다른 경로로 저장된 연락처 연결이 바뀌면 연락처 입력에 반영된다") {
            runTest(mainDispatcher) {
                val contact = contact()
                val memoContactFlow = MutableStateFlow(Result.success(emptyList<ContactListItem>()))
                val viewModel =
                    viewModel(
                        contactPagingFlow = flowOf(Result.success(PagingData.from(listOf(contact)))),
                        memoContactFlow = memoContactFlow,
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()

                    // 연결된 연락처가 없는 조회 결과는 초기 상태와 같으므로 새 항목이 방출되지 않는다.
                    viewModel.uiState.value shouldBe MemoContactInputUiState(selectedContactList = emptyList())

                    memoContactFlow.value = Result.success(listOf(contact))
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = listOf(contact))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-7df4a8c6-b54a-4f37-a21d-5867d648fcc0 연락처 연결 변경에 실패하면 별도 안내 없이 저장된 연결을 그대로 표시한다") {
            runTest(mainDispatcher) {
                val connectedContact = contact()
                val otherContact = contact()
                val addMemoContactUseCase = mockk<AddMemoContactUseCase>()
                coEvery { addMemoContactUseCase(any<AddMemoContactUseCase.Parameter>()) } returns Result.failure(IllegalStateException("save error"))
                val removeMemoContactUseCase = mockk<RemoveMemoContactUseCase>()
                coEvery { removeMemoContactUseCase(any<RemoveMemoContactUseCase.Parameter>()) } returns Result.failure(IllegalStateException("save error"))
                val viewModel =
                    viewModel(
                        contactPagingFlow = flowOf(Result.success(PagingData.from(listOf(connectedContact, otherContact)))),
                        memoContactFlow = flowOf(Result.success(listOf(connectedContact))),
                        addMemoContactUseCase = addMemoContactUseCase,
                        removeMemoContactUseCase = removeMemoContactUseCase,
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()

                    val savedUiState = expectMostRecentItem()
                    savedUiState shouldBe MemoContactInputUiState(selectedContactList = listOf(connectedContact))

                    viewModel.selectContact(contactId = otherContact.contact.id)
                    viewModel.unselectContact(contactId = connectedContact.contact.id)
                    advanceUntilIdle()

                    expectNoEvents()
                    viewModel.uiState.value shouldBe savedUiState
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-243ad55e-1b5b-40c0-8cfc-61ba99592ba8 삭제된 연락처는 선택한 것으로 표시하지 않는다") {
            runTest(mainDispatcher) {
                val deletedContact = contact()
                val memoContactFlow = MutableStateFlow(Result.success(listOf(deletedContact)))
                val viewModel = viewModel(memoContactFlow = memoContactFlow)

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = listOf(deletedContact))

                    memoContactFlow.value = Result.success(emptyList())
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = emptyList())
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-5d35b4ae-d9a7-4db3-b241-061c6ca6ce82 연락처가 복구되면 유지되어 있던 선택이 다시 나타난다") {
            runTest(mainDispatcher) {
                val contact = contact()
                val memoContactFlow = MutableStateFlow(Result.success(emptyList<ContactListItem>()))
                val viewModel = viewModel(memoContactFlow = memoContactFlow)

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()
                    viewModel.uiState.value shouldBe MemoContactInputUiState(selectedContactList = emptyList())

                    memoContactFlow.value = Result.success(listOf(contact))
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = listOf(contact))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-9247497c-5d3d-4945-9136-866ee3eb6c09 TC-e69bcc50-659e-402b-bbce-830b33d59b80 선택 목록이 준비되지 않아도 선택한 연락처를 표시한다") {
            runTest(mainDispatcher) {
                val connectedContact = contact()
                val viewModel =
                    viewModel(
                        contactPagingFlow = emptyFlow(),
                        memoContactFlow = flowOf(Result.success(listOf(connectedContact))),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = listOf(connectedContact))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("연락처 선택 목록 조회 결과를 그대로 전달한다") {
            runTest(mainDispatcher) {
                val contactList = List(2) { contact() }
                val viewModel = viewModel(contactPagingFlow = flowOf(Result.success(PagingData.from(contactList))))

                val itemList = flowOf(viewModel.contactPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe contactList
            }
        }

        test("연락처 선택 목록 조회에 실패하면 선택 상태만 그대로 표시한다") {
            runTest(mainDispatcher) {
                val connectedContact = contact()
                val viewModel =
                    viewModel(
                        contactPagingFlow = flowOf(Result.failure(IllegalStateException("contact error"))),
                        memoContactFlow = flowOf(Result.success(listOf(connectedContact))),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = listOf(connectedContact))
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("저장된 연락처 연결 조회에 실패하면 선택한 연락처가 없는 상태를 유지한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(memoContactFlow = flowOf(Result.failure(IllegalStateException("memo contact error"))))

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()

                    viewModel.uiState.value.selectedContactList
                        .shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-d8a15eeb-4fbb-4b78-b513-cce7e71db76b 연락처를 선택하면 그 메모와 연락처의 연결 추가를 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val contactId = Arb.kotlinUuid().next()
                val addMemoContactUseCase = mockk<AddMemoContactUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, addMemoContactUseCase = addMemoContactUseCase)

                viewModel.selectContact(contactId = contactId)
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoContactUseCase(AddMemoContactUseCase.Parameter(memoId = id, contactId = contactId)) }
            }
        }

        test("TC-58e3a6fc-fec5-48dd-ae63-a332532ae678 연락처 선택을 해제하면 그 메모와 연락처의 연결 제거를 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val contactId = Arb.kotlinUuid().next()
                val removeMemoContactUseCase = mockk<RemoveMemoContactUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, removeMemoContactUseCase = removeMemoContactUseCase)

                viewModel.unselectContact(contactId = contactId)
                advanceUntilIdle()

                coVerify(exactly = 1) { removeMemoContactUseCase(RemoveMemoContactUseCase.Parameter(memoId = id, contactId = contactId)) }
            }
        }

        test("TC-4e41e999-d7d8-43dc-a7d6-5525d55eccfb 앞선 연락처 연결 변경이 처리 중이어도 뒤이은 연락처 연결 변경을 처리한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val firstContactId = Arb.kotlinUuid().next()
                val secondContactId = Arb.kotlinUuid().next()
                val completion = CompletableDeferred<Result<Unit>>()
                val addMemoContactUseCase = mockk<AddMemoContactUseCase>()
                coEvery { addMemoContactUseCase(any()) } coAnswers { completion.await() }
                val viewModel = viewModel(id = id, addMemoContactUseCase = addMemoContactUseCase)

                viewModel.selectContact(contactId = firstContactId)
                runCurrent()
                viewModel.selectContact(contactId = secondContactId)
                runCurrent()
                completion.complete(Result.success(Unit))
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoContactUseCase(AddMemoContactUseCase.Parameter(memoId = id, contactId = firstContactId)) }
                coVerify(exactly = 1) { addMemoContactUseCase(AddMemoContactUseCase.Parameter(memoId = id, contactId = secondContactId)) }
            }
        }

        test("TC-5cb7fa61-7251-43d0-b0d9-b66a9afb557f 검색어가 바뀌면 새 검색어 기준으로 선택 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val allContactList = List(2) { contact() }
                val matchedContactList = listOf(allContactList.first())
                val pageMemoSelectableContactUseCase = mockk<PageMemoSelectableContactUseCase>()
                every { pageMemoSelectableContactUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(allContactList)))
                every { pageMemoSelectableContactUseCase(parameter = SEARCH_QUERY) } returns flowOf(Result.success(PagingData.from(matchedContactList)))
                val viewModel = viewModel(pageMemoSelectableContactUseCase = pageMemoSelectableContactUseCase)

                viewModel.contactPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allContactList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe matchedContactList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-3a355d5c-6acc-4813-a7b5-461fbd441eb0 입력하는 동안에는 다시 조회하지 않고 입력을 멈추면 마지막 검색어로 조회한다") {
            runTest(mainDispatcher) {
                val typingQuery = Arb.alphanumericString(prefix = "Typing").next()
                val searchQuery = Arb.alphanumericString(prefix = "Search").next()
                val pageMemoSelectableContactUseCase = mockk<PageMemoSelectableContactUseCase>()
                every { pageMemoSelectableContactUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.empty()))
                val viewModel = viewModel(pageMemoSelectableContactUseCase = pageMemoSelectableContactUseCase)

                viewModel.contactPagingData.test {
                    advanceUntilIdle()
                    viewModel.updateQuery(typingQuery)
                    advanceTimeBy(INPUT_IDLE_DELAY / 2)
                    viewModel.updateQuery(searchQuery)
                    advanceTimeBy(INPUT_IDLE_DELAY / 2)

                    verify(exactly = 0) { pageMemoSelectableContactUseCase(parameter = typingQuery) }
                    verify(exactly = 0) { pageMemoSelectableContactUseCase(parameter = searchQuery) }

                    advanceUntilIdle()

                    verify(exactly = 1) { pageMemoSelectableContactUseCase(parameter = searchQuery) }
                    verify(exactly = 0) { pageMemoSelectableContactUseCase(parameter = typingQuery) }
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-29cb9419-1930-4017-9c59-0b0b3c57a2ba 검색어를 비우거나 공백만 남기면 기다리지 않고 곧바로 반영한다") {
            listOf("", BLANK_QUERY).forEach { clearedQuery ->
                runTest(mainDispatcher) {
                    val requestedQueryList = mutableListOf<String>()
                    val pageMemoSelectableContactUseCase = mockk<PageMemoSelectableContactUseCase>()
                    every { pageMemoSelectableContactUseCase(parameter = any()) } answers {
                        requestedQueryList += firstArg<String>()
                        flowOf(Result.success(PagingData.empty()))
                    }
                    val viewModel = viewModel(pageMemoSelectableContactUseCase = pageMemoSelectableContactUseCase)

                    viewModel.contactPagingData.test {
                        viewModel.updateQuery(SEARCH_QUERY)
                        advanceUntilIdle()
                        requestedQueryList.last() shouldBe SEARCH_QUERY

                        viewModel.updateQuery(clearedQuery)
                        runCurrent()

                        requestedQueryList.last() shouldBe clearedQuery
                        cancelAndIgnoreRemainingEvents()
                    }
                }
            }
        }

        test("TC-073c5c69-bb62-4817-9055-1eb79103686f 검색어를 바꿔 다시 조회하다 실패하면 이전 연락처을 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val contactList = List(2) { contact() }
                val pageMemoSelectableContactUseCase = mockk<PageMemoSelectableContactUseCase>()
                every { pageMemoSelectableContactUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(contactList)))
                every { pageMemoSelectableContactUseCase(parameter = SEARCH_QUERY) } returns flowOf(Result.failure(IllegalStateException()))
                val viewModel = viewModel(pageMemoSelectableContactUseCase = pageMemoSelectableContactUseCase)

                viewModel.contactPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe contactList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-d8c8b522-d00e-4be8-a134-efb66f75449d 검색어를 바꿔도 연락처 입력에 표시하는 연락처는 그대로다") {
            runTest(mainDispatcher) {
                val connectedContactList = List(2) { contact() }
                val viewModel = viewModel(memoContactFlow = flowOf(Result.success(connectedContactList)))

                viewModel.uiState.test {
                    awaitItem() shouldBe MemoContactInputUiState()
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = connectedContactList)

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe MemoContactInputUiState(selectedContactList = connectedContactList, appliedQuery = SEARCH_QUERY)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("같은 Contact 선택이나 선택 해제가 진행 중일 때 다시 요청하면 한 번만 실행한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val contactId = Arb.kotlinUuid().next()
                val addMemoContactUseCase = mockk<AddMemoContactUseCase>(relaxed = true)
                val removeMemoContactUseCase = mockk<RemoveMemoContactUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, addMemoContactUseCase = addMemoContactUseCase, removeMemoContactUseCase = removeMemoContactUseCase)

                viewModel.selectContact(contactId = contactId)
                viewModel.selectContact(contactId = contactId)
                viewModel.unselectContact(contactId = contactId)
                viewModel.unselectContact(contactId = contactId)
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoContactUseCase(parameter = AddMemoContactUseCase.Parameter(memoId = id, contactId = contactId)) }
                coVerify(exactly = 1) { removeMemoContactUseCase(parameter = RemoveMemoContactUseCase.Parameter(memoId = id, contactId = contactId)) }
            }
        }
    }

    public companion object {
        private const val SEARCH_QUERY = "Wiki"
        private const val BLANK_QUERY = "   "

        private fun contact(): ContactListItem =
            Arb
                .contact()
                .next()
                .copy(
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                ).toListItem(nameQualifier = Arb.string().next())

        private fun viewModel(
            id: Uuid = Arb.kotlinUuid().next(),
            contactPagingFlow: Flow<Result<PagingData<ContactListItem>>> = emptyFlow(),
            memoContactFlow: Flow<Result<List<ContactListItem>>> = emptyFlow(),
            addMemoContactUseCase: AddMemoContactUseCase = mockk(relaxed = true),
            removeMemoContactUseCase: RemoveMemoContactUseCase = mockk(relaxed = true),
            pageMemoSelectableContactUseCase: PageMemoSelectableContactUseCase =
                mockk<PageMemoSelectableContactUseCase>().apply {
                    every { this@apply(parameter = any()) } returns contactPagingFlow
                },
        ): MemoContactViewModel {
            val getMemoContactUseCase = mockk<GetMemoContactUseCase>()
            every { getMemoContactUseCase(any()) } returns memoContactFlow

            return MemoContactViewModel(
                id = id,
                pageMemoSelectableContactUseCase = pageMemoSelectableContactUseCase,
                getMemoContactUseCase = getMemoContactUseCase,
                addMemoContactUseCase = addMemoContactUseCase,
                removeMemoContactUseCase = removeMemoContactUseCase,
            )
        }
    }
}
