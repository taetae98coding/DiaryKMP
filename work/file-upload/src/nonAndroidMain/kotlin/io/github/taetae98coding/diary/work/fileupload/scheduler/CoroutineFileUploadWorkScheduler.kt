package io.github.taetae98coding.diary.work.fileupload.scheduler

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.taetae98coding.diary.core.model.file.FileUploadState
import io.github.taetae98coding.diary.core.model.file.FileUri
import io.github.taetae98coding.diary.domain.file.repository.FileRepository
import io.github.taetae98coding.diary.work.fileupload.di.FileUploadScope
import io.github.taetae98coding.diary.work.fileupload.work.FileUploadRequest
import io.github.taetae98coding.diary.work.fileupload.work.FileUploadWork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class CoroutineFileUploadWorkScheduler(
    private val fileUploadWork: FileUploadWork,
    private val fileRepository: FileRepository,
    @param:FileUploadScope private val scope: CoroutineScope,
) : FileUploadWorkScheduler {
    private val requestedState = MutableStateFlow<FileUploadState>(FileUploadState.Idle)

    private val continuedState: Flow<FileUploadState.Uploading?> =
        fileRepository
            .getContinuedUpload()
            .map { upload -> upload?.toFileUploadState() }

    override val state: Flow<FileUploadState> =
        combine(requestedState, continuedState) { requested, continued ->
            if (requested is FileUploadState.Uploading) requested else continued ?: FileUploadState.Idle
        }

    private var job: Job? = null
    private var request: FileUploadRequest? = null
    private var generation: Int = 0

    override suspend fun isUploading(): Boolean = job?.isActive == true || continuedState.first() != null

    override suspend fun upload(request: FileUploadRequest) {
        if (isUploading()) return

        val currentGeneration = ++generation

        requestedState.value = FileUploadState.Uploading(percent = null)
        this.request = request
        job =
            scope.launch {
                try {
                    fileUploadWork.doWork(request = request) { step -> requestedState.value = step.toFileUploadState() }
                } finally {
                    if (currentGeneration == generation) {
                        requestedState.value = FileUploadState.Idle
                    }
                }
            }
    }

    override suspend fun cancel(exceptAccountId: Uuid?): List<FileUri> {
        val activeRequest =
            request
                .takeIf { job?.isActive == true }
                ?.takeUnless { request -> request.accountId == exceptAccountId }
                ?: return emptyList()

        job?.cancel()

        return listOf(activeRequest.content.uri)
    }
}
