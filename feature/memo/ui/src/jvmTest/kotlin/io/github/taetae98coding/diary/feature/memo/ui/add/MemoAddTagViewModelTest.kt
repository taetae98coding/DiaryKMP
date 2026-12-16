@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.core.tag.PrimaryTagSelectionUiState
import io.github.taetae98coding.diary.library.coroutines.flow.INPUT_IDLE_DELAY
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class MemoAddTagViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-c1cd15ed-c8e9-43ce-9f36-edbeb4a1768b 선택 목록을 열지 않아도 목록에 나타낼 태그 전체를 빈 검색어로 조회한다") {
            runTest(mainDispatcher) {
                val item = tag()
                val useCase = mockk<PageTagUseCase>()
                every { useCase(parameter = "") } returns flowOf(Result.success(PagingData.from(listOf(item))))
                val viewModel = MemoAddTagViewModel(savedStateHandle = SavedStateHandle(), initialPrimaryTagId = null, pageTagUseCase = useCase, getSelectedTagUseCase = mockk(relaxed = true))

                val itemList = flowOf(viewModel.selectableTagPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe listOf(item)
                verify(exactly = 1) { useCase(parameter = "") }
            }
        }

        test("TC-683dd7b5-f406-48c0-8263-6e0243e4ec8c 복원 뒤 새로 만든 화면이 되살린 검색어를 알리면 입력 정지 대기 시간 뒤 그 검색어로 좁힌 목록을 보여 준다") {
            runTest(mainDispatcher) {
                val query = Arb.alphanumericString(prefix = "Query").next()
                val allList = List(2) { tag() }
                val matchedList = listOf(allList.first())
                val useCase = mockk<PageTagUseCase>()
                every { useCase(parameter = "") } returns flowOf(Result.success(PagingData.from(allList)))
                every { useCase(parameter = query) } returns flowOf(Result.success(PagingData.from(matchedList)))
                val viewModel = viewModel(pageTagUseCase = useCase)

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allList

                    // 복원된 화면은 목록을 다시 열면서 되살린 검색어를 알려 준다.
                    viewModel.updateQuery(query)
                    advanceTimeBy(INPUT_IDLE_DELAY / 2)
                    expectNoEvents()

                    advanceUntilIdle()
                    flowOf(awaitItem()).asSnapshot() shouldBe matchedList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-c1df03b8-28d1-4fc8-830a-de144502b77e 선택한 태그를 즉시 선택 태그 목록으로 노출한다") {
            runTest(mainDispatcher) {
                val firstTag = tag()
                val secondTag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(firstTag, secondTag))))

                viewModel.uiState.test {
                    advanceUntilIdle()

                    expectMostRecentItem().selectedTagList.shouldBeEmpty()

                    viewModel.selectTag(tagId = firstTag.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedTagList shouldBe listOf(firstTag)

                    viewModel.selectTag(tagId = secondTag.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedTagList shouldBe listOf(firstTag, secondTag)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-21f8c835-da42-4244-ae10-fbf6f5e61986 선택을 해제한 태그를 즉시 선택 태그 목록에서 제외한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(tag))))

                viewModel.selectTag(tagId = tag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().selectedTagList shouldBe listOf(tag)

                    viewModel.unselectTag(tagId = tag.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedTagList.shouldBeEmpty()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-309d3012-79cc-4fab-a565-217ce5974f69 선택하지 않은 태그를 대표로 지정하면 함께 선택된다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(tag))))

                viewModel.selectPrimaryTag(tagId = tag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(tag)
                    uiState.primaryTagId shouldBe tag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-82a02e1f-1f62-400f-afdd-6ace6348b225 대표 태그 지정을 해제해도 태그 선택은 유지된다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(tag))))

                viewModel.selectPrimaryTag(tagId = tag.id)
                viewModel.unselectPrimaryTag()

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(tag)
                    uiState.primaryTagId shouldBe null
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-a2051d3b-c7a9-4412-aad9-cc9357a01158 화면 구성이 변경되어도 선택한 태그와 대표 태그 지정을 유지한다") {
            runTest(mainDispatcher) {
                val primaryTag = tag()
                val secondaryTag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(primaryTag, secondaryTag))))

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectTag(tagId = secondaryTag.id)
                    viewModel.selectPrimaryTag(tagId = primaryTag.id)
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldContainExactlyInAnyOrder listOf(primaryTag, secondaryTag)
                    uiState.primaryTagId shouldBe primaryTag.id
                    cancelAndIgnoreRemainingEvents()
                }

                // 화면 구성 변경으로 UI가 재생성되어 같은 ViewModel을 새로 구독해도 선택과 대표 지정이 유지된다.
                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldContainExactlyInAnyOrder listOf(primaryTag, secondaryTag)
                    uiState.primaryTagId shouldBe primaryTag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-44920526-2952-43f7-91ff-81c4bbfeef71 TC-da5e9e79-7573-4944-b64f-c59f065f1a63 대표 태그는 항상 하나이며 선택한 태그에 포함된다") {
            runTest(mainDispatcher) {
                val firstTag = tag()
                val secondTag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(firstTag, secondTag))))

                viewModel.selectPrimaryTag(tagId = firstTag.id)
                viewModel.selectPrimaryTag(tagId = secondTag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(firstTag, secondTag)
                    uiState.primaryTagId shouldBe secondTag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-5adc87bc-d0b7-46db-a114-1cdbb02f1e15 대표 태그의 선택을 해제하면 대표 지정도 해제된다") {
            runTest(mainDispatcher) {
                val primaryTag = tag()
                val otherTag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(primaryTag, otherTag))))

                viewModel.selectTag(tagId = otherTag.id)
                viewModel.selectPrimaryTag(tagId = primaryTag.id)
                viewModel.unselectTag(tagId = primaryTag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(otherTag)
                    uiState.primaryTagId shouldBe null
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("대표가 아닌 태그의 선택을 해제해도 대표 지정은 유지된다") {
            runTest(mainDispatcher) {
                val primaryTag = tag()
                val otherTag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(primaryTag, otherTag))))

                viewModel.selectTag(tagId = otherTag.id)
                viewModel.selectPrimaryTag(tagId = primaryTag.id)
                viewModel.unselectTag(tagId = otherTag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(primaryTag)
                    uiState.primaryTagId shouldBe primaryTag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("선택한 태그 조회에 실패하면 선택한 태그를 표시하지 않는다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.failure(IllegalStateException())))

                viewModel.selectPrimaryTag(tagId = tag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList.shouldBeEmpty()
                    uiState.primaryTagId shouldBe null
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-15e61e6f-8dc1-47f3-96fe-04dcdfd33502 선택 상태로 표시하는 태그는 선택 목록 조회와 분리해 조회한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel =
                    viewModel(
                        tagListFlow = flowOf(Result.success(listOf(tag))),
                        pageTagListFlow = flowOf(Result.success(emptyList())),
                    )

                viewModel.selectPrimaryTag(tagId = tag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(tag)
                    uiState.primaryTagId shouldBe tag.id
                    cancelAndIgnoreRemainingEvents()
                }

                flowOf(viewModel.tagPagingData.first()).asSnapshot().shouldBeEmpty()
            }
        }

        test("TC-36238c18-3987-4f50-9051-4272285d7c16 태그 선택 목록은 페이지 단위 조회 결과를 그대로 노출한다") {
            runTest(mainDispatcher) {
                val tagList = listOf(tag(), tag())
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(tagList)))

                flowOf(viewModel.tagPagingData.first()).asSnapshot() shouldBe tagList
            }
        }

        test("TC-20372989-16fa-4b2d-a1e2-8022eb003fd9 태그 선택 목록의 이어서 불러오기가 실패해도 이미 나타난 태그를 유지한다") {
            runTest(mainDispatcher) {
                val tagList = listOf(tag(), tag())
                val useCase = mockk<PageTagUseCase>()
                every { useCase(any()) } returns appendFailingPagingData(firstPage = tagList).map { pagingData -> Result.success(pagingData) }
                val viewModel = viewModel(pageTagUseCase = useCase)

                val itemList =
                    flowOf(viewModel.tagPagingData.first()).asSnapshot(onError = { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }) {
                        appendScrollWhile { true }
                    }

                itemList shouldBe tagList
            }
        }

        test("태그 선택 목록을 다시 조회하다 실패하면 이전 태그를 남기지 않고 빈 목록을 노출한다") {
            runTest(mainDispatcher) {
                val tagList = listOf(tag(), tag())
                val viewModel =
                    viewModel(
                        tagListFlow =
                            flowOf(
                                Result.success(tagList),
                                Result.failure(IllegalStateException()),
                            ),
                    )

                viewModel.tagPagingData.test {
                    advanceUntilIdle()

                    flowOf(expectMostRecentItem()).asSnapshot() shouldBe emptyList()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-6226b344-7a35-42da-8ea0-4bfc8ec66262 TC-5b86ee8b-9377-47ed-9641-ab1e1e83aa8d 선택할 수 있는 태그에서 빠진 태그는 선택과 대표 지정에서 제외된다") {
            runTest(mainDispatcher) {
                val remainingTag = tag()
                val removedTag = tag()
                val tagListFlow = MutableStateFlow(Result.success(listOf(remainingTag, removedTag)))
                val viewModel = viewModel(tagListFlow = tagListFlow)

                viewModel.selectTag(tagId = remainingTag.id)
                viewModel.selectPrimaryTag(tagId = removedTag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val selected = expectMostRecentItem()
                    selected.selectedTagList shouldBe listOf(remainingTag, removedTag)
                    selected.primaryTagId shouldBe removedTag.id

                    tagListFlow.value = Result.success(listOf(remainingTag))
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(remainingTag)
                    uiState.primaryTagId shouldBe null
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        listOf(
            "대표가 아닌 태그만" to { nonPrimary: Tag, _: Tag -> listOf(nonPrimary) },
            "대표 태그만" to { _: Tag, primary: Tag -> listOf(primary) },
            "선택한 태그가 모두 없는 목록" to { _: Tag, _: Tag -> emptyList() },
        ).forEach { (label, remainingOf) ->
            test("TC-a7830318-9349-45fc-83e0-918b42687e70 표시 기준이 $label 포함하면 그 밖의 태그는 선택에서 제외되고 대표 지정은 대표 태그가 남은 때만 유지된다") {
                runTest(mainDispatcher) {
                    val nonPrimaryTag = tag()
                    val primaryTag = tag()
                    val tagListFlow = MutableStateFlow(Result.success(listOf(nonPrimaryTag, primaryTag)))
                    val viewModel = viewModel(tagListFlow = tagListFlow)
                    viewModel.selectTag(tagId = nonPrimaryTag.id)
                    viewModel.selectPrimaryTag(tagId = primaryTag.id)

                    viewModel.uiState.test {
                        advanceUntilIdle()
                        expectMostRecentItem().selectedTagList shouldBe listOf(nonPrimaryTag, primaryTag)

                        val remainingList = remainingOf(nonPrimaryTag, primaryTag)
                        tagListFlow.value = Result.success(remainingList)
                        advanceUntilIdle()

                        val uiState = expectMostRecentItem()
                        uiState.selectedTagList shouldBe remainingList
                        uiState.primaryTagId shouldBe primaryTag.id.takeIf { primaryTag in remainingList }
                        cancelAndIgnoreRemainingEvents()
                    }
                }
            }
        }

        test("TC-c776dc42-2be2-4593-9942-e6efef1a71b2 목록을 열지 않아도 불러온 범위 밖의 대상 태그가 선택과 대표 지정으로 남는다") {
            runTest(mainDispatcher) {
                val storedTagList = List(LOADED_TAG_COUNT * 3) { tag() }
                val targetTag = storedTagList.last()
                val viewModel =
                    viewModel(
                        initialPrimaryTagId = targetTag.id,
                        tagListFlow = flowOf(Result.success(storedTagList)),
                        pageTagListFlow = flowOf(Result.success(storedTagList.take(LOADED_TAG_COUNT))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel.currentSelection() shouldBe
                    PrimaryTagSelectionUiState(
                        tagIdSet = setOf(targetTag.id),
                        primaryTagId = targetTag.id,
                    )
            }
        }

        test("TC-93aba386-40ce-4f81-a0e8-98ecc148b468 선택할 수 있는 태그에 없는 태그와 대표 지정도 선택으로 남는다") {
            runTest(mainDispatcher) {
                val selectableTag = tag()
                val unselectableTag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(selectableTag))))

                viewModel.uiState.test {
                    advanceUntilIdle()
                    viewModel.selectTag(tagId = selectableTag.id)
                    viewModel.selectPrimaryTag(tagId = unselectableTag.id)
                    advanceUntilIdle()
                    cancelAndIgnoreRemainingEvents()
                }

                viewModel.currentSelection() shouldBe
                    PrimaryTagSelectionUiState(
                        tagIdSet = setOf(selectableTag.id, unselectableTag.id),
                        primaryTagId = unselectableTag.id,
                    )
            }
        }

        test("TC-b26a374f-dbe3-4ad8-9e4f-b36db2d3d639 저장 시점의 선택 태그와 대표 태그를 선택으로 유지한다") {
            runTest(mainDispatcher) {
                val tagA = tag()
                val tagB = tag()
                val rowList =
                    listOf<Triple<(MemoAddTagViewModel) -> Unit, Set<Uuid>, Uuid>>(
                        Triple({ }, setOf(tagA.id), tagA.id),
                        Triple({ viewModel -> viewModel.selectPrimaryTag(tagId = tagB.id) }, setOf(tagA.id, tagB.id), tagB.id),
                        Triple(
                            { viewModel ->
                                viewModel.selectPrimaryTag(tagId = tagB.id)
                                viewModel.unselectTag(tagId = tagA.id)
                            },
                            setOf(tagB.id),
                            tagB.id,
                        ),
                    )

                rowList.forEach { (change, expectedTagIdSet, expectedPrimaryTagId) ->
                    val viewModel =
                        viewModel(
                            initialPrimaryTagId = tagA.id,
                            tagListFlow = flowOf(Result.success(listOf(tagA, tagB))),
                        )

                    viewModel.uiState.test {
                        advanceUntilIdle()

                        change(viewModel)
                        advanceUntilIdle()
                        cancelAndIgnoreRemainingEvents()
                    }

                    viewModel.currentSelection() shouldBe PrimaryTagSelectionUiState(tagIdSet = expectedTagIdSet, primaryTagId = expectedPrimaryTagId)
                }
            }
        }

        test("TC-5ecde1bd-ae2b-4038-98ea-8419376d06da 진입 경로가 전달한 대표 태그를 선택하고 대표로 지정한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel =
                    viewModel(
                        initialPrimaryTagId = tag.id,
                        tagListFlow = flowOf(Result.success(listOf(tag))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(tag)
                    uiState.primaryTagId shouldBe tag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("진입 경로가 전달한 대표 태그도 사용자가 바꾼 선택으로 대체된다") {
            runTest(mainDispatcher) {
                val initialTag = tag()
                val changedTag = tag()
                val viewModel =
                    viewModel(
                        initialPrimaryTagId = initialTag.id,
                        tagListFlow = flowOf(Result.success(listOf(initialTag, changedTag))),
                    )

                viewModel.unselectTag(tagId = initialTag.id)
                viewModel.selectPrimaryTag(tagId = changedTag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(changedTag)
                    uiState.primaryTagId shouldBe changedTag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-fbed40cc-4d74-40f7-9879-f0ee91b18b4d 진입 경로가 대표 태그를 전달하지 않으면 선택한 태그 없이 시작한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel =
                    viewModel(
                        initialPrimaryTagId = null,
                        tagListFlow = flowOf(Result.success(listOf(tag))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList.shouldBeEmpty()
                    uiState.primaryTagId shouldBe null
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-23352e2a-58fa-4158-987f-706f56a798c3 전달된 대상 태그를 초기 선택과 초기 대표로 시작하고 저장 전까지 바꿀 수 있다") {
            runTest(mainDispatcher) {
                val targetTag = tag()
                val otherTag = tag()
                val viewModel =
                    viewModel(
                        initialPrimaryTagId = targetTag.id,
                        tagListFlow = flowOf(Result.success(listOf(targetTag, otherTag))),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val initialUiState = expectMostRecentItem()
                    initialUiState.selectedTagList shouldBe listOf(targetTag)
                    initialUiState.primaryTagId shouldBe targetTag.id

                    viewModel.selectPrimaryTag(tagId = otherTag.id)
                    viewModel.unselectTag(tagId = targetTag.id)
                    advanceUntilIdle()

                    val changedUiState = expectMostRecentItem()
                    changedUiState.selectedTagList shouldBe listOf(otherTag)
                    changedUiState.primaryTagId shouldBe otherTag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-da2dec7b-ef85-460b-a158-bb9d8cb0d119 완료되었거나 삭제된 대상 태그는 선택·대표 태그로 보이지 않지만 선택과 대표 지정에 남는다") {
            runTest(mainDispatcher) {
                val selectableTag = tag()
                val finishedTag = tag().copy(isFinished = true)
                val deletedTag = tag().copy(isDeleted = true)

                listOf(finishedTag, deletedTag).forEach { targetTag ->
                    // 선택한 태그 조회는 선택할 수 있는 태그만 돌려주므로, 완료되거나 삭제된 대상 태그는 조회 결과에 없다.
                    val viewModel =
                        viewModel(
                            initialPrimaryTagId = targetTag.id,
                            tagListFlow = flowOf(Result.success(listOf(selectableTag, finishedTag, deletedTag).filter { tag -> !tag.isFinished && !tag.isDeleted })),
                        )

                    viewModel.uiState.test {
                        advanceUntilIdle()

                        val uiState = expectMostRecentItem()
                        uiState.selectedTagList.shouldBeEmpty()
                        uiState.primaryTagId shouldBe null
                        cancelAndIgnoreRemainingEvents()
                    }
                    viewModel.currentSelection() shouldBe PrimaryTagSelectionUiState(tagIdSet = setOf(targetTag.id), primaryTagId = targetTag.id)
                }
            }
        }
        searchTests()
        searchFailureTests()
        orderTests()
    }

    private fun searchFailureTests() {
        test("TC-02face70-57f7-427e-8efb-51cb18d0b37d 검색어를 바꿔 다시 조회하다 실패하면 이전 태그를 남기지 않는다") {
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

    // 제목 오름차순 조회는 기기 저장 테스트가 검증하므로, 조회한 순서를 고른 순서나 대표 지정으로 바꾸지 않는지 본다.
    private fun orderTests() {
        test("TC-d4f72f37-9bfa-4fc3-ad02-c0c6ccbf1e46 선택한 태그는 고른 순서나 대표 지정과 관계없이 조회한 순서로 표시한다") {
            runTest(mainDispatcher) {
                val firstTag = tag()
                val secondTag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(firstTag, secondTag))))

                viewModel.uiState.test {
                    viewModel.selectTag(tagId = secondTag.id)
                    viewModel.selectTag(tagId = firstTag.id)
                    viewModel.selectPrimaryTag(tagId = secondTag.id)
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(firstTag, secondTag)
                    uiState.primaryTagId shouldBe secondTag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private fun searchTests() {
        test("TC-70938ef2-fc50-498e-9890-96e03ab30a4e 검색어가 바뀌면 새 검색어 기준으로 선택 목록을 다시 조회한다") {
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

        test("TC-bf5773db-dde5-48d8-bf92-c187f625608c 검색어를 바꿔도 선택한 것으로 표시하는 태그는 그대로다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val viewModel = viewModel(tagListFlow = flowOf(Result.success(listOf(tag))))
                viewModel.selectTag(tagId = tag.id)

                viewModel.uiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem().selectedTagList shouldBe listOf(tag)

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe listOf(tag)
                    uiState.appliedQuery shouldBe SEARCH_QUERY
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private companion object {
        private const val SEARCH_QUERY = "Travel"

        private const val LOADED_TAG_COUNT = 30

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

        private fun viewModel(
            initialPrimaryTagId: Uuid? = null,
            tagListFlow: Flow<Result<List<Tag>>> = emptyFlow(),
            pageTagListFlow: Flow<Result<List<Tag>>> = tagListFlow,
            pageTagUseCase: PageTagUseCase =
                mockk<PageTagUseCase>().apply {
                    every { this@apply(parameter = any()) } returns
                        pageTagListFlow.map { result -> result.map { tagList -> PagingData.from(tagList) } }
                },
        ): MemoAddTagViewModel {
            // 선택 상태 조회는 선택할 수 있는 태그 가운데 요청한 식별자의 태그만 돌려준다.
            val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
            every { getSelectedTagUseCase(parameter = any()) } answers {
                val tagIdSet = firstArg<Set<Uuid>>()

                tagListFlow.map { result -> result.map { tagList -> tagList.filter { tag -> tag.id in tagIdSet } } }
            }

            return MemoAddTagViewModel(
                savedStateHandle = SavedStateHandle(),
                initialPrimaryTagId = initialPrimaryTagId,
                pageTagUseCase = pageTagUseCase,
                getSelectedTagUseCase = getSelectedTagUseCase,
            )
        }
    }
}
