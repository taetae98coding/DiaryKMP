package io.github.taetae98coding.diary.core.file.api.datasource

import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import kotlinx.io.RawSink

public interface FileDownloadLocalDataSource {
    // 받은 내용을 앱 임시 공간의 새 파일에 name 그대로 써서 돌려준다. 끝까지 쓰지 못하면 만든 파일을 지운다.
    public suspend fun saveTemporary(
        name: String,
        write: suspend (RawSink) -> Unit,
    ): DownloadedFile

    // 사용자가 저장 창에서 고른 곳에 임시 파일의 내용을 쓴다. destination은 저장 창이 돌려준 위치다. 쓰기 시작한 뒤 실패하면 쓰다 만 파일을 지운다.
    public suspend fun copyTemporary(
        file: DownloadedFile,
        destination: String,
    )

    public suspend fun deleteTemporary(file: DownloadedFile)

    // 앞선 실행이 남긴 임시 파일과, 이전 버전이 다운로드 위치로 받아 둔 폴더 허락을 정리한다.
    public suspend fun clearLeftovers()
}
