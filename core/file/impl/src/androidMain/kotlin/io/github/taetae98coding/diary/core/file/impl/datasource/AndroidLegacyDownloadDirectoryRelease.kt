package io.github.taetae98coding.diary.core.file.impl.datasource

import android.content.Context
import android.content.Intent
import android.provider.DocumentsContract
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.file.impl.di.FileDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val DIRECTORY_PERMISSION_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

// 이전 버전은 다운로드 위치로 고른 폴더를 계속 쓰려고 폴더 허락을 받아 두었다. 올리기에 고른 파일의 허락은 폴더가 아니므로 남긴다.
@Inject
@ContributesBinding(AppScope::class)
internal class AndroidLegacyDownloadDirectoryRelease(
    private val context: Context,
    @FileDispatcher
    private val dispatcher: CoroutineDispatcher,
) : LegacyDownloadDirectoryRelease {
    override suspend fun release() {
        withContext(dispatcher) {
            val contentResolver = context.contentResolver

            contentResolver.persistedUriPermissions
                .filter { permission -> permission.isWritePermission && DocumentsContract.isTreeUri(permission.uri) }
                .forEach { permission ->
                    currentCoroutineContext().ensureActive()
                    contentResolver.releasePersistableUriPermission(permission.uri, DIRECTORY_PERMISSION_FLAGS)
                }
        }
    }
}
