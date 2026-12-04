package io.github.taetae98coding.diary.data.file.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.file.api.datasource.FileLocalDataSource
import io.github.taetae98coding.diary.core.model.file.ContinuedFileUpload
import io.github.taetae98coding.diary.core.model.file.ContinuedFileUploadResult
import io.github.taetae98coding.diary.core.model.file.DiaryFile
import io.github.taetae98coding.diary.core.model.file.FileUploadSource
import io.github.taetae98coding.diary.core.model.file.FileUri
import io.github.taetae98coding.diary.core.network.api.file.datasource.FileRemoteDataSource
import io.github.taetae98coding.diary.core.network.api.file.exception.FileTooLargeRemoteException
import io.github.taetae98coding.diary.data.core.paging.PAGE_SIZE
import io.github.taetae98coding.diary.data.file.mapper.toDomain
import io.github.taetae98coding.diary.data.file.paging.FilePagingSource
import io.github.taetae98coding.diary.data.file.update.FileUpdateHolder
import io.github.taetae98coding.diary.domain.file.exception.FileTooLargeException
import io.github.taetae98coding.diary.domain.file.exception.FileUnreadableException
import io.github.taetae98coding.diary.domain.file.repository.FileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.uuid.Uuid

private const val UNKNOWN_MIME_TYPE = "application/octet-stream"

@Inject
@ContributesBinding(AppScope::class)
internal class FileRepositoryImpl(
    private val fileLocalDataSource: FileLocalDataSource,
    private val fileRemoteDataSource: FileRemoteDataSource,
    private val fileUpdateHolder: FileUpdateHolder,
) : FileRepository {
    override fun page(): Flow<PagingData<DiaryFile>> =
        Pager(
            config =
                PagingConfig(
                    pageSize = PAGE_SIZE,
                    initialLoadSize = PAGE_SIZE,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = { FilePagingSource(fileRemoteDataSource = fileRemoteDataSource, fileUpdateHolder = fileUpdateHolder) },
        ).flow

    // 이름을 읽은 뒤 나머지 정보를 읽지 못해도 실패에 이름을 실어, 호출자가 어느 파일이 실패했는지 알 수 있게 한다.
    override suspend fun readSource(uri: FileUri): FileUploadSource {
        val name = readSourceInfo(name = "") { fileLocalDataSource.name(uri = uri) }

        return readSourceInfo(name = name) {
            FileUploadSource(
                uri = uri,
                name = name,
                mimeType = fileLocalDataSource.mimeType(uri = uri).ifEmpty { UNKNOWN_MIME_TYPE },
                size = fileLocalDataSource.size(uri = uri),
            )
        }
    }

    private suspend fun <T> readSourceInfo(
        name: String,
        read: suspend () -> T,
    ): T =
        try {
            read()
        } catch (exception: CancellationException) {
            throw exception
        } catch (throwable: Throwable) {
            throw FileUnreadableException(name = name, cause = throwable)
        }

    override suspend fun create(
        source: FileUploadSource,
        title: String,
        description: String,
        accountId: Uuid,
        onSent: (sentBytes: Long) -> Unit,
    ): DiaryFile =
        try {
            fileRemoteDataSource
                .upload(
                    name = source.name,
                    title = title,
                    description = description,
                    mimeType = source.mimeType,
                    contentLength = source.size,
                    accountId = accountId,
                    openContent = { fileLocalDataSource.openSource(uri = source.uri) },
                    onSent = onSent,
                ).toDomain()
        } catch (exception: FileTooLargeRemoteException) {
            throw FileTooLargeException(message = exception.message, cause = exception)
        }

    override suspend fun addUploadSource(uri: FileUri) {
        fileLocalDataSource.retain(uri = uri)
    }

    override suspend fun removeUploadSource(uri: FileUri) {
        fileLocalDataSource.release(uri = uri)
    }

    override suspend fun deleteLeftoverUploadSources() {
        fileLocalDataSource.deleteLeftoverCopies()
    }

    override fun startContinuedUpload() {
        fileRemoteDataSource.restoreContinuedUpload()
    }

    override fun getContinuedUpload(): Flow<ContinuedFileUpload?> =
        fileRemoteDataSource
            .getContinuedUpload()
            .map { upload -> upload?.toDomain() }

    override fun getContinuedUploadResult(): Flow<ContinuedFileUploadResult> =
        fileRemoteDataSource
            .getContinuedUploadResult()
            .map { result -> result.toDomain() }

    override suspend fun deleteContinuedUpload(exceptAccountId: Uuid?) {
        fileRemoteDataSource.cancelContinuedUpload(exceptAccountId = exceptAccountId)
    }
}
