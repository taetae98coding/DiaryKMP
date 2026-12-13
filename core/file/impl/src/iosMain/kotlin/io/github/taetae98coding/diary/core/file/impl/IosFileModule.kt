package io.github.taetae98coding.diary.core.file.impl

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import io.github.taetae98coding.diary.core.file.impl.di.AppFileDirectory
import io.github.taetae98coding.diary.core.file.impl.di.FileDownloadTemporaryDirectory
import io.github.taetae98coding.diary.library.applicationsupport.applicationSupportDirectoryPath
import platform.Foundation.NSTemporaryDirectory

@BindingContainer
@ContributesTo(AppScope::class)
public object IosFileModule {
    @Provides
    @AppFileDirectory
    internal fun providesAppFileDirectory(): String = applicationSupportDirectoryPath()

    @Provides
    @FileDownloadTemporaryDirectory
    internal fun providesFileDownloadTemporaryDirectory(): String = "${NSTemporaryDirectory().trimEnd('/')}/$DOWNLOAD_TEMPORARY_DIRECTORY_NAME"
}

private const val DOWNLOAD_TEMPORARY_DIRECTORY_NAME = "DownloadTemporary"
