package io.github.taetae98coding.diary.work.fileupload.continued

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.domain.file.repository.FileRepository
import io.github.taetae98coding.diary.work.fileupload.di.FileUploadScope
import io.github.taetae98coding.diary.work.fileupload.report.FileUploadResultReporter
import io.github.taetae98coding.diary.work.fileupload.report.toFileUploadResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Inject
internal class ContinuedFileUploadReceiver(
    private val fileRepository: FileRepository,
    private val fileUploadResultReporter: FileUploadResultReporter,
    @param:FileUploadScope private val scope: CoroutineScope,
) {
    // 파일을 고르기 전인 앱 시작 시점에 부르므로, 이때 남아 있는 사본은 앞선 실행이 둔 것이다.
    fun start() {
        fileRepository.startContinuedUpload()
        scope.launch { fileRepository.deleteLeftoverUploadSources() }
        scope.launch {
            fileRepository.getContinuedUploadResult().collect { result -> fileUploadResultReporter.report(result = result.toFileUploadResult()) }
        }
    }
}
