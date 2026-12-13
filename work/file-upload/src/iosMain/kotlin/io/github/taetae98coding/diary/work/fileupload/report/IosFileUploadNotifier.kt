package io.github.taetae98coding.diary.work.fileupload.report

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.navigation.ScreenDeepLink
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

@Inject
@ContributesBinding(AppScope::class)
internal class IosFileUploadNotifier : FileUploadNotifier {
    override fun notifyResult(result: FileUploadResult) {
        val notificationContent = result.notificationContent()
        val content =
            UNMutableNotificationContent().apply {
                setTitle(notificationContent.title)
                if (notificationContent.body.isNotEmpty()) setBody(notificationContent.body)
                setUserInfo(mapOf(ScreenDeepLink.NOTIFICATION_DATA_KEY to ScreenDeepLink.FILE_HOME))
            }
        val request =
            UNNotificationRequest.requestWithIdentifier(
                identifier = FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER,
                content = content,
                trigger = null,
            )

        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request = request, withCompletionHandler = null)
    }
}
