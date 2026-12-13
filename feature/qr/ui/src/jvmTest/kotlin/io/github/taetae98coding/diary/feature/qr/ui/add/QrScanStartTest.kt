@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.qr.ui.add

import io.github.taetae98coding.diary.core.permission.Permission
import io.github.taetae98coding.diary.core.permission.PermissionManager
import io.github.taetae98coding.diary.core.permission.PermissionResult
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class QrScanStartTest :
    FunSpec({
        test("카메라를 쓸 수 있는 요청 결과는 허용으로 한 번 처리한다") {
            listOf(PermissionResult.ALREADY_GRANTED, PermissionResult.GRANTED).forEach { result ->
                val permissionManager = mockk<PermissionManager>()
                coEvery { permissionManager.request(Permission.CAMERA) } returns result
                var grantedCount = 0
                var deniedCount = 0

                startQrScan(
                    permissionManager = permissionManager,
                    requiresCameraPermission = true,
                    onGranted = { grantedCount += 1 },
                    onDenied = { deniedCount += 1 },
                )

                grantedCount shouldBe 1
                deniedCount shouldBe 0
                coVerify(exactly = 1) { permissionManager.request(Permission.CAMERA) }
            }
        }

        test("TC-e149950f-40cc-4a6d-8e54-7a6e1087bb24 카메라 권한이 필요 없는 스캐너는 권한을 요청하지 않고 허용으로 처리한다") {
            val permissionManager = mockk<PermissionManager>()
            var grantedCount = 0
            var deniedCount = 0

            startQrScan(
                permissionManager = permissionManager,
                requiresCameraPermission = false,
                onGranted = { grantedCount += 1 },
                onDenied = { deniedCount += 1 },
            )

            grantedCount shouldBe 1
            deniedCount shouldBe 0
            coVerify(exactly = 0) { permissionManager.request(any()) }
        }

        test("카메라 권한이 거부되면 거부로 한 번 처리한다") {
            val permissionManager = mockk<PermissionManager>()
            coEvery { permissionManager.request(Permission.CAMERA) } returns PermissionResult.DENIED
            var grantedCount = 0
            var deniedCount = 0

            startQrScan(
                permissionManager = permissionManager,
                requiresCameraPermission = true,
                onGranted = { grantedCount += 1 },
                onDenied = { deniedCount += 1 },
            )

            grantedCount shouldBe 0
            deniedCount shouldBe 1
        }

        test("권한 요청에 응답하기 전에 다시 시작하면 새 요청을 시작하지 않는다") {
            runTest {
                val response = CompletableDeferred<PermissionResult>()
                val permissionManager = mockk<PermissionManager>()
                coEvery { permissionManager.request(Permission.CAMERA) } coAnswers { response.await() }
                val starter = QrScanStarter(permissionManager = permissionManager, waitingOwner = scanWaitingOwner(), requiresCameraPermission = true)
                var grantedCount = 0

                launch { starter.startIfIdle(onGranted = { grantedCount += 1 }, onDenied = {}) }
                runCurrent()
                launch { starter.startIfIdle(onGranted = { grantedCount += 1 }, onDenied = {}) }
                runCurrent()
                response.complete(PermissionResult.GRANTED)
                runCurrent()

                coVerify(exactly = 1) { permissionManager.request(Permission.CAMERA) }
                grantedCount shouldBe 1
            }
        }

        test("권한 요청이 끝난 뒤에는 다시 시작한다") {
            runTest {
                val permissionManager = mockk<PermissionManager>()
                coEvery { permissionManager.request(Permission.CAMERA) } returns PermissionResult.DENIED
                val starter = QrScanStarter(permissionManager = permissionManager, waitingOwner = scanWaitingOwner(), requiresCameraPermission = true)
                var deniedCount = 0

                starter.startIfIdle(onGranted = {}, onDenied = { deniedCount += 1 })
                starter.startIfIdle(onGranted = {}, onDenied = { deniedCount += 1 })

                coVerify(exactly = 2) { permissionManager.request(Permission.CAMERA) }
                deniedCount shouldBe 2
            }
        }

        test("권한 요청이 취소되면 다시 시작할 수 있다") {
            runTest {
                val response = CompletableDeferred<PermissionResult>()
                val permissionManager = mockk<PermissionManager>()
                coEvery { permissionManager.request(Permission.CAMERA) } coAnswers { response.await() }
                val starter = QrScanStarter(permissionManager = permissionManager, waitingOwner = scanWaitingOwner(), requiresCameraPermission = true)
                var grantedCount = 0

                val job = launch { starter.startIfIdle(onGranted = { grantedCount += 1 }, onDenied = {}) }
                runCurrent()
                job.cancel()
                runCurrent()
                coEvery { permissionManager.request(Permission.CAMERA) } returns PermissionResult.GRANTED
                starter.startIfIdle(onGranted = { grantedCount += 1 }, onDenied = {})

                coVerify(exactly = 2) { permissionManager.request(Permission.CAMERA) }
                grantedCount shouldBe 1
            }
        }

        test("권한 요청에 응답하기 전에 화면이 다시 만들어지면 새 화면이 같은 요청의 응답을 이어서 받는다") {
            runTest {
                val response = CompletableDeferred<PermissionResult>()
                val permissionManager = mockk<PermissionManager>()
                coEvery { permissionManager.request(Permission.CAMERA) } coAnswers { response.await() }
                val waitingOwner = scanWaitingOwner()
                var grantedCount = 0

                val job = launch { QrScanStarter(permissionManager = permissionManager, waitingOwner = waitingOwner, requiresCameraPermission = true).startIfIdle(onGranted = { grantedCount += 1 }, onDenied = {}) }
                runCurrent()
                job.cancel()
                runCurrent()
                launch { QrScanStarter(permissionManager = permissionManager, waitingOwner = waitingOwner, requiresCameraPermission = true).resumeIfWaiting(onGranted = { grantedCount += 1 }, onDenied = {}) }
                runCurrent()
                response.complete(PermissionResult.GRANTED)
                runCurrent()

                grantedCount shouldBe 1
                waitingOwner.isScanWaiting.value shouldBe false
            }
        }

        test("기다리던 권한 요청이 없으면 다시 만들어진 화면은 요청하지 않는다") {
            runTest {
                val permissionManager = mockk<PermissionManager>()
                val starter = QrScanStarter(permissionManager = permissionManager, waitingOwner = scanWaitingOwner(), requiresCameraPermission = true)

                starter.resumeIfWaiting(onGranted = {}, onDenied = {})

                coVerify(exactly = 0) { permissionManager.request(any()) }
            }
        }
    })

// 권한 응답을 기다리는 중인지를 실제 ViewModel처럼 기억하는 대역을 만든다.
private fun scanWaitingOwner(): QrScanWaitingOwner {
    val isWaiting = MutableStateFlow(false)

    return mockk {
        every { isScanWaiting } returns isWaiting
        every { markScanWaiting() } answers { isWaiting.value = true }
        every { clearScanWaiting() } answers { isWaiting.value = false }
    }
}
