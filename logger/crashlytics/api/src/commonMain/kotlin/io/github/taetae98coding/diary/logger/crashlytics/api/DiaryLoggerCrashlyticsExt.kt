package io.github.taetae98coding.diary.logger.crashlytics.api

import io.github.taetae98coding.diary.logger.core.DiaryLogger

public fun DiaryLogger.logCrashlyticsFailure(
    name: String,
    throwable: Throwable,
) {
    log(log = CrashlyticsLog(message = "$name 실패", throwable = throwable))
}
