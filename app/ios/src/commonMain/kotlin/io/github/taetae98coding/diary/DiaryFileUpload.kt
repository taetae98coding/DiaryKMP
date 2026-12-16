package io.github.taetae98coding.diary

import io.github.taetae98coding.diary.core.network.impl.file.transport.FILE_UPLOAD_BACKGROUND_EVENTS_FINISHED_NOTIFICATION
import io.github.taetae98coding.diary.core.network.impl.file.transport.FILE_UPLOAD_SESSION_IDENTIFIER
import io.github.taetae98coding.diary.work.fileupload.report.FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER

// Swift의 알림 대리 객체와 백그라운드 작업이 Kotlin과 같은 값으로 알림과 전송 세션을 알아봐야 한다.
public object DiaryFileUpload {
    public val resultNotificationIdentifier: String
        get() = FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER

    public val backgroundSessionIdentifier: String
        get() = FILE_UPLOAD_SESSION_IDENTIFIER

    public val backgroundEventsFinishedNotificationName: String
        get() = FILE_UPLOAD_BACKGROUND_EVENTS_FINISHED_NOTIFICATION
}
