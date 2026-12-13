package io.github.taetae98coding.diary.domain.file.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.file.DiaryFile
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.account.usecase.requireAccount
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.domain.file.repository.FileDetailRepository
import io.github.taetae98coding.diary.domain.file.toDownloadFileName

@Inject
public class DownloadFileUseCase internal constructor(
    private val getAccountUseCase: GetAccountUseCase,
    private val fileDetailRepository: FileDetailRepository,
) : UseCase<DiaryFile, DownloadedFile>() {
    override suspend fun execute(parameter: DiaryFile): DownloadedFile {
        check(getAccountUseCase.requireAccount() is Account.User) { "Only a signed-in account can download a file." }

        return fileDetailRepository.download(id = parameter.id, name = parameter.name.toDownloadFileName())
    }
}
