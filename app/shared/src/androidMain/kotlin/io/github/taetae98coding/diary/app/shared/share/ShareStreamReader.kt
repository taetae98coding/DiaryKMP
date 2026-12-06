package io.github.taetae98coding.diary.app.shared.share

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.Reader
import kotlin.coroutines.cancellation.CancellationException

public class ShareStreamReader internal constructor(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher,
) {
    public suspend fun mimeType(uri: Uri): String =
        withContext(dispatcher) {
            runCatchingReadFailure { context.contentResolver.getType(uri) }.orEmpty()
        }

    // 다른 앱이 이 앱 자신의 provider 주소를 보내 앱 안의 비공개 파일을 읽게 하지 못하도록, 다른 앱의 content 주소만 연다.
    public suspend fun isReadable(uri: Uri): Boolean =
        withContext(dispatcher) {
            val authority = uri.authority.orEmpty()
            if (uri.scheme != ContentResolver.SCHEME_CONTENT || authority.isEmpty()) return@withContext false

            val provider = context.packageManager.resolveContentProvider(authority, PackageManager.ComponentInfoFlags.of(0L))
            provider?.packageName != context.packageName
        }

    public suspend fun readText(
        uri: Uri,
        consume: (Sequence<String>) -> String,
    ): String =
        withContext(dispatcher) {
            runCatchingReadFailure {
                context.contentResolver.openInputStream(uri)?.use { stream -> consume(stream.bufferedReader().pieces(job = coroutineContext.job)) }
            }.orEmpty()
        }
}

// 줄바꿈 바로 뒤에서 조각을 나누고, 줄바꿈 없이 긴 줄도 메모리에 다 담지 않도록 일정 길이마다 나눈다. 두 글자로 이루어진 문자는 가르지 않는다.
private fun Reader.pieces(job: Job): Sequence<String> =
    sequence {
        val builder = StringBuilder()
        while (true) {
            val code = read()
            if (code < 0) break

            val char = code.toChar()
            builder.append(char)
            if (char == '\n' || (builder.length >= MAX_PIECE_LENGTH && !char.isHighSurrogate())) {
                job.ensureActive()
                yield(builder.toString())
                builder.clear()
            }
        }
        if (builder.isNotEmpty()) yield(builder.toString())
    }

private const val MAX_PIECE_LENGTH = 8 * 1024

// 보낸 앱이 권한을 주지 않았거나 파일이 사라진 주소는 열지 못한 것으로 다루고, 취소는 그대로 전달한다.
private inline fun <T> runCatchingReadFailure(block: () -> T): T? =
    try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IllegalStateException) {
        null
    }
