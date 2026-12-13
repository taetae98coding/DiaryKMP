@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.qr.ui.detail

import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.github.taetae98coding.diary.core.model.qr.Qr
import io.github.taetae98coding.diary.core.testing.qr.qr
import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.qr.exception.QrValueEmptyException
import io.github.taetae98coding.diary.domain.qr.exception.QrValueTooLongException
import io.github.taetae98coding.diary.domain.qr.usecase.DeleteQrUseCase
import io.github.taetae98coding.diary.domain.qr.usecase.FindQrUseCase
import io.github.taetae98coding.diary.domain.qr.usecase.UpdateQrUseCase
import io.github.taetae98coding.diary.domain.setting.usecase.GetDefaultMapProviderUseCase
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class QrDetailViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-333ab481-c071-43fd-949b-d8cf7eab137a 조회에 성공하면 저장된 내용과 기본 지도로 내용 상태를 만든다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val provider = Arb.enum<MapProvider>().next()
                val viewModel = viewModel(qr = qr, findResult = flowOf(Result.success(qr)), provider = provider)
                collectUiState(viewModel)

                viewModel.uiState.value shouldBe QrDetailUiState.Content(id = qr.id, detail = qr.detail, defaultProvider = provider)
            }
        }

        test("TC-5a5b29f7-020d-42cd-b72d-4d2d32798b6a 조회할 수 없거나 조회에 실패하면 조회 중 상태를 유지한다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()

                listOf<Result<Qr?>>(Result.success(null), Result.failure(IllegalStateException())).forEach { result ->
                    val viewModel = viewModel(qr = qr, findResult = flowOf(result))
                    collectUiState(viewModel)

                    viewModel.uiState.value shouldBe QrDetailUiState.Loading
                }
            }
        }

        test("TC-ef395c1e-6d9f-4591-b79e-17b19e041cec 저장 내용이 바뀌면 최신 저장 내용으로 내용 상태를 갱신한다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val stored = MutableStateFlow(Result.success<Qr?>(qr))
                val viewModel = viewModel(qr = qr, findResult = stored)
                collectUiState(viewModel)
                val changed = qr.copy(detail = Arb.qrDetail().next())

                stored.value = Result.success(changed)
                runCurrent()

                viewModel.content().detail shouldBe changed.detail
            }
        }

        test("TC-94215a34-ec84-474f-8e4e-9f1c803a4123 대상 QR이 삭제 상태가 되어도 내용 상태를 유지한다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val stored = MutableStateFlow(Result.success<Qr?>(qr))
                val viewModel = viewModel(qr = qr, findResult = stored)
                collectUiState(viewModel)

                viewModel.effect.test {
                    stored.value = Result.success(qr.copy(isDeleted = true))
                    runCurrent()

                    expectNoEvents()
                }

                viewModel.content() shouldBe QrDetailUiState.Content(id = qr.id, detail = qr.detail)
            }
        }

        test("TC-6eac81d7-9218-4b4d-a57e-205557922e2e 수정에 성공하면 성공 Effect를 한 번 보내고 진행 상태를 해제한다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val detail = Arb.qrDetail().next()
                val updateQrUseCase = mockk<UpdateQrUseCase>()
                coEvery { updateQrUseCase(parameter = UpdateQrUseCase.Parameter(id = qr.id, detail = detail)) } returns Result.success(1)
                val viewModel = viewModel(qr = qr, updateQrUseCase = updateQrUseCase)
                collectUiState(viewModel)

                viewModel.effect.test {
                    viewModel.update(detail = detail)
                    advanceUntilIdle()

                    awaitItem() shouldBe QrDetailEffect.UpdateSucceeded
                    expectNoEvents()
                }

                viewModel.content().isUpdateInProgress.shouldBeFalse()
            }
        }

        test("TC-153eb53d-f3c0-40fc-90e8-dad2749d8e37 QR 값이 비어 있으면 QR 내용 미입력 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val detail = Arb.qrDetail(value = "").next()
                val updateQrUseCase = mockk<UpdateQrUseCase>()
                coEvery { updateQrUseCase(parameter = any()) } returns Result.failure(QrValueEmptyException())
                val viewModel = viewModel(qr = qr, updateQrUseCase = updateQrUseCase)

                viewModel.effect.test {
                    viewModel.update(detail = detail)
                    advanceUntilIdle()

                    awaitItem() shouldBe QrDetailEffect.ValueEmpty
                    expectNoEvents()
                }
            }
        }

        test("TC-fa8796bf-d0dd-40d9-8916-5b2738e43cd4 QR 값이 QR 하나에 담을 수 없을 만큼 길면 QR 내용 길이 초과 Effect를 보낸다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val detail = Arb.qrDetail(value = "1".repeat(7090)).next()
                val updateQrUseCase = mockk<UpdateQrUseCase>()
                coEvery { updateQrUseCase(parameter = any()) } returns Result.failure(QrValueTooLongException())
                val viewModel = viewModel(qr = qr, updateQrUseCase = updateQrUseCase)

                viewModel.effect.test {
                    viewModel.update(detail = detail)
                    advanceUntilIdle()

                    awaitItem() shouldBe QrDetailEffect.ValueTooLong
                    expectNoEvents()
                }
            }
        }

        test("TC-69797177-9c6a-4a07-9ba0-c2b3456f28cb 수정에 실패하면 Effect 없이 진행 상태만 해제한다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val updateQrUseCase = mockk<UpdateQrUseCase>()
                coEvery { updateQrUseCase(parameter = any()) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(qr = qr, updateQrUseCase = updateQrUseCase)
                collectUiState(viewModel)

                viewModel.effect.test {
                    viewModel.update(detail = Arb.qrDetail().next())
                    advanceUntilIdle()

                    expectNoEvents()
                }

                viewModel.content().isUpdateInProgress.shouldBeFalse()
            }
        }

        test("TC-84cc1f19-bc56-4814-a68f-4515f6341e96 TC-b92856e6-8878-4d39-a0f2-b7bc32b3e0d3 수정과 삭제를 처리하는 동안 각각의 진행 상태를 표시한다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val updateQrUseCase = mockk<UpdateQrUseCase>()
                coEvery { updateQrUseCase(parameter = any()) } coAnswers { CompletableDeferred<Result<Int>>().await() }
                val deleteQrUseCase = mockk<DeleteQrUseCase>()
                coEvery { deleteQrUseCase(parameter = qr.id) } coAnswers { CompletableDeferred<Result<Int>>().await() }
                val viewModel = viewModel(qr = qr, updateQrUseCase = updateQrUseCase, deleteQrUseCase = deleteQrUseCase)
                collectUiState(viewModel)

                viewModel.update(detail = Arb.qrDetail().next())
                runCurrent()
                viewModel.content().isUpdateInProgress.shouldBeTrue()
                viewModel.content().isDeleteInProgress.shouldBeFalse()

                viewModel.delete()
                runCurrent()
                viewModel.content().isDeleteInProgress.shouldBeTrue()
            }
        }

        test("TC-0aadb52b-f4a6-4bc0-8a09-5c9199f61191 삭제에 성공하면 삭제 Effect를 한 번 보낸다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val deleteQrUseCase = mockk<DeleteQrUseCase>()
                coEvery { deleteQrUseCase(parameter = qr.id) } returns Result.success(1)
                val viewModel = viewModel(qr = qr, deleteQrUseCase = deleteQrUseCase)

                viewModel.effect.test {
                    viewModel.delete()
                    advanceUntilIdle()

                    awaitItem() shouldBe QrDetailEffect.DeleteSucceeded
                    expectNoEvents()
                }
            }
        }

        test("TC-cbfe4221-3939-44f4-9df0-58694614893d 삭제에 실패하면 Effect 없이 진행 상태만 해제하고 다시 삭제할 수 있다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val deleteQrUseCase = mockk<DeleteQrUseCase>()
                coEvery { deleteQrUseCase(parameter = qr.id) } returns Result.failure(IllegalStateException())
                val viewModel = viewModel(qr = qr, deleteQrUseCase = deleteQrUseCase)
                collectUiState(viewModel)

                viewModel.effect.test {
                    viewModel.delete()
                    advanceUntilIdle()
                    viewModel.delete()
                    advanceUntilIdle()

                    expectNoEvents()
                }

                viewModel.content().isDeleteInProgress.shouldBeFalse()
                coVerify(exactly = 2) { deleteQrUseCase(parameter = qr.id) }
            }
        }

        test("TC-b5ffe15e-b5a8-4f42-9fbf-6bec81e647ed 같은 종류의 요청은 처리 중에 다시 처리하지 않고 다른 종류는 제한하지 않는다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val updateQrUseCase = mockk<UpdateQrUseCase>()
                coEvery { updateQrUseCase(parameter = any()) } coAnswers { CompletableDeferred<Result<Int>>().await() }
                val deleteQrUseCase = mockk<DeleteQrUseCase>()
                coEvery { deleteQrUseCase(parameter = qr.id) } coAnswers { CompletableDeferred<Result<Int>>().await() }
                val viewModel = viewModel(qr = qr, updateQrUseCase = updateQrUseCase, deleteQrUseCase = deleteQrUseCase)

                viewModel.update(detail = Arb.qrDetail().next())
                runCurrent()
                viewModel.delete()
                runCurrent()
                viewModel.update(detail = Arb.qrDetail().next())
                viewModel.delete()
                runCurrent()

                coVerify(exactly = 1) { updateQrUseCase(parameter = any()) }
                coVerify(exactly = 1) { deleteQrUseCase(parameter = qr.id) }
            }
        }

        test("TC-b5ffe15e-b5a8-4f42-9fbf-6bec81e647ed 삭제를 처리하는 동안 실행한 수정은 요청된다") {
            runTest(mainDispatcher) {
                val qr = Arb.qr(isDeleted = false).next()
                val updateQrUseCase = mockk<UpdateQrUseCase>()
                coEvery { updateQrUseCase(parameter = any()) } returns Result.success(1)
                val deleteQrUseCase = mockk<DeleteQrUseCase>()
                coEvery { deleteQrUseCase(parameter = qr.id) } coAnswers { CompletableDeferred<Result<Int>>().await() }
                val viewModel = viewModel(qr = qr, updateQrUseCase = updateQrUseCase, deleteQrUseCase = deleteQrUseCase)

                viewModel.delete()
                runCurrent()
                viewModel.update(detail = Arb.qrDetail().next())
                runCurrent()

                coVerify(exactly = 1) { updateQrUseCase(parameter = any()) }
            }
        }
    }

    private fun TestScope.collectUiState(viewModel: QrDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        runCurrent()
    }

    private fun QrDetailViewModel.content(): QrDetailUiState.Content = uiState.value.shouldBeInstanceOf<QrDetailUiState.Content>()

    private companion object {
        private fun viewModel(
            qr: Qr,
            findResult: Flow<Result<Qr?>> = flowOf(Result.success(qr)),
            provider: MapProvider? = null,
            updateQrUseCase: UpdateQrUseCase = mockk(),
            deleteQrUseCase: DeleteQrUseCase = mockk(),
        ): QrDetailViewModel {
            val findQrUseCase = mockk<FindQrUseCase>()
            every { findQrUseCase(parameter = qr.id) } returns findResult
            val getDefaultMapProviderUseCase = mockk<GetDefaultMapProviderUseCase>()
            every { getDefaultMapProviderUseCase() } returns flowOf(if (provider == null) Result.failure(IllegalStateException()) else Result.success(provider))

            return QrDetailViewModel(
                id = qr.id,
                updateQrUseCase = updateQrUseCase,
                deleteQrUseCase = deleteQrUseCase,
                findQrUseCase = findQrUseCase,
                getDefaultMapProviderUseCase = getDefaultMapProviderUseCase,
            )
        }
    }
}
