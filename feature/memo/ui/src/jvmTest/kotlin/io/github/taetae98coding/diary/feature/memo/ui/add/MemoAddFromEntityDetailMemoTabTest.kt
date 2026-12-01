@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.core.model.contact.Contact
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.core.model.memo.MemoDetail
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.core.testing.contact.contact
import io.github.taetae98coding.diary.core.testing.contact.toListItem
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.core.testing.place.place
import io.github.taetae98coding.diary.core.testing.web.web
import io.github.taetae98coding.diary.domain.contact.usecase.GetSelectedContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableContactUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableWebUseCase
import io.github.taetae98coding.diary.domain.place.usecase.GetSelectedPlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.PagePlaceUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.domain.web.usecase.GetSelectedWebUseCase
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.uuid.Uuid

class MemoAddFromEntityDetailMemoTabTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        placeTests()
        webTests()
        contactTests()
    }

    private fun placeTests() {
        test("TC-6f59b96e-2d9e-4fa9-bd81-5feb25bd6bf1 대상 장소를 장소 카드에 선택하고 시작하며 저장 전까지 해제하거나 더 선택할 수 있다") {
            runTest(mainDispatcher) {
                val target = Arb.place(isDeleted = false).next()
                val other = Arb.place(isDeleted = false).next()
                val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialPlaceId = target.id), placeList = listOf(target, other))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.place.uiState.value.selectedPlaceList shouldBe listOf(target)
                memoAdd.tag.uiState.value.selectedTagList
                    .shouldBeEmpty()
                memoAdd.web.uiState.value.selectedWebList
                    .shouldBeEmpty()
                memoAdd.contact.uiState.value.selectedContactList
                    .shouldBeEmpty()

                memoAdd.place.selectPlace(placeId = other.id)
                advanceUntilIdle()
                memoAdd.place.uiState.value.selectedPlaceList shouldContainExactlyInAnyOrder listOf(target, other)

                memoAdd.place.unselectPlace(placeId = target.id)
                advanceUntilIdle()
                memoAdd.place.uiState.value.selectedPlaceList shouldBe listOf(other)
            }
        }

        test("TC-606725ba-03de-4e63-9ef2-d6c0299ecc9d 삭제된 대상 장소는 장소 카드에 선택된 것으로 표시하지 않는다") {
            runTest(mainDispatcher) {
                val deletedTarget = Arb.place(isDeleted = false).next()
                // 삭제된 장소는 선택한 장소로 조회되지 않는다.
                val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialPlaceId = deletedTarget.id), placeList = listOf(Arb.place(isDeleted = false).next()))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.place.uiState.value.selectedPlaceList
                    .shouldBeEmpty()
            }
        }

        test("TC-ba1aa217-e2f4-482d-9cba-f4e9d21e82ac TC-8bc7e7d0-9705-4bf2-ad5b-c7233fa2d634 대상 장소 하나만 선택하고 태그·웹·연락처·기간과 대표 태그는 없이 시작한다") {
            runTest(mainDispatcher) {
                val target = Arb.place(isDeleted = false).next()
                val key = MemoAddNavKey(initialPlaceId = target.id)
                val memoAdd = MemoAddSelection(key = key, placeList = listOf(target))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.assertOnlyTargetSelected(key = key)
                memoAdd.place.currentSelection().placeIdSet shouldBe setOf(target.id)
            }
        }

        test("TC-4b6e31e6-fadd-47fe-984d-407ffbf38b3b 저장 시점의 장소 선택을 그대로 저장 요청에 담는다") {
            runTest(mainDispatcher) {
                val placeA = Arb.place(isDeleted = false).next()
                val placeB = Arb.place(isDeleted = false).next()
                val finalSelectionList = listOf(setOf(placeA.id), setOf(placeA.id, placeB.id), setOf(placeB.id), emptySet())

                finalSelectionList.forEach { finalSelection ->
                    val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialPlaceId = placeA.id), placeList = listOf(placeA, placeB))
                    (finalSelection - placeA.id).forEach { id -> memoAdd.place.selectPlace(placeId = id) }
                    if (placeA.id !in finalSelection) memoAdd.place.unselectPlace(placeId = placeA.id)
                    memoAdd.save()
                    advanceUntilIdle()

                    coVerify(exactly = 1) { memoAdd.addMemoUseCase(match<AddMemoUseCase.Parameter> { parameter -> parameter.placeIdSet == finalSelection }) }
                }
            }
        }
    }

    private fun webTests() {
        test("TC-fd8a0c6a-7734-4dd3-9442-17b0ae73d9cd 대상 웹 항목을 웹 입력에 선택하고 시작하며 저장 전까지 해제하거나 더 선택할 수 있다") {
            runTest(mainDispatcher) {
                val target = Arb.web(isDeleted = false).next()
                val other = Arb.web(isDeleted = false).next()
                val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialWebId = target.id), webList = listOf(target, other))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.web.uiState.value.selectedWebList shouldBe listOf(target)
                memoAdd.tag.uiState.value.selectedTagList
                    .shouldBeEmpty()
                memoAdd.contact.uiState.value.selectedContactList
                    .shouldBeEmpty()
                memoAdd.place.uiState.value.selectedPlaceList
                    .shouldBeEmpty()

                memoAdd.web.selectWeb(webId = other.id)
                advanceUntilIdle()
                memoAdd.web.uiState.value.selectedWebList shouldContainExactlyInAnyOrder listOf(target, other)

                memoAdd.web.unselectWeb(webId = target.id)
                advanceUntilIdle()
                memoAdd.web.uiState.value.selectedWebList shouldBe listOf(other)
            }
        }

        test("TC-e7c246db-17a7-421a-804a-493958da34b5 삭제된 대상 웹 항목은 웹 입력에 선택된 것으로 표시하지 않는다") {
            runTest(mainDispatcher) {
                val deletedTarget = Arb.web(isDeleted = true).next()
                // 선택한 웹 항목 조회는 삭제된 웹 항목을 돌려주지 않는다.
                val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialWebId = deletedTarget.id), webList = listOf(Arb.web(isDeleted = false).next()))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.web.uiState.value.selectedWebList
                    .shouldBeEmpty()
            }
        }

        test("TC-c39950e3-402c-4129-83de-ca5badd8848a TC-8bc7e7d0-9705-4bf2-ad5b-c7233fa2d634 대상 웹 항목 하나만 선택하고 태그·연락처·장소·기간과 대표 태그는 없이 시작한다") {
            runTest(mainDispatcher) {
                val target = Arb.web(isDeleted = false).next()
                val key = MemoAddNavKey(initialWebId = target.id)
                val memoAdd = MemoAddSelection(key = key, webList = listOf(target))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.assertOnlyTargetSelected(key = key)
                memoAdd.web.currentSelection().webIdSet shouldBe setOf(target.id)
            }
        }

        test("TC-cea9cb67-7465-4846-bcac-12652d0c07d0 저장 시점의 웹 항목 선택을 그대로 저장 요청에 담는다") {
            runTest(mainDispatcher) {
                val webA = Arb.web(isDeleted = false).next()
                val webB = Arb.web(isDeleted = false).next()
                val finalSelectionList = listOf(setOf(webA.id), setOf(webA.id, webB.id), setOf(webB.id), emptySet())

                finalSelectionList.forEach { finalSelection ->
                    val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialWebId = webA.id), webList = listOf(webA, webB))
                    (finalSelection - webA.id).forEach { id -> memoAdd.web.selectWeb(webId = id) }
                    if (webA.id !in finalSelection) memoAdd.web.unselectWeb(webId = webA.id)
                    memoAdd.save()
                    advanceUntilIdle()

                    coVerify(exactly = 1) { memoAdd.addMemoUseCase(match<AddMemoUseCase.Parameter> { parameter -> parameter.webIdSet == finalSelection }) }
                }
            }
        }
    }

    private fun contactTests() {
        test("TC-384dc31a-dc4d-43b0-b285-5ec7354181d1 대상 연락처를 연락처 입력에 선택하고 시작하며 저장 전까지 해제하거나 더 선택할 수 있다") {
            runTest(mainDispatcher) {
                val target = Arb.activeContactListItem().next()
                val other = Arb.activeContactListItem().next()
                val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialContactId = target.contact.id), contactList = listOf(target, other))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.contact.uiState.value.selectedContactList shouldBe listOf(target)
                memoAdd.tag.uiState.value.selectedTagList
                    .shouldBeEmpty()
                memoAdd.web.uiState.value.selectedWebList
                    .shouldBeEmpty()
                memoAdd.place.uiState.value.selectedPlaceList
                    .shouldBeEmpty()

                memoAdd.contact.selectContact(contactId = other.contact.id)
                advanceUntilIdle()
                memoAdd.contact.uiState.value.selectedContactList shouldContainExactlyInAnyOrder listOf(target, other)

                memoAdd.contact.unselectContact(contactId = target.contact.id)
                advanceUntilIdle()
                memoAdd.contact.uiState.value.selectedContactList shouldBe listOf(other)
            }
        }

        test("TC-79af9cba-6ea5-46f8-881d-cdae99eb6031 삭제된 대상 연락처는 연락처 입력에 선택된 것으로 표시하지 않는다") {
            runTest(mainDispatcher) {
                val deletedTarget = Arb.activeContactListItem().next()
                val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialContactId = deletedTarget.contact.id), contactList = listOf(Arb.activeContactListItem().next()))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.contact.uiState.value.selectedContactList
                    .shouldBeEmpty()
            }
        }

        test("TC-605f9748-549b-4105-9b20-584023ccf772 TC-8bc7e7d0-9705-4bf2-ad5b-c7233fa2d634 대상 연락처 하나만 선택하고 태그·웹·장소·기간과 대표 태그는 없이 시작한다") {
            runTest(mainDispatcher) {
                val target = Arb.activeContactListItem().next()
                val key = MemoAddNavKey(initialContactId = target.contact.id)
                val memoAdd = MemoAddSelection(key = key, contactList = listOf(target))
                memoAdd.collect(this)
                advanceUntilIdle()

                memoAdd.assertOnlyTargetSelected(key = key)
                memoAdd.contact.currentSelection().contactIdSet shouldBe setOf(target.contact.id)
            }
        }

        test("TC-f4e12382-db96-4fe5-9c0d-a27cc28cc8f6 저장 시점의 연락처 선택을 그대로 저장 요청에 담는다") {
            runTest(mainDispatcher) {
                val contactA = Arb.activeContactListItem().next()
                val contactB = Arb.activeContactListItem().next()
                val finalSelectionList = listOf(setOf(contactA.contact.id), setOf(contactA.contact.id, contactB.contact.id), setOf(contactB.contact.id), emptySet())

                finalSelectionList.forEach { finalSelection ->
                    val memoAdd = MemoAddSelection(key = MemoAddNavKey(initialContactId = contactA.contact.id), contactList = listOf(contactA, contactB))
                    (finalSelection - contactA.contact.id).forEach { id -> memoAdd.contact.selectContact(contactId = id) }
                    if (contactA.contact.id !in finalSelection) memoAdd.contact.unselectContact(contactId = contactA.contact.id)
                    memoAdd.save()
                    advanceUntilIdle()

                    coVerify(exactly = 1) { memoAdd.addMemoUseCase(match<AddMemoUseCase.Parameter> { parameter -> parameter.contactIdSet == finalSelection }) }
                }
            }
        }
    }

    /**
     * MemoAdd 화면이 화면 키로 만드는 선택 입력들과 저장 요청을 한데 묶는다. 선택한 항목 조회는 선택할 수 있는 항목 가운데 요청한 ID의 항목만 돌려준다.
     */
    private class MemoAddSelection(
        val key: MemoAddNavKey,
        placeList: List<Place> = emptyList(),
        webList: List<Web> = emptyList(),
        contactList: List<ContactListItem> = emptyList(),
    ) {
        val addMemoUseCase: AddMemoUseCase =
            mockk<AddMemoUseCase>().apply {
                coEvery { this@apply(any<AddMemoUseCase.Parameter>()) } returns Result.success(Arb.kotlinUuid().next())
            }

        val add: MemoAddViewModel = MemoAddViewModel(addMemoUseCase = addMemoUseCase)

        val tag: MemoAddTagViewModel =
            MemoAddTagViewModel(
                savedStateHandle = SavedStateHandle(),
                initialPrimaryTagId = key.primaryTagId,
                pageTagUseCase = mockk<PageTagUseCase>().apply { every { this@apply(parameter = any()) } returns emptyFlow() },
                getSelectedTagUseCase =
                    mockk<GetSelectedTagUseCase>().apply {
                        every { this@apply(parameter = any()) } returns flowOf(Result.success(emptyList()))
                    },
            )

        val place: MemoAddPlaceViewModel =
            MemoAddPlaceViewModel(
                savedStateHandle = SavedStateHandle(),
                initialPlaceId = key.initialPlaceId,
                pagePlaceUseCase = mockk<PagePlaceUseCase>().apply { every { this@apply(parameter = any()) } returns emptyFlow() },
                getSelectedPlaceUseCase =
                    mockk<GetSelectedPlaceUseCase>().apply {
                        every { this@apply(parameter = any()) } answers {
                            val idSet = firstArg<Set<Uuid>>()
                            flowOf(Result.success(placeList.filter { value -> value.id in idSet }))
                        }
                    },
            )

        val web: MemoAddWebViewModel =
            MemoAddWebViewModel(
                savedStateHandle = SavedStateHandle(),
                initialWebId = key.initialWebId,
                pageMemoSelectableWebUseCase = mockk<PageMemoSelectableWebUseCase>().apply { every { this@apply(parameter = any()) } returns emptyFlow() },
                getSelectedWebUseCase =
                    mockk<GetSelectedWebUseCase>().apply {
                        every { this@apply(parameter = any()) } answers {
                            val idSet = firstArg<Set<Uuid>>()
                            flowOf(Result.success(webList.filter { value -> value.id in idSet }))
                        }
                    },
            )

        val contact: MemoAddContactViewModel =
            MemoAddContactViewModel(
                savedStateHandle = SavedStateHandle(),
                initialContactId = key.initialContactId,
                pageMemoSelectableContactUseCase = mockk<PageMemoSelectableContactUseCase>().apply { every { this@apply(parameter = any()) } returns emptyFlow() },
                getSelectedContactUseCase =
                    mockk<GetSelectedContactUseCase>().apply {
                        every { this@apply(parameter = any()) } answers {
                            val idSet = firstArg<Set<Uuid>>()
                            flowOf(Result.success(contactList.filter { value -> value.contact.id in idSet }))
                        }
                    },
            )

        // 선택 상태는 구독자가 있을 때 만들어지므로 검증 동안 수집을 유지한다.
        fun collect(scope: TestScope) {
            scope.backgroundScope.launch { tag.uiState.collect() }
            scope.backgroundScope.launch { place.uiState.collect() }
            scope.backgroundScope.launch { web.uiState.collect() }
            scope.backgroundScope.launch { contact.uiState.collect() }
        }

        // MemoAdd 화면의 저장은 각 선택 입력이 보관한 선택을 모아 한 번에 요청한다.
        fun save() {
            add.add(
                detail = Arb.memoDetail().next().copy(title = "title-${Arb.string().next()}"),
                tagSelection = tag.currentSelection(),
                webIdSet = web.currentSelection().webIdSet,
                contactIdSet = contact.currentSelection().contactIdSet,
                placeIdSet = place.currentSelection().placeIdSet,
            )
        }

        fun assertOnlyTargetSelected(key: MemoAddNavKey) {
            tag.uiState.value.selectedTagList
                .shouldBeEmpty()
            tag.uiState.value.primaryTagId
                .shouldBeNull()
            tag
                .currentSelection()
                .tagIdSet
                .shouldBeEmpty()
            key.initialDateRange.shouldBeNull()
            listOf(place.currentSelection().placeIdSet, web.currentSelection().webIdSet, contact.currentSelection().contactIdSet).sumOf { idSet -> idSet.size } shouldBe 1
        }
    }
}

private fun Arb.Companion.activeContactListItem(): Arb<ContactListItem> = Arb.contact().map { contact -> contact.copy(isDeleted = false).toListItem() }
