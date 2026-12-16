@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.tag

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.tag.primary.PrimaryTagInputUiState
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.paging.appendFailingPagingData
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoTagUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.FindMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoTagUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoSelectableTagUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.RemoveMemoTagUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.SetMemoPrimaryTagUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.UnsetMemoPrimaryTagUseCase
import io.github.taetae98coding.diary.library.coroutines.flow.INPUT_IDLE_DELAY
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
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
import kotlinx.coroutines.flow.map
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

class MemoTagViewModelTest : FunSpec() {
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
                val id = Arb.kotlinUuid().next()
                val item = tag()
                val parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = "")
                val useCase = mockk<PageMemoSelectableTagUseCase>()
                every { useCase(parameter = parameter) } returns flowOf(Result.success(PagingData.from(listOf(item))))
                val viewModel =
                    MemoTagViewModel(
                        id = id,
                        pageMemoSelectableTagUseCase = useCase,
                        getMemoTagUseCase = mockk(relaxed = true),
                        findMemoUseCase = mockk(relaxed = true),
                        addMemoTagUseCase = mockk(relaxed = true),
                        removeMemoTagUseCase = mockk(relaxed = true),
                        setMemoPrimaryTagUseCase = mockk(relaxed = true),
                        unsetMemoPrimaryTagUseCase = mockk(relaxed = true),
                    )

                val itemList = flowOf(viewModel.selectableTagPagingData.first()).asSnapshot()
                viewModel.viewModelScope.cancel()
                advanceUntilIdle()

                itemList shouldBe listOf(item)
                verify(exactly = 1) { useCase(parameter = parameter) }
            }
        }

        test("TC-9e8b60ea-4926-41d9-9477-9e7d43b9c1d3 선택한 태그가 삭제되면 선택과 대표 지정이 해제된 것으로 표시된다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val memo = memo().copy(primaryTagId = tag.id)
                val memoTagFlow = MutableStateFlow(Result.success(listOf(tag)))
                val viewModel =
                    viewModel(
                        id = memo.id,
                        tagListFlow = flowOf(Result.success(listOf(tag))),
                        memoTagFlow = memoTagFlow,
                        memoFlow = flowOf(Result.success(memo)),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val selectedUiState = expectMostRecentItem()
                    selectedUiState.selectedTagList shouldBe listOf(tag)
                    selectedUiState.primaryTagId shouldBe tag.id

                    memoTagFlow.value = Result.success(emptyList())
                    advanceUntilIdle()

                    val deletedUiState = expectMostRecentItem()
                    deletedUiState.selectedTagList shouldBe emptyList()
                    deletedUiState.primaryTagId shouldBe null
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-5f644d68-7baa-4b05-bef8-5db2b7871e40 태그가 복구되면 유지되어 있던 선택과 대표 지정이 다시 나타난다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val memo = memo().copy(primaryTagId = tag.id)
                val memoTagFlow = MutableStateFlow(Result.success(emptyList<Tag>()))
                val viewModel =
                    viewModel(
                        id = memo.id,
                        tagListFlow = flowOf(Result.success(listOf(tag))),
                        memoTagFlow = memoTagFlow,
                        memoFlow = flowOf(Result.success(memo)),
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    val deletedUiState = expectMostRecentItem()
                    deletedUiState.selectedTagList shouldBe emptyList()
                    deletedUiState.primaryTagId shouldBe null

                    memoTagFlow.value = Result.success(listOf(tag))
                    advanceUntilIdle()

                    val restoredUiState = expectMostRecentItem()
                    restoredUiState.selectedTagList shouldBe listOf(tag)
                    restoredUiState.primaryTagId shouldBe tag.id
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-69795cec-f7a4-4bc6-86f8-58552b55c6ec 삭제된 메모에서도 태그 선택을 반영한다") {
            runTest(mainDispatcher) {
                val tag = tag()
                val deletedMemo = memo().copy(isDeleted = true, primaryTagId = null)
                val memoTagFlow = MutableStateFlow(Result.success(emptyList<Tag>()))
                val addMemoTagUseCase = mockk<AddMemoTagUseCase>(relaxed = true)
                coEvery { addMemoTagUseCase(any<AddMemoTagUseCase.Parameter>()) } coAnswers {
                    memoTagFlow.value = Result.success(listOf(tag))
                    Result.success(Unit)
                }
                val viewModel =
                    viewModel(
                        id = deletedMemo.id,
                        tagListFlow = flowOf(Result.success(listOf(tag))),
                        memoTagFlow = memoTagFlow,
                        memoFlow = flowOf(Result.success(deletedMemo)),
                        addMemoTagUseCase = addMemoTagUseCase,
                    )

                viewModel.uiState.test {
                    advanceUntilIdle()

                    viewModel.selectTag(tagId = tag.id)
                    advanceUntilIdle()

                    expectMostRecentItem().selectedTagList shouldBe listOf(tag)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("저장된 태그 연결이 조회되지 않으면 선택한 태그 없이 유지한다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(memoTagFlow = emptyFlow())

                viewModel.uiState.test {
                    awaitItem() shouldBe PrimaryTagInputUiState()
                    advanceUntilIdle()
                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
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
                val useCase = mockk<PageMemoSelectableTagUseCase>()
                every { useCase(any()) } returns appendFailingPagingData(firstPage = tagList).map { pagingData -> Result.success(pagingData) }
                val viewModel = viewModel(pageMemoSelectableTagUseCase = useCase)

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

        test("TC-5282a1f8-8c3c-4dd2-b017-585e42c532b0 TC-e8ce9bf6-f96f-4874-aff8-8ce848811e79 저장된 태그 연결과 대표 태그를 상태에 채운다") {
            runTest(mainDispatcher) {
                val workTag = tag()
                val exerciseTag = tag()
                val memo = memo().copy(primaryTagId = workTag.id)
                val viewModel =
                    viewModel(
                        id = memo.id,
                        tagListFlow = flowOf(Result.success(listOf(workTag, exerciseTag))),
                        memoTagFlow = flowOf(Result.success(listOf(workTag, exerciseTag))),
                        memoFlow = flowOf(Result.success(memo)),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe PrimaryTagInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe
                        PrimaryTagInputUiState(selectedTagList = listOf(workTag, exerciseTag), primaryTagId = workTag.id)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-a7830318-9349-45fc-83e0-918b42687e70 표시하는 태그에 없는 대표 태그 지정은 해제한다") {
            runTest(mainDispatcher) {
                val selectableTag = tag()
                val unselectableTagId = Arb.kotlinUuid().next()
                val memo = memo().copy(primaryTagId = unselectableTagId)
                val viewModel =
                    viewModel(
                        id = memo.id,
                        tagListFlow = flowOf(Result.success(listOf(selectableTag))),
                        memoTagFlow = flowOf(Result.success(listOf(selectableTag))),
                        memoFlow = flowOf(Result.success(memo)),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe PrimaryTagInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe
                        PrimaryTagInputUiState(selectedTagList = listOf(selectableTag), primaryTagId = null)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-4178547d-4ad2-4d73-a5e3-68e4350e7dd9 TC-fc9a90ad-aa02-460e-b0dc-7e42d8bfce62 연결된 완료된 태그의 연결과 대표 태그 지정도 상태에 채운다") {
            runTest(mainDispatcher) {
                val selectableTag = tag(title = FIRST_TAG_TITLE).copy(isFinished = false)
                val finishedTag = tag(title = SECOND_TAG_TITLE).copy(isFinished = true)
                val memo = memo().copy(primaryTagId = finishedTag.id)
                val viewModel =
                    viewModel(
                        id = memo.id,
                        tagListFlow = flowOf(Result.success(listOf(selectableTag))),
                        memoTagFlow = flowOf(Result.success(listOf(selectableTag, finishedTag))),
                        memoFlow = flowOf(Result.success(memo)),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe PrimaryTagInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe
                        PrimaryTagInputUiState(selectedTagList = listOf(selectableTag, finishedTag), primaryTagId = finishedTag.id)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-5b370c4c-d285-41ba-965b-da7e6ecf8c95 TC-8a88520a-5d49-4adb-abcc-d21a05f7ead8 연결된 완료된 태그를 선택한 것으로 표시한다") {
            runTest(mainDispatcher) {
                val selectableTag = tag(title = FIRST_TAG_TITLE).copy(isFinished = false)
                val finishedTag = tag(title = SECOND_TAG_TITLE).copy(isFinished = true)
                val memo = memo().copy(primaryTagId = null)
                val viewModel =
                    viewModel(
                        id = memo.id,
                        tagListFlow = flowOf(Result.success(listOf(selectableTag))),
                        memoTagFlow = flowOf(Result.success(listOf(finishedTag))),
                        memoFlow = flowOf(Result.success(memo)),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe PrimaryTagInputUiState()
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe
                        PrimaryTagInputUiState(selectedTagList = listOf(finishedTag), primaryTagId = null)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-435c14a0-7434-48a6-9775-b8910c85738a 연결이 해제되면 선택 상태에서도 빠진다") {
            runTest(mainDispatcher) {
                val finishedTag = tag(title = SECOND_TAG_TITLE).copy(isFinished = true)
                val memo = memo().copy(primaryTagId = null)
                val memoTagFlow = MutableStateFlow(Result.success(listOf(finishedTag)))
                val viewModel =
                    viewModel(
                        id = memo.id,
                        memoTagFlow = memoTagFlow,
                        memoFlow = flowOf(Result.success(memo)),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe PrimaryTagInputUiState()
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe PrimaryTagInputUiState(selectedTagList = listOf(finishedTag), primaryTagId = null)

                    memoTagFlow.value = Result.success(emptyList())
                    advanceUntilIdle()

                    expectMostRecentItem() shouldBe PrimaryTagInputUiState(selectedTagList = emptyList(), primaryTagId = null)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-130270d5-4801-4215-b84d-029a6f8d8b96 태그를 선택하면 그 메모와 태그의 연결 추가를 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val tagId = Arb.kotlinUuid().next()
                val addMemoTagUseCase = mockk<AddMemoTagUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, addMemoTagUseCase = addMemoTagUseCase)

                viewModel.selectTag(tagId = tagId)
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoTagUseCase(AddMemoTagUseCase.Parameter(memoId = id, tagId = tagId)) }
            }
        }

        test("TC-278d2a9d-3386-4cee-a542-56f2577f0050 태그 선택을 해제하면 그 메모와 태그의 연결 제거를 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val tagId = Arb.kotlinUuid().next()
                val removeMemoTagUseCase = mockk<RemoveMemoTagUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, removeMemoTagUseCase = removeMemoTagUseCase)

                viewModel.unselectTag(tagId = tagId)
                advanceUntilIdle()

                coVerify(exactly = 1) { removeMemoTagUseCase(RemoveMemoTagUseCase.Parameter(memoId = id, tagId = tagId)) }
            }
        }

        test("TC-121409a2-4451-472a-bd3b-c6986bf6ff27 대표 태그를 지정하면 그 메모의 대표 태그 지정을 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val tagId = Arb.kotlinUuid().next()
                val setMemoPrimaryTagUseCase = mockk<SetMemoPrimaryTagUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, setMemoPrimaryTagUseCase = setMemoPrimaryTagUseCase)

                viewModel.selectPrimaryTag(tagId = tagId)
                advanceUntilIdle()

                coVerify(exactly = 1) { setMemoPrimaryTagUseCase(SetMemoPrimaryTagUseCase.Parameter(memoId = id, tagId = tagId)) }
            }
        }

        test("TC-8f163fe3-4081-49db-adc8-22e85df13732 대표 태그 지정을 해제하면 그 메모의 대표 태그 해제를 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val unsetMemoPrimaryTagUseCase = mockk<UnsetMemoPrimaryTagUseCase>(relaxed = true)
                val viewModel = viewModel(id = id, unsetMemoPrimaryTagUseCase = unsetMemoPrimaryTagUseCase)

                viewModel.unselectPrimaryTag()
                advanceUntilIdle()

                coVerify(exactly = 1) { unsetMemoPrimaryTagUseCase(id) }
            }
        }

        test("TC-39024d94-6c0e-4735-852c-1a56f7a559c3 앞선 태그 변경이 처리 중이어도 뒤이은 태그 변경을 처리한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val firstTagId = Arb.kotlinUuid().next()
                val secondTagId = Arb.kotlinUuid().next()
                val completion = CompletableDeferred<Result<Unit>>()
                val addMemoTagUseCase = mockk<AddMemoTagUseCase>()
                coEvery { addMemoTagUseCase(any()) } coAnswers { completion.await() }
                val viewModel = viewModel(id = id, addMemoTagUseCase = addMemoTagUseCase)

                viewModel.selectTag(tagId = firstTagId)
                runCurrent()
                viewModel.selectTag(tagId = secondTagId)
                runCurrent()
                completion.complete(Result.success(Unit))
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoTagUseCase(AddMemoTagUseCase.Parameter(memoId = id, tagId = firstTagId)) }
                coVerify(exactly = 1) { addMemoTagUseCase(AddMemoTagUseCase.Parameter(memoId = id, tagId = secondTagId)) }
            }
        }
        searchTests()
        applyDelayTests()
        blankQueryTests()
        duplicateRequestTests()
        searchFailureTests()
    }

    private fun searchFailureTests() {
        test("TC-02face70-57f7-427e-8efb-51cb18d0b37d 검색어를 바꿔 다시 조회하다 실패하면 이전 태그를 남기지 않는다") {
            runTest(mainDispatcher) {
                val tagList = List(2) { tag() }
                val id = Arb.kotlinUuid().next()
                val pageMemoSelectableTagUseCase = mockk<PageMemoSelectableTagUseCase>()
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = ""))
                } returns flowOf(Result.success(PagingData.from(tagList)))
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = SEARCH_QUERY))
                } returns flowOf(Result.failure(IllegalStateException()))
                val viewModel = viewModel(id = id, pageMemoSelectableTagUseCase = pageMemoSelectableTagUseCase)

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
        test("TC-70938ef2-fc50-498e-9890-96e03ab30a4e 검색어가 바뀌면 새 검색어 기준으로 선택 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val allTagList = List(2) { tag() }
                val matchedTagList = listOf(allTagList.first())
                val pageMemoSelectableTagUseCase = mockk<PageMemoSelectableTagUseCase>()
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = ""))
                } returns flowOf(Result.success(PagingData.from(allTagList)))
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = SEARCH_QUERY))
                } returns flowOf(Result.success(PagingData.from(matchedTagList)))
                val viewModel = viewModel(id = id, pageMemoSelectableTagUseCase = pageMemoSelectableTagUseCase)

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allTagList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe matchedTagList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private fun applyDelayTests() {
        test("TC-de371d99-7013-4f2f-adad-551f62a924a9 연속으로 입력하는 동안에는 마지막 검색어만 선택 목록에 반영된다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val allTagList = List(3) { tag() }
                val middleTagList = allTagList.take(2)
                val matchedTagList = allTagList.take(1)
                val pageMemoSelectableTagUseCase = mockk<PageMemoSelectableTagUseCase>()
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = ""))
                } returns flowOf(Result.success(PagingData.from(allTagList)))
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = MIDDLE_SEARCH_QUERY))
                } returns flowOf(Result.success(PagingData.from(middleTagList)))
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = SEARCH_QUERY))
                } returns flowOf(Result.success(PagingData.from(matchedTagList)))
                val viewModel = viewModel(id = id, pageMemoSelectableTagUseCase = pageMemoSelectableTagUseCase)

                viewModel.tagPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe allTagList

                    viewModel.updateQuery(MIDDLE_SEARCH_QUERY)
                    // 입력을 멈추지 않은 상태를 만들려고 반영 시간보다 짧게 둔다.
                    advanceTimeBy(INPUT_IDLE_DELAY / 2)
                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    flowOf(awaitItem()).asSnapshot() shouldBe matchedTagList
                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private fun blankQueryTests() {
        test("TC-9b897170-7624-4db6-94ab-8581958c9dce 검색어를 지우면 기다리지 않고 선택 목록이 되돌아온다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val allTagList = List(2) { tag() }
                val matchedTagList = listOf(allTagList.first())
                val pageMemoSelectableTagUseCase = mockk<PageMemoSelectableTagUseCase>()
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = ""))
                } returns flowOf(Result.success(PagingData.from(allTagList)))
                every {
                    pageMemoSelectableTagUseCase(parameter = PageMemoSelectableTagUseCase.Parameter(memoId = id, query = SEARCH_QUERY))
                } returns flowOf(Result.success(PagingData.from(matchedTagList)))
                val viewModel = viewModel(id = id, pageMemoSelectableTagUseCase = pageMemoSelectableTagUseCase)

                viewModel.tagPagingData.test {
                    awaitItem()
                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()
                    flowOf(awaitItem()).asSnapshot() shouldBe matchedTagList

                    viewModel.updateQuery("")
                    runCurrent()

                    flowOf(awaitItem()).asSnapshot() shouldBe allTagList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-bf5773db-dde5-48d8-bf92-c187f625608c 검색어를 바꿔도 선택한 것으로 표시하는 태그는 그대로다") {
            runTest(mainDispatcher) {
                val selectedTagList = List(2) { tag() }
                val viewModel =
                    viewModel(
                        memoTagFlow = flowOf(Result.success(selectedTagList)),
                        memoFlow = flowOf(Result.success(null)),
                    )

                viewModel.uiState.test {
                    awaitItem() shouldBe PrimaryTagInputUiState()
                    advanceUntilIdle()
                    expectMostRecentItem().selectedTagList shouldBe selectedTagList

                    viewModel.updateQuery(SEARCH_QUERY)
                    advanceUntilIdle()

                    val uiState = expectMostRecentItem()
                    uiState.selectedTagList shouldBe selectedTagList
                    uiState.appliedQuery shouldBe SEARCH_QUERY
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }
    }

    private fun duplicateRequestTests() {
        test("같은 태그 선택, 선택 해제, 대표 태그 지정이 진행 중일 때 다시 요청하면 한 번만 실행한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val tagId = Arb.kotlinUuid().next()
                val addMemoTagUseCase = mockk<AddMemoTagUseCase>(relaxed = true)
                val removeMemoTagUseCase = mockk<RemoveMemoTagUseCase>(relaxed = true)
                val setMemoPrimaryTagUseCase = mockk<SetMemoPrimaryTagUseCase>(relaxed = true)
                val unsetMemoPrimaryTagUseCase = mockk<UnsetMemoPrimaryTagUseCase>(relaxed = true)
                val viewModel =
                    viewModel(
                        id = id,
                        addMemoTagUseCase = addMemoTagUseCase,
                        removeMemoTagUseCase = removeMemoTagUseCase,
                        setMemoPrimaryTagUseCase = setMemoPrimaryTagUseCase,
                        unsetMemoPrimaryTagUseCase = unsetMemoPrimaryTagUseCase,
                    )

                repeat(2) {
                    viewModel.selectTag(tagId = tagId)
                    viewModel.unselectTag(tagId = tagId)
                    viewModel.selectPrimaryTag(tagId = tagId)
                    viewModel.unselectPrimaryTag()
                }
                advanceUntilIdle()

                coVerify(exactly = 1) { addMemoTagUseCase(parameter = AddMemoTagUseCase.Parameter(memoId = id, tagId = tagId)) }
                coVerify(exactly = 1) { removeMemoTagUseCase(parameter = RemoveMemoTagUseCase.Parameter(memoId = id, tagId = tagId)) }
                coVerify(exactly = 1) { setMemoPrimaryTagUseCase(parameter = SetMemoPrimaryTagUseCase.Parameter(memoId = id, tagId = tagId)) }
                coVerify(exactly = 1) { unsetMemoPrimaryTagUseCase(parameter = id) }
            }
        }
    }

    public companion object {
        private const val FIRST_TAG_TITLE = "AAA"
        private const val SECOND_TAG_TITLE = "BBB"
        private const val THIRD_TAG_TITLE = "CCC"
        private const val SEARCH_QUERY = "Travel"
        private const val MIDDLE_SEARCH_QUERY = "Trav"

        private fun memo(): Memo =
            Arb
                .memo()
                .next()
                .copy(
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun tag(): Tag =
            Arb
                .tag()
                .next()
                .copy(
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        // 정렬 순서가 검증 대상인 케이스에서는 제목만 고정한다.
        private fun tag(title: String): Tag = tag().let { tag -> tag.copy(detail = tag.detail.copy(title = title)) }

        private fun viewModel(
            id: Uuid = Arb.kotlinUuid().next(),
            tagListFlow: Flow<Result<List<Tag>>> = emptyFlow(),
            memoTagFlow: Flow<Result<List<Tag>>> = emptyFlow(),
            memoFlow: Flow<Result<Memo?>> = emptyFlow(),
            addMemoTagUseCase: AddMemoTagUseCase = mockk(relaxed = true),
            removeMemoTagUseCase: RemoveMemoTagUseCase = mockk(relaxed = true),
            setMemoPrimaryTagUseCase: SetMemoPrimaryTagUseCase = mockk(relaxed = true),
            unsetMemoPrimaryTagUseCase: UnsetMemoPrimaryTagUseCase = mockk(relaxed = true),
            pageMemoSelectableTagUseCase: PageMemoSelectableTagUseCase =
                mockk<PageMemoSelectableTagUseCase>().apply {
                    every { this@apply(any()) } returns tagListFlow.map { result -> result.map { tagList -> PagingData.from(tagList) } }
                },
        ): MemoTagViewModel {
            val getMemoTagUseCase = mockk<GetMemoTagUseCase>()
            every { getMemoTagUseCase(any()) } returns memoTagFlow

            val findMemoUseCase = mockk<FindMemoUseCase>()
            every { findMemoUseCase(any()) } returns memoFlow

            return MemoTagViewModel(
                id = id,
                pageMemoSelectableTagUseCase = pageMemoSelectableTagUseCase,
                getMemoTagUseCase = getMemoTagUseCase,
                findMemoUseCase = findMemoUseCase,
                addMemoTagUseCase = addMemoTagUseCase,
                removeMemoTagUseCase = removeMemoTagUseCase,
                setMemoPrimaryTagUseCase = setMemoPrimaryTagUseCase,
                unsetMemoPrimaryTagUseCase = unsetMemoPrimaryTagUseCase,
            )
        }
    }
}
