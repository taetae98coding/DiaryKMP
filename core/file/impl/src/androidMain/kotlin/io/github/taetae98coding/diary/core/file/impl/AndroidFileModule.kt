package io.github.taetae98coding.diary.core.file.impl

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import io.github.taetae98coding.diary.core.file.impl.di.AppFileDirectory
import io.github.taetae98coding.diary.core.file.impl.di.FileDownloadTemporaryDirectory
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
public object AndroidFileModule {
    @Provides
    @AppFileDirectory
    internal fun providesAppFileDirectory(context: Context): String = context.filesDir.absolutePath

    @Provides
    @FileDownloadTemporaryDirectory
    internal fun providesFileDownloadTemporaryDirectory(context: Context): String = File(context.cacheDir, DOWNLOAD_TEMPORARY_DIRECTORY_NAME).absolutePath
}

private const val DOWNLOAD_TEMPORARY_DIRECTORY_NAME = "DownloadTemporary"
