package io.github.taetae98coding.diary.compose.core.dialog

import androidx.compose.animation.core.animate
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.SliderState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.taetae98coding.diary.library.compose.ui.color.toHexString
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val CHANNEL_MAX = 255
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val CHANNEL_MASK = 0xFF

@Stable
internal class ColorPickerState(
    val redSliderState: SliderState,
    val greenSliderState: SliderState,
    val blueSliderState: SliderState,
    val hexTextFieldState: TextFieldState,
) {
    val color: Color
        get() =
            Color(
                red = redSliderState.value.roundToInt(),
                green = greenSliderState.value.roundToInt(),
                blue = blueSliderState.value.roundToInt(),
            )

    private var targetColor: Color? by mutableStateOf(null)

    val editingColor: Color
        get() = targetColor ?: color

    private val animationMutatorMutex = MutatorMutex()

    suspend fun animateColorTo(value: Color) {
        // 앞선 전환이 취소되는 사이에도 편집 중인 컬러가 중간 컬러로 돌아가지 않게, 목표를 먼저 바꾸고 아직 자기 목표일 때만 지운다.
        targetColor = value

        try {
            animationMutatorMutex.mutate {
                val argb = value.toArgb()

                coroutineScope {
                    launch { redSliderState.animateTo(target = (argb shr RED_SHIFT and CHANNEL_MASK).toFloat()) }
                    launch { greenSliderState.animateTo(target = (argb shr GREEN_SHIFT and CHANNEL_MASK).toFloat()) }
                    launch { blueSliderState.animateTo(target = (argb and CHANNEL_MASK).toFloat()) }
                }
            }
        } finally {
            if (targetColor == value) {
                targetColor = null
            }
        }
    }
}

private suspend fun SliderState.animateTo(target: Float) {
    animate(initialValue = value, targetValue = target) { current, _ ->
        value = current
    }
}

@Composable
internal fun rememberColorPickerState(initialColor: Color): ColorPickerState {
    val argb = initialColor.toArgb()
    val redSliderState = rememberSliderState(value = (argb shr RED_SHIFT and CHANNEL_MASK).toFloat(), trackRange = 0F..CHANNEL_MAX.toFloat())
    val greenSliderState = rememberSliderState(value = (argb shr GREEN_SHIFT and CHANNEL_MASK).toFloat(), trackRange = 0F..CHANNEL_MAX.toFloat())
    val blueSliderState = rememberSliderState(value = (argb and CHANNEL_MASK).toFloat(), trackRange = 0F..CHANNEL_MAX.toFloat())
    val hexTextFieldState = rememberTextFieldState(initialText = initialColor.toHexString())

    return remember(redSliderState, greenSliderState, blueSliderState, hexTextFieldState) {
        ColorPickerState(
            redSliderState = redSliderState,
            greenSliderState = greenSliderState,
            blueSliderState = blueSliderState,
            hexTextFieldState = hexTextFieldState,
        )
    }
}
