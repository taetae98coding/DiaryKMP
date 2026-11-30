package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QrScanCameraAdjustTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-49c25421-6157-4a03-b26d-29606f6fc2fb 확대·축소하는 동안 현재 배율을 표시한다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        setQrScanScreen(previewContent = TestQrScanCameraPreviewContent(control = camera.control))

        pinch(fromDistance = 60F, toDistance = 120F, release = false)

        composeRule.onNodeWithText("2.0x").assertExists()
        camera.lastZoomRatio() shouldBe (2F plusOrMinus ZOOM_TOLERANCE)
    }

    @Test
    fun `TC-5f0788dc-c2a9-4557-acd2-b8cef2672dcd 확대·축소를 마치면 배율 표시가 사라진다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        setQrScanScreen(previewContent = TestQrScanCameraPreviewContent(control = camera.control))
        pinch(fromDistance = 60F, toDistance = 120F, release = false)
        composeRule.onNodeWithText("2.0x").assertExists()

        composeRule.onRoot().performTouchInput {
            up(pointerId = 0)
            up(pointerId = 1)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("2.0x").assertDoesNotExist()
        camera.lastZoomRatio() shouldBe (2F plusOrMinus ZOOM_TOLERANCE)
    }

    @Test
    fun `TC-127aae5e-6ee2-4859-bee1-dabaf4af896a 카메라 모습이 보이지 않는 동안에는 조절할 수 없다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        setQrScanScreen(previewContent = TestQrScanCameraPreviewContent(control = camera.control, isCameraVisible = false))

        pinch(fromDistance = 60F, toDistance = 120F, release = false)

        composeRule.onNodeWithText("2.0x").assertDoesNotExist()
        composeRule.onRoot().performTouchInput {
            up(pointerId = 0)
            up(pointerId = 1)
            click(center)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("1.0x").assertDoesNotExist()
        verify(exactly = 0) { camera.control.setZoomRatio(any()) }
        verify(exactly = 0) { camera.control.focus(any()) }
    }

    @Test
    fun `TC-e676c93a-1e0d-4a5c-af21-9ea616bdb576 확대하는 동안에도 QR을 읽는다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        val previewContent = TestQrScanCameraPreviewContent(control = camera.control)
        var navigateUpCount = 0
        val valueList = mutableListOf<String>()
        setQrScanScreen(
            previewContent = previewContent,
            navigateUp = { navigateUpCount += 1 },
            navigateUpWithValue = { value -> valueList += value },
        )
        pinch(fromDistance = 60F, toDistance = 120F, release = false)

        composeRule.runOnIdle { previewContent.detect(value = SCANNED_VALUE) }
        composeRule.waitForIdle()

        valueList shouldBe listOf(SCANNED_VALUE)
        navigateUpCount shouldBe 0
    }

    @Test
    fun `TC-52d3660e-e72a-4ed3-a8a3-3c6a86999421 배율은 1배부터 카메라가 지원하는 가장 큰 배율까지만 바뀐다`() {
        val caseList =
            listOf(
                ZoomRangeCase(maxZoomRatio = 4F, fromDistance = 60F, toDistance = 120F, zoomRatio = 2F, text = "2.0x"),
                ZoomRangeCase(maxZoomRatio = 4F, fromDistance = 30F, toDistance = 240F, zoomRatio = 4F, text = "4.0x"),
                ZoomRangeCase(maxZoomRatio = 4F, fromDistance = 200F, toDistance = 100F, zoomRatio = 1F, text = "1.0x"),
                ZoomRangeCase(maxZoomRatio = 1F, fromDistance = 60F, toDistance = 120F, zoomRatio = 1F, text = "1.0x"),
            ).map { case -> case to TestCamera(maxZoomRatio = case.maxZoomRatio) }
        var caseIndex by mutableIntStateOf(0)
        composeRule.setContent {
            DiaryTheme {
                key(caseIndex) {
                    QrScanScreen(
                        navigateUp = {},
                        navigateUpWithValue = {},
                        cameraPreviewContent = TestQrScanCameraPreviewContent(control = caseList[caseIndex].second.control),
                    )
                }
            }
        }

        caseList.forEachIndexed { index, (case, camera) ->
            composeRule.runOnIdle { caseIndex = index }
            composeRule.waitForIdle()

            pinch(fromDistance = case.fromDistance, toDistance = case.toDistance, release = false)

            camera.lastZoomRatio() shouldBe (case.zoomRatio plusOrMinus ZOOM_TOLERANCE)
            composeRule.onNodeWithText(case.text).assertExists()
            composeRule.onRoot().performTouchInput {
                up(pointerId = 0)
                up(pointerId = 1)
            }
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `TC-7e8bd296-e907-4264-9ef9-a5f1ccccca4c 고른 곳에 초점을 맞추고 5초가 지나면 다시 자동으로 맞춘다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        setQrScanScreen(previewContent = TestQrScanCameraPreviewContent(control = camera.control))
        composeRule.mainClock.autoAdvance = false

        val resetFocusBaseline = camera.resetFocusCount
        val tappedAt = tap(point = Offset(x = 100F, y = 200F))

        camera.focusPointList.single().x shouldBe 100F
        advanceTo(timeMillis = tappedAt + BEFORE_FOCUS_HOLD_MILLIS)
        camera.resetFocusCount shouldBe resetFocusBaseline
        advanceTo(timeMillis = tappedAt + AFTER_FOCUS_HOLD_MILLIS)
        camera.resetFocusCount shouldBe resetFocusBaseline + 1
    }

    @Test
    fun `TC-6e747349-6dcc-4325-9cf3-92d3d6dc7ddb 5초 안에 다른 곳을 고르면 그곳에 맞추고 5초를 다시 센다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        setQrScanScreen(previewContent = TestQrScanCameraPreviewContent(control = camera.control))
        composeRule.mainClock.autoAdvance = false
        val resetFocusBaseline = camera.resetFocusCount
        val firstTappedAt = tap(point = Offset(x = 100F, y = 200F))
        advanceTo(timeMillis = firstTappedAt + 3_000L)

        val secondTappedAt = tap(point = Offset(x = 200F, y = 300F))

        // 미리보기는 상단 바 아래에서 시작하므로 누른 곳은 두 위치의 차이로 확인한다.
        camera.focusPointList.size shouldBe 2
        camera.focusPointList[1] - camera.focusPointList[0] shouldBe Offset(x = 100F, y = 100F)
        advanceTo(timeMillis = firstTappedAt + AFTER_FOCUS_HOLD_MILLIS)
        camera.resetFocusCount shouldBe resetFocusBaseline
        advanceTo(timeMillis = secondTappedAt + BEFORE_FOCUS_HOLD_MILLIS)
        camera.resetFocusCount shouldBe resetFocusBaseline
        advanceTo(timeMillis = secondTappedAt + AFTER_FOCUS_HOLD_MILLIS)
        camera.resetFocusCount shouldBe resetFocusBaseline + 1
    }

    @Test
    fun `TC-3dcbd40f-9e21-4696-9275-134271e1b6d0 배율을 바꿔도 초점을 맞춘 상태는 바뀌지 않는다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        setQrScanScreen(previewContent = TestQrScanCameraPreviewContent(control = camera.control))
        composeRule.mainClock.autoAdvance = false
        val resetFocusBaseline = camera.resetFocusCount
        val tappedAt = tap(point = Offset(x = 100F, y = 200F))
        advanceTo(timeMillis = tappedAt + 2_000L)

        pinch(fromDistance = 60F, toDistance = 120F, release = true)

        camera.lastZoomRatio() shouldBe (2F plusOrMinus ZOOM_TOLERANCE)
        verify(exactly = 1) { camera.control.focus(any()) }
        advanceTo(timeMillis = tappedAt + BEFORE_FOCUS_HOLD_MILLIS)
        camera.resetFocusCount shouldBe resetFocusBaseline
        advanceTo(timeMillis = tappedAt + AFTER_FOCUS_HOLD_MILLIS)
        camera.resetFocusCount shouldBe resetFocusBaseline + 1
    }

    @Test
    fun `TC-a0196a75-e1bc-4eb9-86f8-f7d31eda186a 앱이 백그라운드에 다녀와도 배율을 유지한다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        val previewContent = TestQrScanCameraPreviewContent(control = camera.control)
        setQrScanScreen(previewContent = previewContent)
        zoomToTwiceAndTap()

        composeRule.runOnIdle { previewContent.isCameraVisible = false }
        composeRule.waitForIdle()
        camera.zoomRatioList.clear()
        val resetFocusBaseline = camera.resetFocusCount
        composeRule.runOnIdle { previewContent.isCameraVisible = true }
        composeRule.waitForIdle()

        camera.zoomRatioList.single() shouldBe (2F plusOrMinus ZOOM_TOLERANCE)
        camera.resetFocusCount shouldBe resetFocusBaseline + 1
        verify(exactly = 1) { camera.control.focus(any()) }
    }

    @Test
    fun `TC-a0196a75-e1bc-4eb9-86f8-f7d31eda186a 화면이 다시 만들어져도 배율을 유지한다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                QrScanScreen(
                    navigateUp = {},
                    navigateUpWithValue = {},
                    cameraPreviewContent = TestQrScanCameraPreviewContent(control = camera.control),
                )
            }
        }
        zoomToTwiceAndTap()
        camera.zoomRatioList.clear()
        val resetFocusBaseline = camera.resetFocusCount

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        camera.zoomRatioList.single() shouldBe (2F plusOrMinus ZOOM_TOLERANCE)
        camera.resetFocusCount shouldBe resetFocusBaseline + 1
        verify(exactly = 1) { camera.control.focus(any()) }
    }

    @Test
    fun `TC-a0196a75-e1bc-4eb9-86f8-f7d31eda186a 시스템이 앱을 되살려도 배율을 유지한다`() {
        val oldCamera = TestCamera(maxZoomRatio = 4F)
        val newCamera = TestCamera(maxZoomRatio = 4F)
        var camera = oldCamera
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                QrScanScreen(
                    navigateUp = {},
                    navigateUpWithValue = {},
                    cameraPreviewContent = TestQrScanCameraPreviewContent(control = camera.control),
                )
            }
        }
        zoomToTwiceAndTap()

        camera = newCamera
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        newCamera.zoomRatioList.single() shouldBe (2F plusOrMinus ZOOM_TOLERANCE)
        newCamera.resetFocusCount shouldBe 1
        verify(exactly = 0) { newCamera.control.focus(any()) }
    }

    @Test
    fun `TC-1ee991b9-68a8-4043-926b-bb9af1d88112 유지한 배율이 범위를 벗어나면 범위 끝의 배율로 보여 준다`() {
        val oldCamera = TestCamera(maxZoomRatio = 4F)
        val newCamera = TestCamera(maxZoomRatio = 2F)
        var camera = oldCamera
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                QrScanScreen(
                    navigateUp = {},
                    navigateUpWithValue = {},
                    cameraPreviewContent = TestQrScanCameraPreviewContent(control = camera.control),
                )
            }
        }
        pinch(fromDistance = 60F, toDistance = 180F, release = true)
        oldCamera.lastZoomRatio() shouldBe (3F plusOrMinus ZOOM_TOLERANCE)

        camera = newCamera
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        newCamera.zoomRatioList.single() shouldBe 2F
    }

    @Test
    fun `TC-796d5874-7283-4ea7-9f14-69d94f28aa1e 화면을 떠난 뒤 다시 QR 스캔을 시작하면 1배로 시작한다`() {
        val camera = TestCamera(maxZoomRatio = 4F)
        var isShown by mutableStateOf(true)
        composeRule.setContent {
            DiaryTheme {
                if (isShown) {
                    QrScanScreen(
                        navigateUp = {},
                        navigateUpWithValue = {},
                        cameraPreviewContent = TestQrScanCameraPreviewContent(control = camera.control),
                    )
                }
            }
        }
        pinch(fromDistance = 60F, toDistance = 120F, release = true)
        camera.lastZoomRatio() shouldBe (2F plusOrMinus ZOOM_TOLERANCE)

        composeRule.runOnIdle { isShown = false }
        composeRule.waitForIdle()
        camera.zoomRatioList.clear()
        composeRule.runOnIdle { isShown = true }
        composeRule.waitForIdle()

        camera.zoomRatioList.single() shouldBe 1F
    }

    private fun setQrScanScreen(
        previewContent: QrScanCameraPreviewContent,
        navigateUp: () -> Unit = {},
        navigateUpWithValue: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            DiaryTheme {
                QrScanScreen(
                    navigateUp = navigateUp,
                    navigateUpWithValue = navigateUpWithValue,
                    cameraPreviewContent = previewContent,
                )
            }
        }
    }

    // 두 손가락을 화면 가운데에서 가로로 벌리거나 좁힌다. 배율은 두 손가락 사이 거리의 비율만큼 바뀐다.
    private fun pinch(
        fromDistance: Float,
        toDistance: Float,
        release: Boolean,
    ) {
        composeRule.onRoot().performTouchInput {
            down(pointerId = 0, position = center - Offset(x = fromDistance / 2, y = 0F))
            down(pointerId = 1, position = center + Offset(x = fromDistance / 2, y = 0F))
            moveTo(pointerId = 0, position = center - Offset(x = toDistance / 2, y = 0F))
            moveTo(pointerId = 1, position = center + Offset(x = toDistance / 2, y = 0F))
            if (release) {
                up(pointerId = 0)
                up(pointerId = 1)
            }
        }
        composeRule.waitForIdle()
    }

    private fun tap(point: Offset): Long {
        composeRule.onRoot().performTouchInput { click(point) }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        return composeRule.mainClock.currentTime
    }

    private fun advanceTo(timeMillis: Long) {
        val remaining = timeMillis - composeRule.mainClock.currentTime
        if (remaining > 0) composeRule.mainClock.advanceTimeBy(remaining)
        composeRule.waitForIdle()
    }

    private fun zoomToTwiceAndTap() {
        pinch(fromDistance = 60F, toDistance = 120F, release = true)
        composeRule.onRoot().performTouchInput { click(center) }
        composeRule.waitForIdle()
    }

    private companion object {
        const val SCANNED_VALUE = "https://example.com"
        const val ZOOM_TOLERANCE = 0.01F
        const val BEFORE_FOCUS_HOLD_MILLIS = 4_900L
        const val AFTER_FOCUS_HOLD_MILLIS = 5_100L
    }
}

private data class ZoomRangeCase(
    val maxZoomRatio: Float,
    val fromDistance: Float,
    val toDistance: Float,
    val zoomRatio: Float,
    val text: String,
)

private class TestCamera(
    maxZoomRatio: Float,
) {
    val zoomRatioList = mutableListOf<Float>()
    val focusPointList = mutableListOf<Offset>()
    val control: QrScanCameraControl =
        mockk(relaxed = true) {
            every { this@mockk.maxZoomRatio } returns maxZoomRatio
            every { setZoomRatio(capture(zoomRatioList)) } returns Unit
            every { focus(capture(focusPointList)) } returns Unit
            every { resetFocus() } answers { resetFocusCount += 1 }
        }

    var resetFocusCount: Int = 0
        private set

    fun lastZoomRatio(): Float = zoomRatioList.last()
}

// 카메라 미리보기 경계의 대체 구현이다. 카메라 모습이 보이는 동안 테스트가 정한 카메라를 조작 대상으로 붙이기만 한다.
private class TestQrScanCameraPreviewContent(
    private val control: QrScanCameraControl,
    isCameraVisible: Boolean = true,
) : QrScanCameraPreviewContent {
    var isCameraVisible: Boolean by mutableStateOf(isCameraVisible)
    private var onDetect: (String) -> Unit = {}

    fun detect(value: String) {
        onDetect(value)
    }

    @Composable
    override fun Content(
        onDetect: (String) -> Unit,
        adjustState: QrScanCameraAdjustState,
        modifier: Modifier,
    ) {
        this.onDetect = onDetect
        val isVisible = isCameraVisible

        DisposableEffect(isVisible, adjustState) {
            if (isVisible) adjustState.attach(control = control)
            onDispose { adjustState.detach(control = control) }
        }

        Box(modifier = modifier)
    }
}
