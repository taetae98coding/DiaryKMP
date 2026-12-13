package io.github.taetae98coding.diary.compose.core.input

import androidx.compose.animation.VectorConverter
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.taetae98coding.diary.library.compose.ui.color.randomColor

@Stable
public class DiaryColorInputState(
    initialColor: Color,
) {
    public var color: Color by mutableStateOf(initialColor)
        private set

    private val backgroundAnimatable =
        Animatable(
            initialValue = initialColor,
            typeConverter = Color.VectorConverter(initialColor.colorSpace),
        )

    internal val backgroundColor: Color
        get() = backgroundAnimatable.value

    public suspend fun animateTo(color: Color) {
        this.color = color
        backgroundAnimatable.animateTo(targetValue = color)
    }

    public companion object {
        internal val Saver =
            Saver<DiaryColorInputState, Int>(
                save = { it.color.toArgb() },
                restore = { DiaryColorInputState(initialColor = Color(color = it)) },
            )
    }
}

@Composable
public fun rememberDiaryColorInputState(initialColor: Color = randomColor()): DiaryColorInputState =
    rememberSaveable(saver = DiaryColorInputState.Saver) {
        DiaryColorInputState(initialColor = initialColor)
    }
