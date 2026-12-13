@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.work.sync.manager

import io.github.taetae98coding.diary.work.sync.scheduler.PeriodicSyncWorkScheduler
import io.github.taetae98coding.diary.work.sync.scheduler.SyncWorkScheduler
import io.github.taetae98coding.diary.work.sync.scheduler.SyncWorkState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.hours

class SyncManagerImplTest :
    FunSpec({
        test("진행 보고 여부와 무관하게 동기화 요청을 백그라운드 작업에 전달한다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncWorkScheduler = syncWorkScheduler(workState = workState)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler, scope = backgroundScope)

                syncManager.requestSync(reportsProgress = false)
                syncManager.requestSync(reportsProgress = true)

                verify(exactly = 2) { syncWorkScheduler.sync() }
            }
        }

        test("TC-fb7d9b53-80c5-425b-b1c3-06f21ac30643 진행 보고를 요청한 동기화가 실행되면 진행 표시 대상이 된다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()

                syncManager.requestSync(reportsProgress = true)
                workState.value = SyncWorkState.RUNNING
                runCurrent()

                syncManager.isProgressReported.value shouldBe true
            }
        }

        test("TC-541e8b7e-a72b-4768-ae1e-8a46e49afb9c 변경으로 시작된 동기화가 실행되어도 진행 표시 대상이 아니다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()

                syncManager.requestSync(reportsProgress = false)
                workState.value = SyncWorkState.RUNNING
                runCurrent()

                syncManager.isProgressReported.value shouldBe false
            }
        }

        test("TC-19d9feda-6635-4b91-a41f-448cb4703f92 동기화가 끝나면 진행 표시 대상에서 해제된다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()
                syncManager.requestSync(reportsProgress = true)
                workState.value = SyncWorkState.RUNNING
                runCurrent()

                workState.value = SyncWorkState.NONE
                runCurrent()

                syncManager.isProgressReported.value shouldBe false
            }
        }

        test("TC-d3c86eec-fa12-4227-9773-521cf1a7800b 요청한 동기화가 실행되지 않고 기다리는 동안에는 진행 표시 대상이 아니다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()

                syncManager.requestSync(reportsProgress = true)
                workState.value = SyncWorkState.PENDING
                runCurrent()

                syncManager.isProgressReported.value shouldBe false
            }
        }

        test("TC-486caf69-48e9-462b-9a8f-9ff3074bc0f2 기다리던 작업이 실행되기 시작하면 진행 표시 대상이 된다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()
                syncManager.requestSync(reportsProgress = true)
                workState.value = SyncWorkState.PENDING
                runCurrent()
                syncManager.isProgressReported.value shouldBe false

                workState.value = SyncWorkState.RUNNING
                runCurrent()

                syncManager.isProgressReported.value shouldBe true
            }
        }

        test("TC-904c3de1-9a96-4f74-9e76-74ebeaedfe00 진행 표시 중 진행을 보고하지 않는 요청으로 새 동기화가 이어져도 끝날 때까지 진행 표시가 유지된다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()
                syncManager.requestSync(reportsProgress = true)
                workState.value = SyncWorkState.RUNNING
                runCurrent()

                syncManager.requestSync(reportsProgress = false)
                runCurrent()

                syncManager.isProgressReported.value shouldBe true

                workState.value = SyncWorkState.NONE
                runCurrent()

                syncManager.isProgressReported.value shouldBe false
            }
        }

        test("TC-77be1af4-e20d-4353-bb62-87a478e75b30 진행 표시 없이 진행 중인 동기화가 있을 때 당기면 새 동기화를 요청하고 진행 표시가 나타난다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncWorkScheduler = syncWorkScheduler(workState = workState)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler, scope = backgroundScope)
                runCurrent()
                syncManager.requestSync(reportsProgress = false)
                workState.value = SyncWorkState.RUNNING
                runCurrent()
                syncManager.isProgressReported.value shouldBe false

                syncManager.requestSync(reportsProgress = true)
                runCurrent()

                verify(exactly = 2) { syncWorkScheduler.sync() }
                syncManager.isProgressReported.value shouldBe true
            }
        }

        test("TC-6c1ddc49-6e24-43a4-85c1-d0db3fb0cca5 이어진 동기화가 끝난 뒤의 변경 계기는 진행 표시 대상이 아니다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()
                syncManager.requestSync(reportsProgress = true)
                workState.value = SyncWorkState.RUNNING
                runCurrent()
                workState.value = SyncWorkState.NONE
                runCurrent()

                syncManager.requestSync(reportsProgress = false)
                workState.value = SyncWorkState.RUNNING
                runCurrent()

                syncManager.isProgressReported.value shouldBe false
            }
        }

        test("TC-3431cb48-65a3-4fbf-a213-f3dd87b2b079 화면이 재생성되어 다시 관찰하면 그 시점의 실행 여부로 진행 표시를 다시 정한다") {
            // 재생성 시점의 실행 여부: 표시 대상 동기화 실행 중, 실행 중인 동기화 없음, 표시 대상이 아닌 동기화만 실행 중
            val caseList =
                listOf(
                    Triple(true, SyncWorkState.RUNNING, true),
                    Triple(true, SyncWorkState.NONE, false),
                    Triple(false, SyncWorkState.RUNNING, false),
                )

            caseList.forEach { (reportsProgress, recreatedWorkState, isProgressReported) ->
                runTest {
                    val workState = MutableStateFlow(SyncWorkState.NONE)
                    val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                    val screen = launch { syncManager.isProgressReported.collect { } }
                    runCurrent()
                    syncManager.requestSync(reportsProgress = reportsProgress)
                    workState.value = SyncWorkState.RUNNING
                    runCurrent()
                    screen.cancelAndJoin()

                    workState.value = recreatedWorkState
                    runCurrent()
                    val recreatedProgressList = mutableListOf<Boolean>()
                    val recreatedScreen = launch { syncManager.isProgressReported.collect { value -> recreatedProgressList += value } }
                    runCurrent()
                    recreatedScreen.cancelAndJoin()

                    recreatedProgressList shouldBe listOf(isProgressReported)
                }
            }
        }

        test("TC-30e6f8ea-4f11-48ce-b8c9-cf9eef84fd9a TC-32901c46-d015-48a7-8670-935bf75d1290 이어서 실행 중인 작업은 계정이 확인될 때부터 진행 표시 대상이 된다") {
            runTest {
                // 앱을 다시 실행해 표시 대상 여부가 초기화된 상태에서 이전 실행의 작업이 계속 실행되고 있다.
                val workState = MutableStateFlow(SyncWorkState.RUNNING)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()
                syncManager.isProgressReported.value shouldBe false

                syncManager.requestSync(reportsProgress = true)
                runCurrent()

                syncManager.isProgressReported.value shouldBe true
            }
        }

        test("TC-eaa94eec-d118-445d-ae48-8c7468003975 한 화면에서 당겨 시작한 동기화가 실행 중이면 옮겨 간 다른 화면에도 진행이 표시된다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                val pulledScreenProgressList = mutableListOf<Boolean>()
                val pulledScreen = launch { syncManager.isProgressReported.collect { value -> pulledScreenProgressList += value } }
                runCurrent()
                syncManager.requestSync(reportsProgress = true)
                workState.value = SyncWorkState.RUNNING
                runCurrent()
                pulledScreen.cancelAndJoin()

                val movedScreenProgressList = mutableListOf<Boolean>()
                val movedScreen = launch { syncManager.isProgressReported.collect { value -> movedScreenProgressList += value } }
                runCurrent()
                movedScreen.cancelAndJoin()

                pulledScreenProgressList.last() shouldBe true
                movedScreenProgressList shouldBe listOf(true)
            }
        }

        test("TC-549a9498-d929-4f70-9cbe-000f23525afb 다른 화면에 다녀오면 돌아온 시점의 실행 여부로 진행 표시를 다시 정한다") {
            val caseList =
                listOf(
                    SyncWorkState.RUNNING to true,
                    SyncWorkState.NONE to false,
                )

            caseList.forEach { (returnedWorkState, isProgressReported) ->
                runTest {
                    val workState = MutableStateFlow(SyncWorkState.NONE)
                    val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                    val screen = launch { syncManager.isProgressReported.collect { } }
                    runCurrent()
                    syncManager.requestSync(reportsProgress = true)
                    workState.value = SyncWorkState.RUNNING
                    runCurrent()
                    screen.cancelAndJoin()

                    workState.value = returnedWorkState
                    runCurrent()
                    val returnedProgressList = mutableListOf<Boolean>()
                    val returnedScreen = launch { syncManager.isProgressReported.collect { value -> returnedProgressList += value } }
                    runCurrent()
                    returnedScreen.cancelAndJoin()

                    returnedProgressList shouldBe listOf(isProgressReported)
                }
            }
        }

        test("TC-549a9498-d929-4f70-9cbe-000f23525afb 다른 화면에 다녀온 사이 표시 대상이 아닌 동기화만 실행 중이면 진행을 표시하지 않는다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()

                syncManager.requestSync(reportsProgress = false)
                workState.value = SyncWorkState.RUNNING
                runCurrent()
                val returnedProgressList = mutableListOf<Boolean>()
                val returnedScreen = launch { syncManager.isProgressReported.collect { value -> returnedProgressList += value } }
                runCurrent()
                returnedScreen.cancelAndJoin()

                returnedProgressList shouldBe listOf(false)
            }
        }

        test("TC-d271b7b4-fb16-488a-a26d-a93e0462cc67 주기 동기화 예약의 주기를 백그라운드 작업에 전달한다") {
            runTest {
                val period = 4.hours
                val periodicSyncWorkScheduler = periodicSyncWorkScheduler()
                val syncManager = syncManager(periodicSyncWorkScheduler = periodicSyncWorkScheduler, scope = backgroundScope)

                syncManager.schedulePeriodicSync(period = period)

                verify(exactly = 1) { periodicSyncWorkScheduler.schedule(period = period) }
            }
        }

        test("TC-cc07f234-2c6a-4021-a650-4a0161718819 주기 동기화 예약 해제를 백그라운드 작업에 전달한다") {
            runTest {
                val periodicSyncWorkScheduler = periodicSyncWorkScheduler()
                val syncManager = syncManager(periodicSyncWorkScheduler = periodicSyncWorkScheduler, scope = backgroundScope)

                syncManager.cancelPeriodicSync()

                verify(exactly = 1) { periodicSyncWorkScheduler.cancel() }
            }
        }

        test("주기 동기화를 예약하는 것만으로는 진행 보고를 요청하지 않는다") {
            runTest {
                val workState = MutableStateFlow(SyncWorkState.NONE)
                val syncManager = syncManager(syncWorkScheduler = syncWorkScheduler(workState = workState), scope = backgroundScope)
                runCurrent()

                syncManager.schedulePeriodicSync(period = 4.hours)
                workState.value = SyncWorkState.RUNNING
                runCurrent()

                syncManager.isProgressReported.value shouldBe false
            }
        }
    }) {
    public companion object {
        private fun syncWorkScheduler(workState: MutableStateFlow<SyncWorkState>): SyncWorkScheduler =
            mockk<SyncWorkScheduler>().also { manager ->
                every { manager.state } returns workState
                justRun { manager.sync() }
            }

        private fun periodicSyncWorkScheduler(): PeriodicSyncWorkScheduler =
            mockk<PeriodicSyncWorkScheduler>().also { scheduler ->
                justRun { scheduler.schedule(period = any()) }
                justRun { scheduler.cancel() }
            }

        private fun syncManager(
            syncWorkScheduler: SyncWorkScheduler = syncWorkScheduler(workState = MutableStateFlow(SyncWorkState.NONE)),
            periodicSyncWorkScheduler: PeriodicSyncWorkScheduler = periodicSyncWorkScheduler(),
            scope: CoroutineScope,
        ): SyncManagerImpl =
            SyncManagerImpl(
                syncWorkScheduler = syncWorkScheduler,
                periodicSyncWorkScheduler = periodicSyncWorkScheduler,
                scope = scope,
            )
    }
}
