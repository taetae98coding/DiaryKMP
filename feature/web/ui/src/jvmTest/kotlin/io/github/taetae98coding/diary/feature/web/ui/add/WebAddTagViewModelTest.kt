@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.web.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.library.coroutines.flow.INPUT_IDLE_DELAY
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.uuid.Uuid

class WebAddTagViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-275e3447-faf3-4877-861a-c88b99f5dc75 선택 목록을 열지 않아도 목록에 나타낼 태그 전체를 빈 검색어로 조회한다") {
            runTest(mainDispatcher) {
                val item = tag()
                val useCase = mockk<PageTagUseCase>()
                every { useCase(parameter = "") } returns flowOf(Result.success(PagingData.from(listOf(item))))
                val viewModel = EntityAddTagViewModel(savedStateHandle = SavedStateHandle(), initialTagId = null, pageTagUseCase = useCase, getSelectedTagUseCase = mockk(relaxed = true))

                val itemList = flowOf(viewModel.selectableTagPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe listOf(item)
                verify(exactly = 1) { useCase(parameter = "") }
            }
        }

        test("TC-1f7abc2c-d694-4f46-be86-7ea3ce9a83bf 초기 태그가 없으면 태그를 하나도 고르지 않은 상태로 시작한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(initialTagId = null)

                viewModel.selectionUiState.value.tagIdSet
                    .shouldBeEmpty()
            }
        }

        test("TC-479957d3-8ce6-49fd-9ead-e1d414718bf1 고른 태그는 선택 상태로만 반영된다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(initialTagId = null, selectedTagList = listOf(tag))

                backgroundScope.launch { viewModel.selectionUiState.collect() }
                viewModel.add(tagId = tag.id)
                advanceUntilIdle()

                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(tag.id)
                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().tagList shouldBe listOf(tag)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-eba5daa8-8d3e-4003-9b60-82720604c453 연결된 태그의 해제를 요청하면 선택에서 빠진다") {
            runTest(mainDispatcher) {
                val firstTag = tag()
                val secondTag = tag()
                val viewModel = viewModel(initialTagId = null)

                backgroundScope.launch { viewModel.selectionUiState.collect() }
                viewModel.add(tagId = firstTag.id)
                viewModel.add(tagId = secondTag.id)
                viewModel.remove(tagId = firstTag.id)
                advanceUntilIdle()

                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(secondTag.id)
            }
        }

        test("TC-cd13a80c-3c6b-42a4-8f18-ee542e37eac9 초기 태그가 있으면 그 태그를 고른 상태로 시작한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(initialTagId = tag.id, selectedTagList = listOf(tag))

                backgroundScope.launch { viewModel.selectionUiState.collect() }
                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(tag.id)

                viewModel.uiState.test {
                    awaitItem().tagList.shouldBeEmpty()
                    awaitItem().tagList shouldBe listOf(tag)
                    cancelAndIgnoreRemainingEvents()
                }

                val otherTag = tag()
                viewModel.add(tagId = otherTag.id)
                advanceUntilIdle()
                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(tag.id, otherTag.id)

                viewModel.remove(tagId = tag.id)
                advanceUntilIdle()
                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(otherTag.id)
            }
        }

        test("TC-2355ae81-e9cb-4203-86cb-23b6bbca72f6 TC-ca3c3ae8-e1a0-4f98-942a-f044f063ee8b 표시 기준에서 빠진 태그는 제외된 것으로 표시되지만 선택은 남아 있다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(initialTagId = tag.id, selectedTagList = emptyList())

                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(tag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().tagList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-ef341fba-ece0-44e0-a0a4-21dbeaa96dbb TC-8b85f5ae-dd5e-4598-b6e8-78d9a31ec096 고른 뒤 완료되거나 삭제된 태그는 제외된 것으로 표시되고 선택에는 남는다") {
            listOf<(Tag) -> Tag>(
                { value -> value.copy(isFinished = true) },
                { value -> value.copy(isDeleted = true) },
            ).forEach { change ->
                runTest(mainDispatcher) {
                    val tag = tag()
                    val storedTag = MutableStateFlow(tag)
                    val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
                    every { getSelectedTagUseCase(parameter = any()) } answers {
                        val idSet = firstArg<Set<Uuid>>()
                        storedTag.map { value ->
                            Result.success(listOf(value).filter { selected -> selected.id in idSet && !selected.isFinished && !selected.isDeleted })
                        }
                    }
                    val viewModel =
                        EntityAddTagViewModel(
                            savedStateHandle = SavedStateHandle(),
                            initialTagId = null,
                            pageTagUseCase = mockk(relaxed = true),
                            getSelectedTagUseCase = getSelectedTagUseCase,
                        )

                    viewModel.uiState.test {
                        viewModel.add(tagId = tag.id)
                        advanceUntilIdle()
                        expectMostRecentItem().tagList shouldBe listOf(tag)

                        storedTag.value = change(tag)
                        advanceUntilIdle()
                        expectMostRecentItem().tagList.shouldBeEmpty()
                        cancelAndIgnoreRemainingEvents()
                    }

                    viewModel.selectionUiState.value.tagIdSet shouldBe setOf(tag.id)
                }
            }
        }

        test("TC-2355ae81-e9cb-4203-86cb-23b6bbca72f6 표시되던 태그가 삭제되면 제외된 것으로 표시되고 선택은 남는다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val selectedTagFlow = MutableStateFlow<Result<List<Tag>>>(Result.success(listOf(tag)))
                val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
                every { getSelectedTagUseCase(parameter = any()) } returns selectedTagFlow
                val pageTagUseCase = mockk<PageTagUseCase>()
                every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(emptyList<Tag>())))
                val viewModel =
                    EntityAddTagViewModel(
                        savedStateHandle = SavedStateHandle(),
                        initialTagId = tag.id,
                        pageTagUseCase = pageTagUseCase,
                        getSelectedTagUseCase = getSelectedTagUseCase,
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().tagList shouldBe listOf(tag)

                    selectedTagFlow.value = Result.success(emptyList())
                    advanceUntilIdle()

                    expectMostRecentItem().tagList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(tag.id)
            }
        }

        test("TC-71d58634-9629-4149-805c-c8482f8d3e5c 표시 기준에서 빠졌던 태그가 다시 표시 기준을 만족하면 유지되어 있던 선택이 다시 나타난다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val selectedTagFlow = MutableStateFlow<Result<List<Tag>>>(Result.success(emptyList()))
                val pageTagUseCase = mockk<PageTagUseCase>()
                every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(emptyList<Tag>())))
                val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
                every { getSelectedTagUseCase(parameter = any()) } returns selectedTagFlow
                val viewModel =
                    EntityAddTagViewModel(
                        savedStateHandle = SavedStateHandle(),
                        initialTagId = tag.id,
                        pageTagUseCase = pageTagUseCase,
                        getSelectedTagUseCase = getSelectedTagUseCase,
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().tagList.shouldBeEmpty()

                    selectedTagFlow.value = Result.success(listOf(tag))
                    advanceUntilIdle()

                    expectMostRecentItem().tagList shouldBe listOf(tag)
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.selectionUiState.value.tagIdSet shouldBe setOf(tag.id)
            }
        }

        test("TC-600fa417-a608-4189-bd8c-409ea8506e2e 복원 뒤 새로 만든 화면이 되살린 검색어를 알리면 입력 정지 대기 시간 뒤 그 검색어로 좁힌 목록을 보여 준다") {
            runTest(mainDispatcher) {
                val query = Arb.alphanumericString(prefix = "Query").next()
                val allTagList = List(2) { tag() }
                val matchedTagList = listOf(allTagList.first())
                val pageTagUseCase = mockk<PageTagUseCase>()
                every { pageTagUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(allTagList)))
                every { pageTagUseCase(parameter = query) } returns flowOf(Result.success(PagingData.from(matchedTagList)))
                val viewModel =
                    EntityAddTagViewModel(
                        savedStateHandle = SavedStateHandle(),
                        initialTagId = null,
                        pageTagUseCase = pageTagUseCase,
                        getSelectedTagUseCase = mockk(relaxed = true),
                    )

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allTagList

                    // 복원된 화면은 목록을 다시 열면서 되살린 검색어를 알려 준다.
                    viewModel.updateQuery(query)
                    advanceTimeBy(INPUT_IDLE_DELAY / 2)
                    expectNoEvents()

                    advanceUntilIdle()
                    flowOf(awaitItem()).asSnapshot() shouldBe matchedTagList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private fun viewModel(
        initialTagId: Uuid?,
        selectedTagList: List<Tag> = emptyList(),
        selectableTagList: List<Tag> = emptyList(),
    ): EntityAddTagViewModel {
        val pageTagUseCase = mockk<PageTagUseCase>()
        every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(selectableTagList)))
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } returns flowOf(Result.success(selectedTagList))

        return EntityAddTagViewModel(
            savedStateHandle = SavedStateHandle(),
            initialTagId = initialTagId,
            pageTagUseCase = pageTagUseCase,
            getSelectedTagUseCase = getSelectedTagUseCase,
        )
    }

    public companion object {
        private fun tag(): Tag =
            Arb
                .tag()
                .next()
                .copy(
                    isFinished = false,
                    isDeleted = false,
                )
    }
}
