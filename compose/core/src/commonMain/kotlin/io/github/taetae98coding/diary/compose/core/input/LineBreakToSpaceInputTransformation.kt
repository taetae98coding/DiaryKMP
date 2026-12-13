package io.github.taetae98coding.diary.compose.core.input

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer

// 한 줄 입력은 줄바꿈을 공백으로 그릴 뿐 값에는 남기므로, 붙여 넣은 줄바꿈을 값에서도 공백으로 바꾼다.
internal object LineBreakToSpaceInputTransformation : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        var index = length - 1

        while (index >= 0) {
            when (charAt(index)) {
                LINE_FEED if index > 0 && charAt(index - 1) == CARRIAGE_RETURN -> {
                    replace(index - 1, index + 1, SPACE)
                    index -= 2
                }

                LINE_FEED, CARRIAGE_RETURN -> {
                    replace(index, index + 1, SPACE)
                    index -= 1
                }

                else -> {
                    index -= 1
                }
            }
        }
    }
}

private const val LINE_FEED = '\n'
private const val CARRIAGE_RETURN = '\r'
private const val SPACE = " "
