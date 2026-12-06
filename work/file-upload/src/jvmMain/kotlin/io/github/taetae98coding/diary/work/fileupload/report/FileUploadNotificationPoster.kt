package io.github.taetae98coding.diary.work.fileupload.report

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.library.usernotifications.UserNotificationCenter

// macOS 알림 센터로 알림 하나를 보내는 경계. 테스트가 시스템 알림 센터 대신 보낸 알림을 받을 수 있게 둔다.
internal fun interface FileUploadNotificationPoster {
    fun post(
        identifier: String,
        content: FileUploadNotificationContent,
        userInfo: Map<String, String>,
    )
}

@Inject
@ContributesBinding(AppScope::class)
internal class UserNotificationCenterPoster : FileUploadNotificationPoster {
    override fun post(
        identifier: String,
        content: FileUploadNotificationContent,
        userInfo: Map<String, String>,
    ) {
        UserNotificationCenter.post(identifier = identifier, title = content.title, body = content.body, userInfo = userInfo)
    }
}
