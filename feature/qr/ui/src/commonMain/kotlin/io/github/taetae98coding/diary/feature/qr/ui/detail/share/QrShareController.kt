package io.github.taetae98coding.diary.feature.qr.ui.detail.share

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import io.github.taetae98coding.diary.compose.core.share.ContentSharer
import io.github.taetae98coding.diary.compose.core.share.ContentSharerFactory
import io.github.taetae98coding.diary.compose.core.share.ShareContent
import io.github.taetae98coding.diary.compose.core.share.ShareFileType
import io.github.taetae98coding.diary.compose.core.share.ShareResult
import io.github.taetae98coding.diary.compose.core.share.shareFailedMessage
import io.github.taetae98coding.diary.compose.core.snackbar.showImmediate
import io.github.taetae98coding.diary.domain.qr.content.QrFormat
import io.github.taetae98coding.diary.feature.qr.ui.Res
import io.github.taetae98coding.diary.feature.qr.ui.add.form.QrAddFormState
import io.github.taetae98coding.diary.feature.qr.ui.add.qrValueEmptyMessageMap
import io.github.taetae98coding.diary.feature.qr.ui.detail.focusEmptyValue
import io.github.taetae98coding.diary.feature.qr.ui.qr_detail_value_too_long_message
import org.jetbrains.compose.resources.stringResource

@Stable
internal class QrShareController(
    private val sharer: ContentSharer,
    private val encoder: QrCodePngEncoder,
    private val failedMessage: String,
    private val emptyMessageMap: Map<QrFormat, String>,
    private val valueTooLongMessage: String,
) {
    suspend fun share(
        state: QrAddFormState,
        savedTitle: String,
    ) {
        val contentState = state.contentState

        when {
            contentState.isQrValueTooLong -> {
                state.focusEmptyValue()
                state.snackbarHostState.showImmediate(message = valueTooLongMessage)
            }

            contentState.qrValue.isEmpty() -> {
                state.focusEmptyValue()
                state.snackbarHostState.showImmediate(message = emptyMessageMap.getValue(contentState.format))
            }

            else -> {
                share(
                    title = state.detail.title.ifBlank { savedTitle },
                    qrValue = contentState.qrValue,
                    snackbarHostState = state.snackbarHostState,
                )
            }
        }
    }

    private suspend fun share(
        title: String,
        qrValue: String,
        snackbarHostState: SnackbarHostState,
    ) {
        // PNG로 만들지 못하면 인코더가 IllegalStateException을 던진다. 담을 수 없는 값은 위에서 거르지만 인코더는 IllegalArgumentException을 던진다.
        val result =
            try {
                val bytes = encoder.encode(value = qrValue)
                sharer.share(content = ShareContent.File(bytes = bytes, name = title, type = ShareFileType.PNG, text = title, title = title))
            } catch (_: IllegalArgumentException) {
                ShareResult.FAILED
            } catch (_: IllegalStateException) {
                ShareResult.FAILED
            }

        if (result == ShareResult.FAILED) {
            snackbarHostState.showImmediate(message = failedMessage)
        }
    }
}

@Composable
internal fun rememberQrShareController(
    sharerFactory: ContentSharerFactory,
    encoder: QrCodePngEncoder,
): QrShareController {
    val sharer = sharerFactory.rememberContentSharer()
    val failedMessage = shareFailedMessage()
    val emptyMessageMap = qrValueEmptyMessageMap()
    val valueTooLongMessage = stringResource(Res.string.qr_detail_value_too_long_message)

    return remember(sharer, encoder, failedMessage, emptyMessageMap, valueTooLongMessage) {
        QrShareController(
            sharer = sharer,
            encoder = encoder,
            failedMessage = failedMessage,
            emptyMessageMap = emptyMessageMap,
            valueTooLongMessage = valueTooLongMessage,
        )
    }
}
