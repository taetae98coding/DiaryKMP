package io.github.taetae98coding.diary.core.file.impl.datasource

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.file.api.datasource.FileDownloadLocalDataSource
import io.github.taetae98coding.diary.core.file.impl.di.FileDispatcher
import io.github.taetae98coding.diary.core.file.impl.di.FileDownloadTemporaryDirectory
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.RawSink
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlin.uuid.Uuid

@Inject
@ContributesBinding(AppScope::class)
internal class FileDownloadLocalDataSourceImpl(
    @FileDispatcher
    private val dispatcher: CoroutineDispatcher,
    @FileDownloadTemporaryDirectory
    private val temporaryDirectory: String,
    private val legacyDownloadDirectoryRelease: LegacyDownloadDirectoryRelease,
    private val downloadDestination: DownloadDestination,
) : FileDownloadLocalDataSource {
    // 내려받을 때마다 폴더를 따로 만들어, 같은 이름의 파일을 받아도 저장 창에 그 이름을 그대로 넘긴다.
    override suspend fun saveTemporary(
        name: String,
        write: suspend (RawSink) -> Unit,
    ): DownloadedFile =
        withContext(dispatcher) {
            val directory = Path(temporaryDirectory, Uuid.random().toString())
            val path = Path(directory, name)

            SystemFileSystem.createDirectories(directory)
            try {
                SystemFileSystem.sink(path).use { sink -> write(sink) }
            } catch (throwable: Throwable) {
                directory.deleteRecursively()
                throw throwable
            }

            DownloadedFile(path = path.toString(), name = name)
        }

    override suspend fun copyTemporary(
        file: DownloadedFile,
        destination: String,
    ) {
        withContext(dispatcher) {
            SystemFileSystem.source(Path(file.path)).buffered().use { source ->
                val sink = downloadDestination.openSink(destination = destination)
                try {
                    sink.buffered().use { buffered -> buffered.transferFrom(source) }
                } catch (throwable: Throwable) {
                    downloadDestination.deleteWritten(destination = destination, cause = throwable)
                    throw throwable
                }
            }
        }
    }

    override suspend fun deleteTemporary(file: DownloadedFile) {
        withContext(dispatcher) {
            val path = Path(file.path)

            (path.parent ?: path).deleteRecursively()
        }
    }

    override suspend fun clearLeftovers() {
        withContext(dispatcher) {
            val root = Path(temporaryDirectory)

            if (SystemFileSystem.exists(root)) {
                SystemFileSystem.list(root).forEach { child ->
                    currentCoroutineContext().ensureActive()
                    child.deleteRecursively()
                }
            }
        }
        legacyDownloadDirectoryRelease.release()
    }

    // 지우지 못해도 쓰기가 실패한 원인을 그대로 올린다.
    private fun DownloadDestination.deleteWritten(
        destination: String,
        cause: Throwable,
    ) {
        try {
            delete(destination = destination)
        } catch (exception: IOException) {
            cause.addSuppressed(exception)
        }
    }

    private fun Path.deleteRecursively() {
        if (!SystemFileSystem.exists(this)) return

        if (SystemFileSystem.metadataOrNull(this)?.isDirectory == true) {
            SystemFileSystem.list(this).forEach { child -> child.deleteRecursively() }
        }
        SystemFileSystem.delete(this, mustExist = false)
    }
}
