package io.github.taetae98coding.diary.core.network.impl.file.transport

import io.github.taetae98coding.diary.core.network.api.file.entity.ContinuedFileUploadRemoteEntity
import io.github.taetae98coding.diary.core.network.api.file.entity.ContinuedFileUploadResultRemoteEntity
import io.github.taetae98coding.diary.core.network.api.file.entity.FileRemoteEntity
import io.github.taetae98coding.diary.core.network.api.file.exception.FileTooLargeRemoteException
import io.github.taetae98coding.diary.library.ktor.reportRemoteResponse
import io.ktor.http.HttpStatusCode
import platform.Foundation.HTTPMethod
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSURLSessionTask

internal fun NSURLSessionTask.toResult(
    error: NSError?,
    responseBody: String,
): Result<FileRemoteEntity> {
    val statusCode = (response as? NSHTTPURLResponse)?.statusCode?.toInt()

    return when {
        error != null -> Result.failure(IllegalStateException("File upload failed. error=${error.localizedDescription}"))

        statusCode == HttpStatusCode.PayloadTooLarge.value -> Result.failure(FileTooLargeRemoteException(message = responseBody))

        statusCode != null && statusCode in HttpStatusCode.OK.value..<HttpStatusCode.MultipleChoices.value ->
            runCatching { uploadTaskJson.decodeFromString<FileRemoteEntity>(responseBody) }

        else -> Result.failure(IllegalStateException("File upload failed. status=$statusCode, body=$responseBody"))
    }
}

// 운영체제의 전송 수단이 받은 응답은 Ktor의 보고 플러그인을 거치지 않으므로 같은 기준으로 따로 보고한다.
// 연결이 끊기거나 취소되어 오류로 끝난 전송은 응답을 끝까지 받지 못한 것이므로 보고하지 않는다.
internal fun NSURLSessionTask.reportResponseFailure(
    error: NSError?,
    result: Result<FileRemoteEntity>,
) {
    val statusCode = (response as? NSHTTPURLResponse)?.statusCode?.toInt()
    val request = originalRequest
    val url = request?.URL

    if (error != null || statusCode == null || url == null) return

    reportRemoteResponse(
        method = request.HTTPMethod.orEmpty(),
        host = url.host.orEmpty(),
        encodedPath = url.path.orEmpty(),
        statusCode = statusCode,
        unreadableCause = result.exceptionOrNull(),
    )
}

internal fun Result<FileRemoteEntity>.toContinuedResult(name: String): ContinuedFileUploadResultRemoteEntity =
    fold(
        onSuccess = { file -> ContinuedFileUploadResultRemoteEntity.Succeeded(name = name, file = file) },
        onFailure = { throwable ->
            if (throwable is FileTooLargeRemoteException) {
                ContinuedFileUploadResultRemoteEntity.TooLarge(name = name)
            } else {
                ContinuedFileUploadResultRemoteEntity.Failed(name = name)
            }
        },
    )

internal fun NSURLSessionTask.toContinuedUpload(
    totalSentBytes: Long,
    totalLength: Long,
): ContinuedFileUploadRemoteEntity {
    val description = uploadTaskDescription
    val contentLength = description?.contentLength ?: totalLength
    val headBytes = description?.headBytes ?: 0

    return ContinuedFileUploadRemoteEntity(
        name = description?.name.orEmpty(),
        contentLength = contentLength,
        sentBytes = (totalSentBytes - headBytes).coerceIn(0, contentLength),
    )
}
