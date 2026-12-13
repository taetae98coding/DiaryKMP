package io.github.taetae98coding.diary.domain.file.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.domain.file.repository.FileDetailRepository

@Inject
public class SaveDownloadedFileUseCase internal constructor(
    private val fileDetailRepository: FileDetailRepository,
) : UseCase<SaveDownloadedFileUseCase.Parameter, Unit>() {
    override suspend fun execute(parameter: Parameter) {
        fileDetailRepository.upsertDownloaded(file = parameter.file, destination = parameter.destination)
    }

    public data class Parameter(
        val file: DownloadedFile,
        val destination: String,
    )
}
