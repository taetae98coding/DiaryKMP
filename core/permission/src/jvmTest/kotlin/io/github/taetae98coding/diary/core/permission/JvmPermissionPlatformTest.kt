package io.github.taetae98coding.diary.core.permission

import io.github.taetae98coding.diary.library.avfoundation.AVAuthorizationStatus
import io.github.taetae98coding.diary.library.usernotifications.UNAuthorizationOption
import io.github.taetae98coding.diary.library.usernotifications.UNAuthorizationStatus
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class JvmPermissionPlatformTest :
    FunSpec({
        test("TC-3dcea49f-ff31-4da7-84d2-c26171534d05 데스크톱 앱에서도 macOS 알림 허용 요청을 시작한다") {
            listOf(
                NotificationRequestCase(status = UNAuthorizationStatus.AUTHORIZED, response = null, expectedRequestCount = 0, expectedResult = PermissionResult.ALREADY_GRANTED),
                NotificationRequestCase(status = UNAuthorizationStatus.NOT_DETERMINED, response = true, expectedRequestCount = 1, expectedResult = PermissionResult.GRANTED),
                NotificationRequestCase(status = UNAuthorizationStatus.NOT_DETERMINED, response = false, expectedRequestCount = 1, expectedResult = PermissionResult.DENIED),
                NotificationRequestCase(status = UNAuthorizationStatus.DENIED, response = null, expectedRequestCount = 0, expectedResult = PermissionResult.DENIED),
            ).forEach { case ->
                val notificationAuthorization = notificationAuthorization(status = case.status, response = case.response)

                permissionManager(notificationAuthorization = notificationAuthorization).request(Permission.NOTIFICATION) shouldBe case.expectedResult
                coVerify(exactly = case.expectedRequestCount) { notificationAuthorization.requestAuthorization(any()) }
            }
        }

        test("TC-6703da4f-4a5b-46a5-bc63-d134b904063d 데스크톱 앱은 알림을 화면에 표시하는 권한만 요청한다") {
            val notificationAuthorization = notificationAuthorization(status = UNAuthorizationStatus.NOT_DETERMINED, response = true)

            permissionManager(notificationAuthorization = notificationAuthorization).request(Permission.NOTIFICATION)

            coVerify(exactly = 1) { notificationAuthorization.requestAuthorization(setOf(UNAuthorizationOption.ALERT)) }
        }

        test("알림 허용 요청에 응답하면 허용 여부가 응답대로 바뀐다") {
            listOf(true to true, false to false).forEach { (response, expectedIsGranted) ->
                val permissionManager = permissionManager(notificationAuthorization = notificationAuthorization(status = UNAuthorizationStatus.NOT_DETERMINED, response = response))

                permissionManager.request(Permission.NOTIFICATION)

                permissionManager.isGranted(Permission.NOTIFICATION).first() shouldBe expectedIsGranted
            }
        }

        test("알림 권한은 시스템이 허용됨으로 알려 줄 때만 허용 여부가 허용됨이다") {
            UNAuthorizationStatus.entries.forEach { status ->
                val permissionManager = permissionManager(notificationAuthorization = notificationAuthorization(status = status, response = null))

                permissionManager.refresh(Permission.NOTIFICATION)

                permissionManager.isGranted(Permission.NOTIFICATION).first() shouldBe (status == UNAuthorizationStatus.AUTHORIZED)
            }
        }

        test("TC-b34f6ade-55e3-4a88-b93a-e9ceb1539f8d 데스크톱 앱에서 알림 요청 중에 시작된 카메라 요청은 응답한 뒤 표시된다") {
            runTest {
                val notificationResponse = CompletableDeferred<Boolean>()
                val cameraResponse = CompletableDeferred<Boolean>()
                val notificationAuthorization = notificationAuthorization(status = UNAuthorizationStatus.NOT_DETERMINED, respond = notificationResponse::await)
                val cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.NOT_DETERMINED, respond = cameraResponse::await)

                val notificationResult = async { permissionManager(notificationAuthorization = notificationAuthorization).request(Permission.NOTIFICATION) }
                runCurrent()
                val cameraResult = async { permissionManager(cameraAuthorization = cameraAuthorization).request(Permission.CAMERA) }
                runCurrent()

                coVerify(exactly = 1) { notificationAuthorization.requestAuthorization(any()) }
                coVerify(exactly = 0) { cameraAuthorization.requestAccess() }

                notificationResponse.complete(true)
                runCurrent()

                coVerify(exactly = 1) { cameraAuthorization.requestAccess() }

                cameraResponse.complete(false)

                notificationResult.await() shouldBe PermissionResult.GRANTED
                cameraResult.await() shouldBe PermissionResult.DENIED
            }
        }

        test("TC-b34f6ade-55e3-4a88-b93a-e9ceb1539f8d 데스크톱 앱에서 앞선 요청을 띄운 화면이 사라져도 다음 요청은 응답한 뒤 표시된다") {
            runTest {
                val notificationResponse = CompletableDeferred<Boolean>()
                val cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.NOT_DETERMINED, response = true)

                val notificationResult =
                    async {
                        permissionManager(notificationAuthorization = notificationAuthorization(status = UNAuthorizationStatus.NOT_DETERMINED, respond = notificationResponse::await))
                            .request(Permission.NOTIFICATION)
                    }
                runCurrent()
                val cameraResult = async { permissionManager(cameraAuthorization = cameraAuthorization).request(Permission.CAMERA) }
                runCurrent()

                notificationResult.cancel()
                runCurrent()

                coVerify(exactly = 0) { cameraAuthorization.requestAccess() }

                notificationResponse.complete(false)

                cameraResult.await() shouldBe PermissionResult.GRANTED
                coVerify(exactly = 1) { cameraAuthorization.requestAccess() }
            }
        }

        test("TC-be66527f-e893-4d06-a6d6-8a38797d3955 데스크톱 앱에서 함께 시작된 카메라 요청 중 앞선 요청을 허용하면 뒤 요청은 이미 허용이다") {
            runTest {
                val cameraResponse = CompletableDeferred<Boolean>()
                val cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.NOT_DETERMINED, respond = cameraResponse::await)

                val firstResult = async { permissionManager(cameraAuthorization = cameraAuthorization).request(Permission.CAMERA) }
                runCurrent()
                val secondResult = async { permissionManager(cameraAuthorization = cameraAuthorization).request(Permission.CAMERA) }
                runCurrent()

                cameraResponse.complete(true)

                firstResult.await() shouldBe PermissionResult.GRANTED
                secondResult.await() shouldBe PermissionResult.ALREADY_GRANTED
                coVerify(exactly = 1) { cameraAuthorization.requestAccess() }
            }
        }

        test("TC-8c352399-09e7-4690-85a7-12041bd72814 위치 권한 요청을 제공하지 않는 환경에서는 요청 없이 거부로 처리한다") {
            val cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.NOT_DETERMINED, response = true)

            permissionManager(cameraAuthorization = cameraAuthorization).request(Permission.LOCATION) shouldBe PermissionResult.DENIED
            coVerify(exactly = 0) { cameraAuthorization.requestAccess() }
        }

        test("TC-2edf6fab-33c8-4991-979c-bd44c0645879 데스크톱 앱에서도 시스템 카메라 권한 요청을 시작한다") {
            listOf(
                CameraRequestCase(status = AVAuthorizationStatus.AUTHORIZED, response = null, expectedRequestCount = 0, expectedResult = PermissionResult.ALREADY_GRANTED),
                CameraRequestCase(status = AVAuthorizationStatus.NOT_DETERMINED, response = true, expectedRequestCount = 1, expectedResult = PermissionResult.GRANTED),
                CameraRequestCase(status = AVAuthorizationStatus.NOT_DETERMINED, response = false, expectedRequestCount = 1, expectedResult = PermissionResult.DENIED),
                CameraRequestCase(status = AVAuthorizationStatus.DENIED, response = null, expectedRequestCount = 0, expectedResult = PermissionResult.DENIED),
            ).forEach { case ->
                val cameraAuthorization = cameraAuthorization(status = case.status, response = case.response)

                permissionManager(cameraAuthorization = cameraAuthorization).request(Permission.CAMERA) shouldBe case.expectedResult
                coVerify(exactly = case.expectedRequestCount) { cameraAuthorization.requestAccess() }
            }
        }

        test("기기 정책으로 카메라가 제한되어 있으면 요청 없이 거부로 처리한다") {
            val cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.RESTRICTED, response = null)

            permissionManager(cameraAuthorization = cameraAuthorization).request(Permission.CAMERA) shouldBe PermissionResult.DENIED
            coVerify(exactly = 0) { cameraAuthorization.requestAccess() }
        }

        test("카메라 권한 요청을 허용하면 허용 여부가 허용됨으로 바뀌고, 거부하면 허용되지 않음으로 남는다") {
            listOf(true to true, false to false).forEach { (response, expectedIsGranted) ->
                val permissionManager = permissionManager(cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.NOT_DETERMINED, response = response))

                permissionManager.request(Permission.CAMERA)

                permissionManager.isGranted(Permission.CAMERA).first() shouldBe expectedIsGranted
            }
        }

        test("카메라 권한은 시스템이 허용됨으로 알려 줄 때만 허용 여부가 허용됨이다") {
            AVAuthorizationStatus.entries.forEach { status ->
                val permissionManager = permissionManager(cameraAuthorization = cameraAuthorization(status = status, response = null))

                permissionManager.refresh(Permission.CAMERA)

                permissionManager.isGranted(Permission.CAMERA).first() shouldBe (status == AVAuthorizationStatus.AUTHORIZED)
            }
        }

        test("TC-74b3cead-8fb5-459a-925d-3cdfaa5c0ef1 권한 개념이 없는 환경에서는 허용 여부가 허용되지 않음이다") {
            val permissionManager = permissionManager(cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.AUTHORIZED, response = null))

            permissionManager.refresh(Permission.LOCATION)
            permissionManager.isGranted(Permission.LOCATION).first() shouldBe false
        }

        test("요청이 거부로 끝나도 허용 여부는 허용되지 않음으로 남는다") {
            val permissionManager = permissionManager(cameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.NOT_DETERMINED, response = true))

            permissionManager.request(Permission.LOCATION)

            permissionManager.isGranted(Permission.LOCATION).first() shouldBe false
        }
    })

private data class CameraRequestCase(
    val status: AVAuthorizationStatus,
    val response: Boolean?,
    val expectedRequestCount: Int,
    val expectedResult: PermissionResult,
)

private data class NotificationRequestCase(
    val status: UNAuthorizationStatus,
    val response: Boolean?,
    val expectedRequestCount: Int,
    val expectedResult: PermissionResult,
)

private fun permissionManager(
    cameraAuthorization: JvmCameraAuthorization = cameraAuthorization(status = AVAuthorizationStatus.NOT_DETERMINED, response = null),
    notificationAuthorization: JvmNotificationAuthorization = notificationAuthorization(status = UNAuthorizationStatus.NOT_DETERMINED, response = null),
): PermissionManager = PermissionManager(platform = JvmPermissionPlatform(cameraAuthorization = cameraAuthorization, notificationAuthorization = notificationAuthorization))

private fun notificationAuthorization(
    status: UNAuthorizationStatus,
    response: Boolean?,
): JvmNotificationAuthorization = notificationAuthorization(status = status, respond = { checkNotNull(response) })

private fun notificationAuthorization(
    status: UNAuthorizationStatus,
    respond: suspend () -> Boolean,
): JvmNotificationAuthorization {
    var currentStatus = status
    val notificationAuthorization = mockk<JvmNotificationAuthorization>()
    coEvery { notificationAuthorization.status() } answers { currentStatus }
    coEvery { notificationAuthorization.requestAuthorization(any()) } coAnswers {
        val isGranted = respond()
        currentStatus = if (isGranted) UNAuthorizationStatus.AUTHORIZED else UNAuthorizationStatus.DENIED
        isGranted
    }

    return notificationAuthorization
}

private fun cameraAuthorization(
    status: AVAuthorizationStatus,
    response: Boolean?,
): JvmCameraAuthorization = cameraAuthorization(status = status, respond = { checkNotNull(response) })

private fun cameraAuthorization(
    status: AVAuthorizationStatus,
    respond: suspend () -> Boolean,
): JvmCameraAuthorization {
    var currentStatus = status
    val cameraAuthorization = mockk<JvmCameraAuthorization>()
    every { cameraAuthorization.status() } answers { currentStatus }
    coEvery { cameraAuthorization.requestAccess() } coAnswers {
        val isGranted = respond()
        currentStatus = if (isGranted) AVAuthorizationStatus.AUTHORIZED else AVAuthorizationStatus.DENIED
        isGranted
    }

    return cameraAuthorization
}
