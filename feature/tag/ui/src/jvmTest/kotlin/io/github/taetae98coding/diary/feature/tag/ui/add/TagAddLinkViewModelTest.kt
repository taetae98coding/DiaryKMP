@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class TagAddLinkViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-bafce675-468e-430e-b1ca-2721e029fcd5 선택 목록을 열지 않아도 목록에 나타낼 태그 전체를 빈 검색어로 조회한다") {
            runTest(mainDispatcher) {
                val item = tag()
                val useCase = mockk<PageTagUseCase>()
                every { useCase(parameter = "") } returns flowOf(Result.success(PagingData.from(listOf(item))))
                val viewModel = TagAddLinkViewModel(savedStateHandle = SavedStateHandle(), pageTagUseCase = useCase, getSelectedTagUseCase = mockk(relaxed = true))

                val itemList = flowOf(viewModel.selectableTagPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe listOf(item)
                verify(exactly = 1) { useCase(parameter = "") }
            }
        }

        test("TC-e74af70e-67e2-4b8e-8bff-1ab703d9adea 처음에는 연결 대상으로 표시하는 태그가 없다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(selectedTagList = { emptyList() })

                viewModel.uiState.test {
                    awaitItem().linkedTagList.shouldBeEmpty()
                    awaitLinkedTagIdSet(viewModel)
                        .shouldBeEmpty()
                }
            }
        }

        test("TC-e0cd2aba-795d-4a3a-9505-48c1e8f508fa 태그를 고르면 고른 태그가 연결 대상으로 표시된다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(selectedTagList = { tagIdSet -> listOf(tag).filter { it.id in tagIdSet } })

                viewModel.uiState.test {
                    awaitItem().linkedTagList.shouldBeEmpty()

                    viewModel.link(id = tag.id)

                    awaitItem().linkedTagList shouldBe listOf(tag)
                    awaitLinkedTagIdSet(viewModel) shouldBe setOf(tag.id)
                }
            }
        }

        test("고른 태그의 연결을 해제하면 연결 대상에서 빠진다") {
            runTest(mainDispatcher) {
                val firstTag = tag()
                val secondTag = tag()
                val viewModel =
                    viewModel(
                        selectedTagList = { tagIdSet -> listOf(firstTag, secondTag).filter { it.id in tagIdSet } },
                    )

                viewModel.uiState.test {
                    awaitItem()
                    viewModel.link(id = firstTag.id)
                    viewModel.link(id = secondTag.id)
                    awaitItem()

                    viewModel.unlink(id = firstTag.id)

                    awaitItem().linkedTagList shouldBe listOf(secondTag)
                    awaitLinkedTagIdSet(viewModel) shouldBe setOf(secondTag.id)
                }
            }
        }

        test("TC-5abbd749-b478-4bf4-bc7a-41acac60d31a 연결을 비우면 연결 대상으로 표시하는 태그가 없다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(selectedTagList = { tagIdSet -> listOf(tag).filter { it.id in tagIdSet } })

                viewModel.uiState.test {
                    awaitItem()
                    viewModel.link(id = tag.id)
                    awaitItem().linkedTagList shouldBe listOf(tag)

                    viewModel.clear()

                    awaitItem().linkedTagList.shouldBeEmpty()
                    awaitLinkedTagIdSet(viewModel)
                        .shouldBeEmpty()
                }
            }
        }

        test("TC-6fd25fc8-b55b-4b95-a026-6b3ab037816f 표시 기준에서 빠진 태그는 연결에서 제외된 것으로 표시한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val displayedTagList = MutableStateFlow(listOf(tag))
                val viewModel =
                    viewModel(
                        selectedTagListFlow = { tagIdSet ->
                            displayedTagList.map { tagList -> Result.success(tagList.filter { it.id in tagIdSet }) }
                        },
                    )

                viewModel.uiState.test {
                    awaitItem()
                    viewModel.link(id = tag.id)
                    awaitItem().linkedTagList shouldBe listOf(tag)

                    displayedTagList.value = emptyList()

                    awaitItem().linkedTagList.shouldBeEmpty()
                }
            }
        }

        test("TC-f15bd58e-702b-4c9c-8c91-d33b216b0aac 태그가 복구되면 유지되어 있던 연결이 다시 나타난다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val displayedTagList = MutableStateFlow(listOf(tag))
                val viewModel =
                    viewModel(
                        selectedTagListFlow = { tagIdSet ->
                            displayedTagList.map { tagList -> Result.success(tagList.filter { it.id in tagIdSet }) }
                        },
                    )

                viewModel.uiState.test {
                    awaitItem()
                    viewModel.link(id = tag.id)
                    awaitItem().linkedTagList shouldBe listOf(tag)
                    displayedTagList.value = emptyList()
                    awaitItem().linkedTagList.shouldBeEmpty()

                    displayedTagList.value = listOf(tag)

                    awaitItem().linkedTagList shouldBe listOf(tag)
                }
            }
        }

        test("TC-d040284d-6ed4-49e3-a03a-84e3bbcb3700 고른 태그가 완료되거나 삭제되면 연결 대상에서 제외된 것으로 표시하고 선택은 유지한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val selectableTagList = MutableStateFlow(listOf(tag))
                val viewModel =
                    viewModel(
                        selectedTagListFlow = { tagIdSet ->
                            selectableTagList.map { tagList -> Result.success(tagList.filter { it.id in tagIdSet }) }
                        },
                    )

                viewModel.uiState.test {
                    awaitItem().linkedTagList.shouldBeEmpty()
                    viewModel.link(id = tag.id)
                    awaitItem().linkedTagList shouldBe listOf(tag)

                    selectableTagList.value = emptyList()

                    awaitItem().linkedTagList.shouldBeEmpty()
                    awaitLinkedTagIdSet(viewModel) shouldBe setOf(tag.id)
                }
            }
        }
        searchTests()
        searchFailureTests()
    }

    private fun searchFailureTests() {
        test("TC-1be57da0-c892-44c0-b931-b66688f46c17 검색어를 바꿔 다시 조회하다 실패하면 이전 태그를 남기지 않는다") {
            runTest(mainDispatcher) {
                val tagList = List(2) { tag() }
                val pageTagUseCase = mockk<PageTagUseCase>()
                every { pageTagUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(tagList)))
                every { pageTagUseCase(parameter = SEARCH_QUERY) } returns flowOf(Result.failure(IllegalStateException()))
                val viewModel = viewModel(pageTagUseCase = pageTagUseCase)

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe tagList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private fun searchTests() {
        test("TC-6c8807b6-281d-4167-abf4-d79272febec2 검색어가 바뀌면 새 검색어 기준으로 선택 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val allTagList = List(2) { tag() }
                val matchedTagList = listOf(allTagList.first())
                val pageTagUseCase = mockk<PageTagUseCase>()
                every { pageTagUseCase(parameter = "") } returns flowOf(Result.success(PagingData.from(allTagList)))
                every { pageTagUseCase(parameter = SEARCH_QUERY) } returns flowOf(Result.success(PagingData.from(matchedTagList)))
                val viewModel = viewModel(pageTagUseCase = pageTagUseCase)

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allTagList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe matchedTagList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-88b1423e-e248-41cb-bd1a-a0f70736ca67 검색어를 바꿔도 연결 대상으로 표시하는 태그는 그대로다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(selectedTagList = { tagIdSet -> listOf(tag).filter { value -> value.id in tagIdSet } })
                viewModel.link(id = tag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().linkedTagList shouldBe listOf(tag)

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-5f49f83f-744f-4940-81bd-847cb076bf35 연결 대상으로 표시하는 태그는 선택 목록의 페이지와 관계없이 고른 태그 전체를 한 번에 조회한다") {
            runTest(mainDispatcher) {
                val tagList = List(2) { tag() }
                val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
                every { getSelectedTagUseCase(parameter = any()) } answers {
                    val tagIdSet = firstArg<Set<Uuid>>()
                    flowOf(Result.success(tagList.filter { tag -> tag.id in tagIdSet }))
                }
                val pageTagUseCase = mockk<PageTagUseCase>()
                every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.empty()))
                val viewModel = TagAddLinkViewModel(savedStateHandle = SavedStateHandle(), pageTagUseCase = pageTagUseCase, getSelectedTagUseCase = getSelectedTagUseCase)
                tagList.forEach { tag -> viewModel.link(id = tag.id) }

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().linkedTagList shouldBe tagList
                    cancelAndIgnoreRemainingEvents()
                }

                verify { getSelectedTagUseCase(parameter = tagList.map { tag -> tag.id }.toSet()) }
            }
        }
    }

    private fun viewModel(
        selectedTagList: (Set<Uuid>) -> List<Tag> = { emptyList() },
        selectedTagListFlow: (Set<Uuid>) -> Flow<Result<List<Tag>>> = { tagIdSet ->
            flowOf(Result.success(selectedTagList(tagIdSet)))
        },
        pageTagUseCase: PageTagUseCase =
            mockk<PageTagUseCase>().apply {
                every { this@apply(parameter = any()) } returns flowOf(Result.success(PagingData.empty()))
            },
    ): TagAddLinkViewModel {
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } answers {
            selectedTagListFlow(firstArg())
        }

        return TagAddLinkViewModel(
            savedStateHandle = SavedStateHandle(),
            pageTagUseCase = pageTagUseCase,
            getSelectedTagUseCase = getSelectedTagUseCase,
        )
    }

    // 선택은 구독하는 동안만 저장된 값을 따라가므로, 구독해 최신 값을 받는다.
    private suspend fun TestScope.awaitLinkedTagIdSet(viewModel: TagAddLinkViewModel): Set<Uuid> {
        lateinit var linkedTagIdSet: Set<Uuid>
        viewModel.selectionUiState.test {
            advanceUntilIdle()
            linkedTagIdSet = expectMostRecentItem().linkedTagIdSet
        }
        return linkedTagIdSet
    }

    public companion object {
        private const val SEARCH_QUERY = "Travel"

        private fun tag(): Tag =
            Arb
                .tag()
                .next()
                .copy(
                    isFinished = false,
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )
    }
}
