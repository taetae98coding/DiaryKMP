package io.github.taetae98coding.diary.work.fileupload.report

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.navigation.ScreenDeepLink

@Inject
@ContributesBinding(AppScope::class)
internal class JvmFileUploadNotifier(
    private val poster: FileUploadNotificationPoster,
) : FileUploadNotifier {
    override fun notifyResult(result: FileUploadResult) {
        poster.post(
            identifier = FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER,
            content = result.notificationContent(),
            userInfo = mapOf(ScreenDeepLink.NOTIFICATION_DATA_KEY to ScreenDeepLink.FILE_HOME),
        )
    }
}
