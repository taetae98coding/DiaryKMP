package io.github.taetae98coding.diary.work.fileupload.scheduler

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.work.fileupload.continued.ContinuedFileUploadReceiver

// 시스템이 앞선 실행의 전송 이벤트를 넘기려고 앱을 깨우면, 앱이 실행을 마치기 전에 같은 식별자의 전송 세션이 있어야 이벤트를 받는다.
// 그래서 화면을 만들기 전 앱 시작 시점에 한 번 호출해 이어지는 올리기를 받기 시작한다.
public class FileUploadWorkInitializer
    @Inject
    internal constructor(
        private val continuedFileUploadReceiver: ContinuedFileUploadReceiver,
    ) {
        public fun initialize() {
            continuedFileUploadReceiver.start()
        }
    }
