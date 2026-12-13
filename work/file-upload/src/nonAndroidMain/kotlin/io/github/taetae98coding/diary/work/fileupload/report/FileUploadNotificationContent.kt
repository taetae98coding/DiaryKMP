package io.github.taetae98coding.diary.work.fileupload.report

import io.github.taetae98coding.diary.library.locale.DeviceLocale

// iosApp의 NotificationDelegate.swift와 데스크톱 앱이 시작할 때 설치하는 알림 대리 객체가 이 값으로 결과 알림을 알아본다.
// Swift는 이 모듈을 직접 참조하지 않으므로 값을 바꾸면 NotificationDelegate.swift의 값도 함께 바꾼다.
public const val FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER: String = "fileUploadResult"

private const val KOREAN_LANGUAGE_PREFIX: String = "ko"

// Android는 문자열 리소스로 문구를 고르고, 리소스가 없는 iOS와 데스크톱 앱은 이 문구를 함께 쓴다.
internal data class FileUploadNotificationContent(
    val title: String,
    val body: String,
)

internal fun FileUploadResult.notificationContent(languageTag: String = DeviceLocale.currentLanguageTag()): FileUploadNotificationContent {
    val text = if (languageTag.startsWith(KOREAN_LANGUAGE_PREFIX)) KoreanFileUploadNotificationText else EnglishFileUploadNotificationText

    return FileUploadNotificationContent(
        title = title(text = text),
        body = body(text = text),
    )
}

private fun FileUploadResult.title(text: FileUploadNotificationText): String =
    when (this) {
        is FileUploadResult.Succeeded -> text.succeededTitle
        is FileUploadResult.TooLarge, is FileUploadResult.Failed -> text.failedTitle
    }

private fun FileUploadResult.body(text: FileUploadNotificationText): String =
    when (this) {
        is FileUploadResult.Succeeded -> name
        is FileUploadResult.TooLarge -> text.tooLargeBody
        is FileUploadResult.Failed -> name
    }

private data class FileUploadNotificationText(
    val succeededTitle: String,
    val failedTitle: String,
    val tooLargeBody: String,
)

private val KoreanFileUploadNotificationText =
    FileUploadNotificationText(
        succeededTitle = "파일을 올렸습니다",
        failedTitle = "파일을 올리지 못했습니다",
        tooLargeBody = "50MB 이하 파일만 올릴 수 있습니다.",
    )

private val EnglishFileUploadNotificationText =
    FileUploadNotificationText(
        succeededTitle = "File uploaded",
        failedTitle = "Couldn't upload the file",
        tooLargeBody = "Only files up to 50 MB can be uploaded.",
    )
