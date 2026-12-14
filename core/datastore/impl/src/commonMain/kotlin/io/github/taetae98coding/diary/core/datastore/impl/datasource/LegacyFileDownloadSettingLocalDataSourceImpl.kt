package io.github.taetae98coding.diary.core.datastore.impl.datasource

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.datastore.api.setting.datasource.LegacyFileDownloadSettingLocalDataSource
import io.github.taetae98coding.diary.core.datastore.impl.DataStoreModule
import io.github.taetae98coding.diary.core.datastore.impl.SettingPathResolver
import io.github.taetae98coding.diary.core.datastore.impl.di.DiarySettingDispatcher
import io.github.taetae98coding.diary.core.datastore.impl.systemFileSystem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath

@Inject
@ContributesBinding(AppScope::class)
internal class LegacyFileDownloadSettingLocalDataSourceImpl(
    private val pathResolver: SettingPathResolver,
    @DiarySettingDispatcher
    private val dispatcher: CoroutineDispatcher,
) : LegacyFileDownloadSettingLocalDataSource {
    override suspend fun delete() {
        withContext(dispatcher) {
            systemFileSystem().delete(pathResolver.resolve(DataStoreModule.FILE_DOWNLOAD_SETTING_NAME).toPath(), mustExist = false)
        }
    }
}
