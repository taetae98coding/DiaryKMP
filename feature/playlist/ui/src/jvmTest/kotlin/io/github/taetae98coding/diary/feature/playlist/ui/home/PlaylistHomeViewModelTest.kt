@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.playlist.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.compose.music.MusicListEffect
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.playlist.Music
import io.github.taetae98coding.diary.core.model.playlist.MusicDetail
import io.github.taetae98coding.diary.core.testing.playlist.music
import io.github.taetae98coding.diary.core.testing.playlist.musicDetail
import io.github.taetae98coding.diary.domain.playlist.usecase.DeleteMusicUseCase
import io.github.taetae98coding.diary.domain.playlist.usecase.PageMusicUseCase
import io.github.taetae98coding.diary.domain.playlist.usecase.RestoreMusicUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Instant
import kotlin.uuid.Uuid

class PlaylistHomeViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-97f58e54-aa0d-407e-b435-dc552077fa0c 조회한 곡 페이지를 그대로 노출한다") {
            runTest(mainDispatcher) {
                val musicList = listOf(music(title = "Alpha"), music(title = "Bravo"))
                val viewModel = viewModel(pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(musicList))))

                flowOf(viewModel.musicPagingData.first()).asSnapshot() shouldBe musicList
            }
        }

        test("TC-8e7af4ed-f007-498f-8e92-5d1c37f8dd36 곡 페이지 조회에 실패하면 빈 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val viewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.failure(IllegalStateException()))),
                    )

                flowOf(viewModel.musicPagingData.first()).asSnapshot().shouldBeEmpty()
            }
        }

        test("TC-dd670125-228a-4168-9d06-dce88416c41d 저장된 곡이 바뀌면 바뀐 페이지를 노출한다") {
            runTest(mainDispatcher) {
                val beforeMusicList = listOf(music(title = "Alpha"))
                val afterMusicList = listOf(music(title = "Alpha"), music(title = "Bravo"))
                val musicListFlow = MutableStateFlow(Result.success(beforeMusicList))
                val viewModel = viewModel(pageMusicUseCase = pageMusicUseCase(musicListFlow = musicListFlow))

                viewModel.musicPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe beforeMusicList

                    musicListFlow.value = Result.success(afterMusicList)

                    flowOf(awaitItem()).asSnapshot() shouldBe afterMusicList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-45bc7f0a-99ae-4a0d-bdef-16fc581a4c68 곡을 추가하면 별도 조작 없이 그 곡이 든 목록을 노출한다") {
            runTest(mainDispatcher) {
                val existing =
                    music(
                        title =
                            "existing" +
                                Arb
                                    .int()
                                    .next()
                                    .toString()
                                    .filter(Char::isDigit),
                    )
                val added =
                    music(
                        title =
                            "added" +
                                Arb
                                    .int()
                                    .next()
                                    .toString()
                                    .filter(Char::isDigit),
                    )
                val musicListFlow = MutableStateFlow(Result.success(listOf(existing)))
                val viewModel = viewModel(pageMusicUseCase = pageMusicUseCase(musicListFlow = musicListFlow))

                viewModel.musicPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe listOf(existing)

                    musicListFlow.value = Result.success(listOf(existing, added))

                    flowOf(awaitItem()).asSnapshot() shouldBe listOf(existing, added)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-7b479c76-f086-4f5e-9a12-08f8adcf789d 처음 정렬은 제목순이다") {
            runTest(mainDispatcher) {
                val viewModel = viewModel(pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))))

                viewModel.sortUiState.test {
                    awaitItem() shouldBe ListSortUiState(sort = ListSort.TITLE)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-bef95943-2950-4781-affc-6ac642c55d5e 정렬을 바꾸면 그 정렬로 목록을 다시 조회한다") {
            runTest(mainDispatcher) {
                val titleMusicList = listOf(music(title = "Alpha"), music(title = "Bravo"))
                val recentlyUpdatedMusicList = listOf(music(title = "Bravo"), music(title = "Alpha"))
                val pageMusicUseCase = mockk<PageMusicUseCase>()
                every { pageMusicUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(PagingData.from(titleMusicList)))
                every { pageMusicUseCase(parameter = ListSort.RECENTLY_UPDATED) } returns
                    flowOf(Result.success(PagingData.from(recentlyUpdatedMusicList)))
                val viewModel = viewModel(pageMusicUseCase = pageMusicUseCase)

                viewModel.sortUiState.test {
                    awaitItem() shouldBe ListSortUiState(sort = ListSort.TITLE)

                    viewModel.select(sort = ListSort.RECENTLY_UPDATED)
                    advanceUntilIdle()

                    awaitItem() shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.musicPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe recentlyUpdatedMusicList
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

        test("TC-45d9ba5d-d195-4b4e-beb6-42953f6c755e 지금 선택된 정렬을 다시 골라도 목록을 다시 조회하지 않는다") {
            runTest(mainDispatcher) {
                val musicList = List(2) { Arb.music().next() }
                val pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(musicList)))
                val viewModel = viewModel(pageMusicUseCase = pageMusicUseCase)

                viewModel.musicPagingData.test {
                    flowOf(awaitItem()).asSnapshot() shouldBe musicList

                    viewModel.select(sort = ListSort.TITLE)
                    advanceUntilIdle()

                    expectNoEvents()
                    cancelAndIgnoreRemainingEvents()
                }
                viewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.TITLE)
                }
                coVerify(exactly = 1) { pageMusicUseCase(parameter = ListSort.TITLE) }
            }
        }

        test("TC-ff15c7c9-72fc-41ce-8f6f-cc0d4f27cd40 저장 상태로 다시 만든 ViewModel은 고른 정렬로 시작한다") {
            runTest(mainDispatcher) {
                val savedStateHandle = SavedStateHandle()
                val selectedViewModel = viewModel(pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))), savedStateHandle = savedStateHandle)
                selectedViewModel.select(sort = ListSort.RECENTLY_UPDATED)
                advanceUntilIdle()

                val restoredViewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))),
                        savedStateHandle = SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }),
                    )

                restoredViewModel.sortUiState.test {
                    advanceUntilIdle()
                    expectMostRecentItem() shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
                }
            }
        }

        test("TC-9978aa69-9804-4ff3-bd5a-96492a93752c 삭제에 성공하면 그 곡의 삭제를 요청하고 삭제 안내를 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteMusicUseCase = mockk<DeleteMusicUseCase>()
                coEvery { deleteMusicUseCase(parameter = id) } returns Result.success(1)
                val viewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))),
                        deleteMusicUseCase = deleteMusicUseCase,
                    )

                viewModel.effect.test {
                    viewModel.delete(id = id)

                    awaitItem() shouldBe MusicListEffect.Deleted(id = id)
                    expectNoEvents()
                }
                coVerify(exactly = 1) { deleteMusicUseCase(parameter = id) }
            }
        }

        test("TC-c3ccf01d-a060-48b1-9a76-14991dd801b6 삭제가 저장되지 못하면 삭제 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val deleteMusicUseCase = mockk<DeleteMusicUseCase>()
                coEvery { deleteMusicUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))),
                        deleteMusicUseCase = deleteMusicUseCase,
                    )

                viewModel.effect.test {
                    viewModel.delete(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
            }
        }

        test("TC-e05d6154-dc88-4e4e-a0ea-737fef70dee5 실행 취소를 저장하지 못하면 별도 안내를 보내지 않는다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreMusicUseCase = mockk<RestoreMusicUseCase>()
                coEvery { restoreMusicUseCase(parameter = id) } returns Result.failure(IllegalStateException(Arb.string().next()))
                val viewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))),
                        restoreMusicUseCase = restoreMusicUseCase,
                    )

                viewModel.effect.test {
                    viewModel.restore(id = id)
                    advanceUntilIdle()

                    expectNoEvents()
                }
                coVerify(exactly = 1) { restoreMusicUseCase(parameter = id) }
            }
        }

        test("같은 곡의 삭제를 진행하는 중에 다시 삭제하면 삭제를 한 번만 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val gate = CompletableDeferred<Unit>()
                val deleteMusicUseCase = mockk<DeleteMusicUseCase>()
                coEvery { deleteMusicUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val viewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))),
                        deleteMusicUseCase = deleteMusicUseCase,
                    )

                viewModel.delete(id = id)
                viewModel.delete(id = id)
                runCurrent()
                gate.complete(Unit)
                advanceUntilIdle()

                coVerify(exactly = 1) { deleteMusicUseCase(parameter = id) }
            }
        }

        test("같은 곡의 실행 취소를 진행하는 중에 다시 실행 취소하면 한 번만 요청한다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val gate = CompletableDeferred<Unit>()
                val restoreMusicUseCase = mockk<RestoreMusicUseCase>()
                coEvery { restoreMusicUseCase(parameter = id) } coAnswers {
                    gate.await()
                    Result.success(1)
                }
                val viewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))),
                        restoreMusicUseCase = restoreMusicUseCase,
                    )

                viewModel.restore(id = id)
                viewModel.restore(id = id)
                runCurrent()
                gate.complete(Unit)
                advanceUntilIdle()

                coVerify(exactly = 1) { restoreMusicUseCase(parameter = id) }
            }
        }

        test("TC-7063f073-eeea-4c54-ab31-f9d65df23d44 실행 취소하면 그 곡의 삭제를 되돌리는 요청을 한 번 보낸다") {
            runTest(mainDispatcher) {
                val id = Arb.kotlinUuid().next()
                val restoreMusicUseCase = mockk<RestoreMusicUseCase>()
                coEvery { restoreMusicUseCase(parameter = id) } returns Result.success(1)
                val viewModel =
                    viewModel(
                        pageMusicUseCase = pageMusicUseCase(musicListFlow = flowOf(Result.success(emptyList()))),
                        restoreMusicUseCase = restoreMusicUseCase,
                    )

                viewModel.restore(id = id)
                advanceUntilIdle()

                coVerify(exactly = 1) { restoreMusicUseCase(parameter = id) }
            }
        }
    }

    private companion object {
        private fun viewModel(
            pageMusicUseCase: PageMusicUseCase,
            deleteMusicUseCase: DeleteMusicUseCase = mockk(),
            restoreMusicUseCase: RestoreMusicUseCase = mockk(),
            savedStateHandle: SavedStateHandle = SavedStateHandle(),
        ): PlaylistHomeViewModel =
            PlaylistHomeViewModel(
                savedStateHandle = savedStateHandle,
                pageMusicUseCase = pageMusicUseCase,
                deleteMusicUseCase = deleteMusicUseCase,
                restoreMusicUseCase = restoreMusicUseCase,
            )

        private fun pageMusicUseCase(musicListFlow: Flow<Result<List<Music>>>): PageMusicUseCase {
            val pageMusicUseCase = mockk<PageMusicUseCase>()
            every { pageMusicUseCase(parameter = ListSort.TITLE) } returns
                musicListFlow.map { result -> result.map { musicList -> PagingData.from(musicList) } }

            return pageMusicUseCase
        }

        private fun music(title: String): Music {
            val detail =
                Arb
                    .musicDetail()
                    .next()
                    .copy(
                        title = title,
                    )

            return Music(
                id = Uuid.random(),
                detail = detail,
                isDeleted = false,
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )
        }
    }
}
