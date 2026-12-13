package io.github.taetae98coding.diary.core.datastore.api.setting.datasource

public interface LegacyFileDownloadSettingLocalDataSource {
    // 이전 버전이 기기에 남긴 다운로드 위치 설정을 지운다. 남은 설정이 없으면 아무 일도 하지 않는다.
    public suspend fun delete()
}
