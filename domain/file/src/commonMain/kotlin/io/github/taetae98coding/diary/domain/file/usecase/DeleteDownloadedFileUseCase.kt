package io.github.taetae98coding.diary.domain.file.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.domain.file.repository.FileDetailRepository

@Inject
public class DeleteDownloadedFileUseCase internal constructor(
    private val fileDetailRepository: FileDetailRepository,
) : UseCase<DownloadedFile, Unit>() {
    override suspend fun execute(parameter: DownloadedFile) {
        fileDetailRepository.deleteDownloaded(file = parameter)
    }
}
