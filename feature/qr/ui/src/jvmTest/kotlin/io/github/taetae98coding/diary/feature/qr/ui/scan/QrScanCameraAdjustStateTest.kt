package io.github.taetae98coding.diary.feature.qr.ui.scan

import androidx.compose.ui.geometry.Offset
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.numericFloat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class QrScanCameraAdjustStateTest :
    FunSpec({
        test("앞서 붙인 카메라를 떼어도 지금 붙어 있는 카메라는 그대로 둔다") {
            val oldControl = cameraControl(maxZoomRatio = Arb.numericFloat(min = 1F, max = 10F).next())
            val newControl = cameraControl(maxZoomRatio = Arb.numericFloat(min = 1F, max = 10F).next())
            val state = QrScanCameraAdjustState()
            state.attach(control = oldControl)
            state.attach(control = newControl)

            state.detach(control = oldControl)

            state.control shouldBeSameInstanceAs newControl
        }

        test("카메라를 떼면 확대 중 표시와 고른 곳을 지운다") {
            val control = cameraControl(maxZoomRatio = Arb.numericFloat(min = 1F, max = 10F).next())
            val state = QrScanCameraAdjustState()
            state.attach(control = control)
            state.startZoom()
            state.focus(point = Offset(x = Arb.numericFloat().next(), y = Arb.numericFloat().next()))

            state.detach(control = control)

            state.isZooming shouldBe false
            state.focusPoint.shouldBeNull()
        }

        test("카메라가 없으면 확대와 초점 맞추기를 받지 않는다") {
            val state = QrScanCameraAdjustState()

            state.startZoom()
            state.zoomBy(scale = 2F)
            state.focus(point = Offset(x = Arb.numericFloat().next(), y = Arb.numericFloat().next()))

            state.isZooming shouldBe false
            state.zoomRatio shouldBe 1F
            state.focusPoint.shouldBeNull()
        }

        test("카메라를 다시 붙이면 앞서 바꾼 배율을 범위 안으로 맞춰 요청하고 자동 초점을 요청한다") {
            val oldControl = cameraControl(maxZoomRatio = 4F)
            val newControl = cameraControl(maxZoomRatio = 2F)
            val state = QrScanCameraAdjustState()
            state.attach(control = oldControl)
            state.zoomBy(scale = 3F)
            state.detach(control = oldControl)

            state.attach(control = newControl)

            state.zoomRatio shouldBe 2F
            verify(exactly = 1) { newControl.setZoomRatio(2F) }
            verify(exactly = 1) { newControl.resetFocus() }
        }

        test("배율 글은 소수점 아래 한 자리까지 반올림해 적는다") {
            mapOf(1F to "1.0", 2.04F to "2.0", 2.05F to "2.1", 2.5F to "2.5", 10F to "10.0").forEach { (ratio, text) ->
                ratio.toZoomRatioText() shouldBe text
            }
        }
    })

private fun cameraControl(maxZoomRatio: Float): QrScanCameraControl =
    mockk(relaxed = true) {
        every { this@mockk.maxZoomRatio } returns maxZoomRatio
    }
