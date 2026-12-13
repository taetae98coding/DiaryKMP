@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.file.ui.detail

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.file.DiaryFile
import io.github.taetae98coding.diary.core.model.file.DiaryFileDetail
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import io.github.taetae98coding.diary.core.testing.file.diaryFile
import io.github.taetae98coding.diary.core.testing.file.diaryFileDetail
import io.github.taetae98coding.diary.core.testing.file.downloadedFile
import io.github.taetae98coding.diary.domain.file.exception.FileNameBlankException
import io.github.taetae98coding.diary.domain.file.exception.FileNameTooLongException
import io.github.taetae98coding.diary.domain.file.exception.FileTitleBlankException
import io.github.taetae98coding.diary.domain.file.usecase.DeleteDownloadedFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.DownloadFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.FetchFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.SaveDownloadedFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.UpdateFileUseCase
import io.github.taetae98coding.diary.feature.file.ui.saver.FileSaveResult
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

class FileDetailViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-311eb985-5d6a-4316-84a7-42877c30c595 불러오는 동안에는 불러오는 중 상태다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val fetchUseCase = mockk<FetchFileUseCase>()
                coEvery { fetchUseCase(parameter = file.id) } coAnswers { awaitCancellation() }
                val viewModel = viewModel(id = file.id, fetchUseCase = fetchUseCase)

                backgroundScope.launch { viewModel.uiState.collect {} }
                viewModel.fetch()
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Loading
            }
        }

        test("TC-e4524154-e04b-42b6-9605-e64a8873f7a5 불러오기에 실패하면 실패 상태다") {
            runTest(mainDispatcher) {
                listOf<Throwable>(NoSuchElementException(Arb.string().next()), IllegalStateException(Arb.string().next())).forEach { throwable ->
                    val id = Arb.kotlinUuid().next()
                    val fetchUseCase = mockk<FetchFileUseCase>()
                    coEvery { fetchUseCase(parameter = id) } returns Result.failure(throwable)
                    val viewModel = viewModel(id = id, fetchUseCase = fetchUseCase)

                    backgroundScope.launch { viewModel.uiState.collect {} }
                    viewModel.fetch()
                    advanceUntilIdle()

                    viewModel.uiState.value shouldBe FileDetailUiState.Failed
                }
            }
        }

        test("TC-fe3f9a4f-fa53-4bb3-9856-89b2ee6d2f1c 실패한 뒤 다시 시도하면 다시 불러오고 그동안 불러오는 중 상태다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val response = CompletableDeferred<Result<DiaryFile>>()
                val fetchUseCase = mockk<FetchFileUseCase>()
                coEvery { fetchUseCase(parameter = file.id) } returns Result.failure(IllegalStateException()) coAndThen { response.await() }
                val viewModel = viewModel(id = file.id, fetchUseCase = fetchUseCase)

                backgroundScope.launch { viewModel.uiState.collect {} }
                viewModel.fetch()
                advanceUntilIdle()
                viewModel.retry()
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Loading
                coVerify(exactly = 2) { fetchUseCase(parameter = file.id) }

                response.complete(Result.success(file))
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
            }
        }

        test("TC-1f753104-5be1-47c2-a16c-5ae4605d9545 불러오는 중에 다시 시도를 반복해도 다시 시도 한 번에 대해서만 불러온다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val response = CompletableDeferred<Result<DiaryFile>>()
                val fetchUseCase = mockk<FetchFileUseCase>()
                coEvery { fetchUseCase(parameter = file.id) } returns Result.failure(IllegalStateException()) coAndThen { response.await() }
                val viewModel = viewModel(id = file.id, fetchUseCase = fetchUseCase)

                backgroundScope.launch { viewModel.uiState.collect {} }
                viewModel.fetch()
                advanceUntilIdle()
                viewModel.retry()
                advanceUntilIdle()
                viewModel.retry()
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Loading
                coVerify(exactly = 2) { fetchUseCase(parameter = file.id) }

                response.complete(Result.success(file))
                advanceUntilIdle()
                viewModel.retry()
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
                coVerify(exactly = 2) { fetchUseCase(parameter = file.id) }
            }
        }

        test("TC-9f38cac4-1cbb-49b5-851f-b225f44255eb TC-a3f4dfdb-e1bd-45c2-9cfc-36710034083e 불러오기에 성공하면 이 파일의 정보를 한 번 불러와 내용 상태가 된다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val fetchUseCase = mockk<FetchFileUseCase>()
                coEvery { fetchUseCase(parameter = file.id) } returns Result.success(file)
                val viewModel = viewModel(id = file.id, fetchUseCase = fetchUseCase)

                backgroundScope.launch { viewModel.uiState.collect {} }
                viewModel.fetch()
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
                coVerify(exactly = 1) { fetchUseCase(parameter = file.id) }
            }
        }

        test("TC-3c33f9db-bb3b-447e-8109-25ac4c34aad4 화면에 다시 들어와도 이미 불러온 정보를 다시 불러오지 않는다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val fetchUseCase = mockk<FetchFileUseCase>()
                coEvery { fetchUseCase(parameter = file.id) } returns Result.success(file)
                val viewModel = viewModel(id = file.id, fetchUseCase = fetchUseCase)

                viewModel.fetch()
                advanceUntilIdle()
                viewModel.fetch()
                advanceUntilIdle()

                coVerify(exactly = 1) { fetchUseCase(parameter = file.id) }
            }
        }

        test("TC-f4446f67-dd3d-4b7f-a77f-d426fff2763d TC-fc9976b9-ffb7-40c5-b037-cbf6a3b979f4 TC-049583bf-ac42-46b6-b79f-1c00b4f53ba3 TC-b4b5c536-1561-4a32-a836-c3a4358e907b 수정 성립 조건을 어기면 이유별로 알리고 내용은 바뀌지 않는다") {
            runTest(mainDispatcher) {
                listOf(
                    FileTitleBlankException() to FileDetailEffect.TitleBlank,
                    FileNameBlankException() to FileDetailEffect.NameBlank,
                    FileNameTooLongException() to FileDetailEffect.NameTooLong,
                ).forEach { (throwable, expected) ->
                    val file = Arb.diaryFile().next()
                    val updateUseCase = mockk<UpdateFileUseCase>()
                    coEvery { updateUseCase(parameter = any()) } returns Result.failure(throwable)
                    val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase)

                    viewModel.effect.test {
                        viewModel.update(detail = Arb.diaryFileDetail().next())
                        awaitItem() shouldBe expected
                    }
                    viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
                }
            }
        }

        test("TC-d7989670-bd8b-4ee2-b182-7ccea3e78db5 TC-cea02561-804f-4c46-99c6-404560236918 수정에 성공하면 알리고 서버가 돌려준 값이 저장된 값이 된다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val detail = Arb.diaryFileDetail().next()
                val updated = file.copy(name = detail.name, title = Arb.string().next(), description = detail.description)
                val updateUseCase = mockk<UpdateFileUseCase>()
                coEvery { updateUseCase(parameter = UpdateFileUseCase.Parameter(id = file.id, detail = detail)) } returns Result.success(updated)
                val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase)

                viewModel.effect.test {
                    viewModel.update(detail = detail)
                    awaitItem() shouldBe FileDetailEffect.UpdateSucceeded
                }

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = updated)
                coVerify(exactly = 1) { updateUseCase(parameter = UpdateFileUseCase.Parameter(id = file.id, detail = detail)) }
            }
        }

        test("TC-e003678c-6093-4a0b-a547-529034563a5b 수정하는 동안 진행 중이고 다시 실행해도 한 번만 보낸다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val updateUseCase = mockk<UpdateFileUseCase>()
                coEvery { updateUseCase(parameter = any()) } coAnswers { awaitCancellation() }
                val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase)

                viewModel.update(detail = Arb.diaryFileDetail().next())
                advanceUntilIdle()
                viewModel.update(detail = Arb.diaryFileDetail().next())
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file, isUpdateInProgress = true)
                coVerify(exactly = 1) { updateUseCase(parameter = any()) }
            }
        }

        test("TC-960b0057-5c59-4e39-a64b-9505dce274f6 수정에 실패하면 실패를 알리고 저장된 값은 그대로다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val updateUseCase = mockk<UpdateFileUseCase>()
                coEvery { updateUseCase(parameter = any()) } returns Result.failure(IllegalStateException())
                val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase)

                viewModel.effect.test {
                    viewModel.update(detail = Arb.diaryFileDetail().next())
                    awaitItem() shouldBe FileDetailEffect.UpdateFailed
                }

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
            }
        }

        test("TC-8a9c6995-d9cd-4082-ba1f-e2019e03b8fe 다운로드는 마지막으로 저장된 파일로 내려받는다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val updated = file.copy(name = "saved-${Arb.int().next()}.txt")
                val updateUseCase = mockk<UpdateFileUseCase>()
                coEvery { updateUseCase(parameter = any()) } returns Result.success(updated)
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = any()) } returns Result.success(Arb.downloadedFile().next().copy(name = updated.name))
                val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase, downloadUseCase = downloadUseCase)

                viewModel.download()
                advanceUntilIdle()
                viewModel.update(detail = Arb.diaryFileDetail().next())
                advanceUntilIdle()
                viewModel.download()
                advanceUntilIdle()

                coVerify(exactly = 1) { downloadUseCase(parameter = file) }
                coVerify(exactly = 1) { downloadUseCase(parameter = updated) }
            }
        }

        test("TC-3db2ad43-e11a-4aeb-ba5d-8782fc472d69 내려받는 동안 진행 중이고 다시 실행해도 한 번만 내려받는다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = file) } coAnswers { awaitCancellation() }
                val viewModel = loadedViewModel(file = file, downloadUseCase = downloadUseCase)

                viewModel.download()
                advanceUntilIdle()
                viewModel.download()
                advanceUntilIdle()

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file, isDownloadInProgress = true)
                coVerify(exactly = 1) { downloadUseCase(parameter = file) }
            }
        }

        test("TC-4cbb7ce1-afec-40ab-996f-c7ee4fd52696 TC-cf09617d-c522-4e87-8828-8c8452820ce6 끝까지 받으면 받은 파일로 저장 창을 열고 진행 중이 끝난다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val downloaded = Arb.downloadedFile().next()
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = file) } returns Result.success(downloaded)
                val viewModel = loadedViewModel(file = file, downloadUseCase = downloadUseCase)

                viewModel.effect.test {
                    viewModel.download()
                    awaitItem() shouldBe FileDetailEffect.RequestSave(file = downloaded)
                }

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
            }
        }

        test("TC-bdea0fae-415f-47e3-b022-d3966ab26e49 TC-cf09617d-c522-4e87-8828-8c8452820ce6 받지 못하면 저장 창을 열지 않고 실패를 알리며 진행 중이 끝난다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = file) } returns Result.failure(IllegalStateException())
                val viewModel = loadedViewModel(file = file, downloadUseCase = downloadUseCase)

                viewModel.effect.test {
                    viewModel.download()
                    awaitItem() shouldBe FileDetailEffect.DownloadFailed
                    expectNoEvents()
                }

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
            }
        }

        test("TC-d77245dc-0e8e-45b6-87c3-c54b29860c5b TC-cf09617d-c522-4e87-8828-8c8452820ce6 저장 창에서 저장하면 성공을 알리고 받은 임시 파일을 지운다") {
            runTest(mainDispatcher) {
                val destination = Arb.string().next()

                listOf<(DownloadedFile) -> FileSaveResult>(
                    { file -> FileSaveResult.Picked(file = file, destination = destination) },
                    { file -> FileSaveResult.Saved(file = file) },
                ).forEach { resultOf ->
                    val downloaded = Arb.downloadedFile().next()
                    val saveUseCase = mockk<SaveDownloadedFileUseCase>()
                    coEvery { saveUseCase(parameter = SaveDownloadedFileUseCase.Parameter(file = downloaded, destination = destination)) } returns Result.success(Unit)
                    val deleteUseCase = mockk<DeleteDownloadedFileUseCase>()
                    coEvery { deleteUseCase(parameter = downloaded) } returns Result.success(Unit)
                    val viewModel = loadedViewModel(file = Arb.diaryFile().next(), saveUseCase = saveUseCase, deleteUseCase = deleteUseCase)

                    viewModel.effect.test {
                        viewModel.onSaveResult(result = resultOf(downloaded))
                        advanceUntilIdle()

                        awaitItem() shouldBe FileDetailEffect.DownloadSucceeded
                        expectNoEvents()
                    }

                    coVerify(exactly = 1) { deleteUseCase(parameter = downloaded) }
                }
            }
        }

        test("TC-272920b8-5136-4bce-acd7-0d380baf9213 TC-cf09617d-c522-4e87-8828-8c8452820ce6 고른 곳에 쓰지 못하면 저장 위치에 저장하지 못했다고 알리고 받은 임시 파일을 지운다") {
            runTest(mainDispatcher) {
                val downloaded = Arb.downloadedFile().next()
                val destination = Arb.string().next()
                val saveUseCase = mockk<SaveDownloadedFileUseCase>()
                coEvery { saveUseCase(parameter = SaveDownloadedFileUseCase.Parameter(file = downloaded, destination = destination)) } returns Result.failure(IllegalStateException())
                val deleteUseCase = mockk<DeleteDownloadedFileUseCase>()
                coEvery { deleteUseCase(parameter = downloaded) } returns Result.success(Unit)
                val viewModel = loadedViewModel(file = Arb.diaryFile().next(), saveUseCase = saveUseCase, deleteUseCase = deleteUseCase)

                viewModel.effect.test {
                    viewModel.onSaveResult(result = FileSaveResult.Picked(file = downloaded, destination = destination))
                    advanceUntilIdle()

                    awaitItem() shouldBe FileDetailEffect.SaveLocationFailed
                    expectNoEvents()
                }

                coVerify(exactly = 1) { deleteUseCase(parameter = downloaded) }
            }
        }

        test("TC-ec0039e1-410e-4183-b31f-39ed1bc37a35 TC-cf09617d-c522-4e87-8828-8c8452820ce6 저장 창을 취소하면 아무것도 알리지 않고 받은 임시 파일을 지운다") {
            runTest(mainDispatcher) {
                val downloaded = Arb.downloadedFile().next()
                val saveUseCase = mockk<SaveDownloadedFileUseCase>()
                val deleteUseCase = mockk<DeleteDownloadedFileUseCase>()
                coEvery { deleteUseCase(parameter = downloaded) } returns Result.success(Unit)
                val viewModel = loadedViewModel(file = Arb.diaryFile().next(), saveUseCase = saveUseCase, deleteUseCase = deleteUseCase)

                viewModel.effect.test {
                    viewModel.onSaveResult(result = FileSaveResult.Cancelled(file = downloaded))
                    advanceUntilIdle()

                    expectNoEvents()
                }

                coVerify(exactly = 0) { saveUseCase(parameter = any()) }
                coVerify(exactly = 1) { deleteUseCase(parameter = downloaded) }
            }
        }

        test("TC-c2f235d3-80b6-4642-a806-fcb0a3ab29f9 되살아난 화면이 파일 정보를 다시 불러오는 중이어도 저장 창의 결과를 받으면 고른 곳에 쓰고 성공을 알린다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val downloaded = Arb.downloadedFile().next()
                val destination = Arb.string().next()
                val fetchUseCase = mockk<FetchFileUseCase>()
                coEvery { fetchUseCase(parameter = file.id) } coAnswers { awaitCancellation() }
                val saveUseCase = mockk<SaveDownloadedFileUseCase>()
                coEvery { saveUseCase(parameter = SaveDownloadedFileUseCase.Parameter(file = downloaded, destination = destination)) } returns Result.success(Unit)
                val deleteUseCase = mockk<DeleteDownloadedFileUseCase>()
                coEvery { deleteUseCase(parameter = downloaded) } returns Result.success(Unit)
                val viewModel = viewModel(id = file.id, fetchUseCase = fetchUseCase, saveUseCase = saveUseCase, deleteUseCase = deleteUseCase)
                backgroundScope.launch { viewModel.uiState.collect {} }
                viewModel.fetch()
                advanceUntilIdle()

                viewModel.effect.test {
                    viewModel.onSaveResult(result = FileSaveResult.Picked(file = downloaded, destination = destination))
                    advanceUntilIdle()

                    awaitItem() shouldBe FileDetailEffect.DownloadSucceeded
                    expectNoEvents()
                }

                viewModel.uiState.value shouldBe FileDetailUiState.Loading
                coVerify(exactly = 1) { saveUseCase(parameter = SaveDownloadedFileUseCase.Parameter(file = downloaded, destination = destination)) }
                coVerify(exactly = 1) { deleteUseCase(parameter = downloaded) }
            }
        }

        test("TC-af219195-6e2b-4d01-a746-e1c0b05bd4c0 고른 곳에 쓰는 동안 진행 중이고 다시 실행해도 내려받지 않으며, 쓰기가 끝나면 진행 중이 끝난다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val downloaded = Arb.downloadedFile().next()
                val response = CompletableDeferred<Result<Unit>>()
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = file) } returns Result.success(downloaded)
                val saveUseCase = mockk<SaveDownloadedFileUseCase>()
                coEvery { saveUseCase(parameter = any()) } coAnswers { response.await() }
                val deleteUseCase = mockk<DeleteDownloadedFileUseCase>()
                coEvery { deleteUseCase(parameter = downloaded) } returns Result.success(Unit)
                val viewModel = loadedViewModel(file = file, downloadUseCase = downloadUseCase, saveUseCase = saveUseCase, deleteUseCase = deleteUseCase)

                viewModel.effect.test {
                    viewModel.download()
                    awaitItem() shouldBe FileDetailEffect.RequestSave(file = downloaded)
                    viewModel.onSaveResult(result = FileSaveResult.Picked(file = downloaded, destination = Arb.string().next()))
                    advanceUntilIdle()

                    viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file, isDownloadInProgress = true)
                    viewModel.download()
                    advanceUntilIdle()
                    expectNoEvents()

                    response.complete(Result.success(Unit))
                    awaitItem() shouldBe FileDetailEffect.DownloadSucceeded
                }

                viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file)
                coVerify(exactly = 1) { downloadUseCase(parameter = file) }
            }
        }

        test("같은 저장 결과를 처리하는 동안 다시 받아도 한 번만 처리한다") {
            runTest(mainDispatcher) {
                val downloaded = Arb.downloadedFile().next()
                val response = CompletableDeferred<Result<Unit>>()
                val saveUseCase = mockk<SaveDownloadedFileUseCase>()
                coEvery { saveUseCase(parameter = any()) } coAnswers { response.await() }
                val deleteUseCase = mockk<DeleteDownloadedFileUseCase>()
                coEvery { deleteUseCase(parameter = downloaded) } returns Result.success(Unit)
                val viewModel = loadedViewModel(file = Arb.diaryFile().next(), saveUseCase = saveUseCase, deleteUseCase = deleteUseCase)
                val result = FileSaveResult.Picked(file = downloaded, destination = Arb.string().next())

                viewModel.onSaveResult(result = result)
                advanceUntilIdle()
                viewModel.onSaveResult(result = result)
                response.complete(Result.success(Unit))
                advanceUntilIdle()

                coVerify(exactly = 1) { saveUseCase(parameter = any()) }
                coVerify(exactly = 1) { deleteUseCase(parameter = downloaded) }
            }
        }

        test("TC-24a020d7-5144-4e80-b8ec-4bdee3b8f315 수정과 다운로드는 서로 막지 않는다") {
            runTest(mainDispatcher) {
                listOf(true, false).forEach { isUpdateFirst ->
                    val file = Arb.diaryFile().next()
                    val updateUseCase = mockk<UpdateFileUseCase>()
                    coEvery { updateUseCase(parameter = any()) } coAnswers { awaitCancellation() }
                    val downloadUseCase = mockk<DownloadFileUseCase>()
                    coEvery { downloadUseCase(parameter = file) } coAnswers { awaitCancellation() }
                    val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase, downloadUseCase = downloadUseCase)

                    if (isUpdateFirst) {
                        viewModel.update(detail = Arb.diaryFileDetail().next())
                        viewModel.download()
                    } else {
                        viewModel.download()
                        viewModel.update(detail = Arb.diaryFileDetail().next())
                    }
                    advanceUntilIdle()

                    viewModel.uiState.value shouldBe FileDetailUiState.Content(file = file, isUpdateInProgress = true, isDownloadInProgress = true)
                    coVerify(exactly = 1) { updateUseCase(parameter = any()) }
                    coVerify(exactly = 1) { downloadUseCase(parameter = file) }
                }
            }
        }

        test("TC-dd6a353f-2bc5-4709-a362-218ee5cdfd32 계정을 확정하지 않아 수정과 다운로드가 실패하면 실패로 알린다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val updateUseCase = mockk<UpdateFileUseCase>()
                coEvery { updateUseCase(parameter = any()) } returns Result.failure(IllegalStateException("account"))
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = file) } returns Result.failure(IllegalStateException("account"))
                val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase, downloadUseCase = downloadUseCase)

                viewModel.effect.test {
                    viewModel.update(detail = Arb.diaryFileDetail().next())
                    awaitItem() shouldBe FileDetailEffect.UpdateFailed
                    viewModel.download()
                    awaitItem() shouldBe FileDetailEffect.DownloadFailed
                }
            }
        }

        test("TC-7e52f974-6964-49bc-9a54-ca74f4b27076 파일을 받는 도중 화면을 떠나면 진행 중이던 다운로드를 멈추고 결과를 알리지 않는다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                var isCancelled = false
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = file) } coAnswers {
                    try {
                        awaitCancellation()
                    } catch (exception: CancellationException) {
                        isCancelled = true
                        throw exception
                    }
                }
                val viewModel = loadedViewModel(file = file, downloadUseCase = downloadUseCase)
                val store = ViewModelStore().apply { put(key = "FileDetail", viewModel = viewModel) }

                viewModel.effect.test {
                    viewModel.download()
                    advanceUntilIdle()
                    store.clear()
                    advanceUntilIdle()

                    expectNoEvents()
                }

                isCancelled.shouldBeTrue()
            }
        }

        test("TC-db31b2c6-d08a-4a90-952b-70b9764976a8 고른 곳에 쓰는 동안 화면을 떠나면 쓰기가 끝나도 결과를 알리지 않고 받은 임시 파일을 그때 지우지 않는다") {
            runTest(mainDispatcher) {
                val downloaded = Arb.downloadedFile().next()
                val response = CompletableDeferred<Result<Unit>>()
                val saveUseCase = mockk<SaveDownloadedFileUseCase>()
                // 고른 곳에 쓰는 복사는 막는 작업이라 취소돼도 끝까지 마친 뒤 취소로 끝난다. 저장 UseCase도 쓰기를 마친 뒤 취소로 끝나게 둔다.
                coEvery { saveUseCase(parameter = any()) } coAnswers {
                    val _ = withContext(NonCancellable) { response.await() }
                    currentCoroutineContext().ensureActive()
                    Result.success(Unit)
                }
                val deleteUseCase = mockk<DeleteDownloadedFileUseCase>()
                coEvery { deleteUseCase(parameter = downloaded) } returns Result.success(Unit)
                val viewModel = loadedViewModel(file = Arb.diaryFile().next(), saveUseCase = saveUseCase, deleteUseCase = deleteUseCase)
                val store = ViewModelStore().apply { put(key = "FileDetail", viewModel = viewModel) }

                viewModel.effect.test {
                    viewModel.onSaveResult(result = FileSaveResult.Picked(file = downloaded, destination = Arb.string().next()))
                    advanceUntilIdle()
                    store.clear()
                    response.complete(Result.success(Unit))
                    advanceUntilIdle()

                    expectNoEvents()
                }

                coVerify(exactly = 1) { saveUseCase(parameter = any()) }
                coVerify(exactly = 0) { deleteUseCase(parameter = any()) }
            }
        }

        test("TC-8b296906-1657-407d-8fd8-1e47037b9e79 화면을 떠난 뒤 서버가 수정에 성공해도 되돌리는 요청을 보내지 않고 결과를 알리지 않는다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val detail = Arb.diaryFileDetail().next()
                val response = CompletableDeferred<Result<DiaryFile>>()
                val updateUseCase = mockk<UpdateFileUseCase>()
                coEvery { updateUseCase(parameter = any()) } coAnswers { response.await() }
                val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase)
                val store = ViewModelStore().apply { put(key = "FileDetail", viewModel = viewModel) }

                viewModel.effect.test {
                    viewModel.update(detail = detail)
                    advanceUntilIdle()
                    store.clear()
                    response.complete(Result.success(file.copy(title = detail.title, name = detail.name, description = detail.description)))
                    advanceUntilIdle()

                    expectNoEvents()
                }

                coVerify(exactly = 1) { updateUseCase(parameter = any()) }
                coVerify(exactly = 1) { updateUseCase(parameter = UpdateFileUseCase.Parameter(id = file.id, detail = detail)) }
            }
        }

        test("TC-1d35a91d-33e0-444d-a845-c66a87674bd6 진행 중인 수정과 다운로드는 끝난 뒤 결과를 차례로 알린다") {
            runTest(mainDispatcher) {
                val file = Arb.diaryFile().next()
                val updateResponse = CompletableDeferred<Result<DiaryFile>>()
                val downloadResponse = CompletableDeferred<Result<DownloadedFile>>()
                val updateUseCase = mockk<UpdateFileUseCase>()
                coEvery { updateUseCase(parameter = any()) } coAnswers { updateResponse.await() }
                val downloadUseCase = mockk<DownloadFileUseCase>()
                coEvery { downloadUseCase(parameter = file) } coAnswers { downloadResponse.await() }
                val viewModel = loadedViewModel(file = file, updateUseCase = updateUseCase, downloadUseCase = downloadUseCase)

                viewModel.update(detail = Arb.diaryFileDetail().next())
                viewModel.download()
                advanceUntilIdle()

                viewModel.effect.test {
                    updateResponse.complete(Result.success(file))
                    awaitItem() shouldBe FileDetailEffect.UpdateSucceeded
                    downloadResponse.complete(Result.failure(IllegalStateException()))
                    awaitItem() shouldBe FileDetailEffect.DownloadFailed
                }

                viewModel.uiState.value
                    .shouldBeInstanceOf<FileDetailUiState.Content>()
                    .isUpdateInProgress shouldBe false
            }
        }
    }

    private suspend fun kotlinx.coroutines.test.TestScope.loadedViewModel(
        file: DiaryFile,
        updateUseCase: UpdateFileUseCase = mockk(),
        downloadUseCase: DownloadFileUseCase = mockk(),
        saveUseCase: SaveDownloadedFileUseCase = mockk(),
        deleteUseCase: DeleteDownloadedFileUseCase = mockk(),
    ): FileDetailViewModel {
        val fetchUseCase = mockk<FetchFileUseCase>()
        coEvery { fetchUseCase(parameter = file.id) } returns Result.success(file)
        val viewModel =
            viewModel(
                id = file.id,
                fetchUseCase = fetchUseCase,
                updateUseCase = updateUseCase,
                downloadUseCase = downloadUseCase,
                saveUseCase = saveUseCase,
                deleteUseCase = deleteUseCase,
            )

        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.fetch()
        advanceUntilIdle()

        return viewModel
    }

    private fun viewModel(
        id: Uuid,
        fetchUseCase: FetchFileUseCase = mockk(),
        updateUseCase: UpdateFileUseCase = mockk(),
        downloadUseCase: DownloadFileUseCase = mockk(),
        saveUseCase: SaveDownloadedFileUseCase = mockk(),
        deleteUseCase: DeleteDownloadedFileUseCase = mockk(),
    ): FileDetailViewModel =
        FileDetailViewModel(
            id = id,
            fetchFileUseCase = fetchUseCase,
            updateFileUseCase = updateUseCase,
            downloadFileUseCase = downloadUseCase,
            saveDownloadedFileUseCase = saveUseCase,
            deleteDownloadedFileUseCase = deleteUseCase,
        )
}
