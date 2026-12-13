package io.github.taetae98coding.diary.domain.file.repository

import io.github.taetae98coding.diary.core.model.file.DiaryFile
import io.github.taetae98coding.diary.core.model.file.DiaryFileDetail
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import kotlinx.coroutines.flow.Flow
import kotlin.uuid.Uuid

public interface FileDetailRepository {
    public fun getUpdated(): Flow<Map<Uuid, DiaryFile>>

    public suspend fun fetch(id: Uuid): DiaryFile

    public suspend fun updateDetail(
        id: Uuid,
        detail: DiaryFileDetail,
    ): DiaryFile

    public suspend fun download(
        id: Uuid,
        name: String,
    ): DownloadedFile

    public suspend fun upsertDownloaded(
        file: DownloadedFile,
        destination: String,
    )

    public suspend fun deleteDownloaded(file: DownloadedFile)
}
