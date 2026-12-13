package io.github.taetae98coding.diary.feature.qr.ui.add.form

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import io.github.taetae98coding.diary.domain.qr.content.QrContent
import io.github.taetae98coding.diary.domain.qr.content.QrFormat
import io.github.taetae98coding.diary.domain.qr.content.patch
import io.github.taetae98coding.diary.domain.qr.fitsInQrCode

internal class QrFieldInputTransformation(
    private val field: QrTextField,
    private val rawProvider: () -> String,
    private val writtenContentProvider: () -> QrContent,
    private val contentOf: (format: QrFormat, editedField: QrTextField, editedText: String) -> QrContent,
    private val onShortened: (value: String) -> Unit,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val format = field.format
        val raw = rawProvider()
        val edited = asCharSequence().toString()
        val value =
            if (format == QrFormat.TEXT) {
                edited
            } else {
                contentOf(format, field, edited).patch(raw = raw, previous = writtenContentProvider())
            }
        if (value.isEmpty() || value.fitsInQrCode()) return

        if (asCharSequence().isDeletionOf(originalText) && value.length < raw.length) {
            onShortened(value)
        } else {
            revertAllChanges()
        }
    }
}

// 앞과 뒤가 그대로 남고 가운데 한 구간만 빠졌으면 지우기만 한 입력이다.
private fun CharSequence.isDeletionOf(original: CharSequence): Boolean = length < original.length && commonPrefixWith(original).length + commonSuffixWith(original).length >= length

internal val QrTextField.format: QrFormat
    get() =
        when (this) {
            QrTextField.TEXT -> QrFormat.TEXT

            QrTextField.URL -> QrFormat.URL

            QrTextField.CONTACT_NAME,
            QrTextField.CONTACT_PHONE_NUMBER,
            QrTextField.CONTACT_EMAIL,
            QrTextField.CONTACT_COMPANY,
            QrTextField.CONTACT_ADDRESS,
            QrTextField.CONTACT_WEBSITE,
            -> QrFormat.CONTACT

            QrTextField.WIFI_SSID,
            QrTextField.WIFI_PASSWORD,
            -> QrFormat.WIFI

            QrTextField.LATITUDE,
            QrTextField.LONGITUDE,
            -> QrFormat.LOCATION

            QrTextField.EMAIL_TO,
            QrTextField.EMAIL_SUBJECT,
            QrTextField.EMAIL_BODY,
            -> QrFormat.EMAIL

            QrTextField.PHONE_NUMBER -> QrFormat.PHONE

            QrTextField.SMS_PHONE_NUMBER,
            QrTextField.SMS_MESSAGE,
            -> QrFormat.SMS

            QrTextField.EVENT_TITLE,
            QrTextField.EVENT_LOCATION,
            QrTextField.EVENT_DESCRIPTION,
            -> QrFormat.EVENT
        }
