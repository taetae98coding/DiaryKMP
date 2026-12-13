package io.github.taetae98coding.diary.core.file.impl

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import io.github.taetae98coding.diary.core.file.impl.di.AppFileDirectory
import io.github.taetae98coding.diary.core.file.impl.di.AppFileDirectoryName
import io.github.taetae98coding.diary.core.file.impl.di.FileDownloadTemporaryDirectory
import io.github.taetae98coding.diary.library.applicationsupport.applicationSupportDirectory
import io.github.taetae98coding.diary.library.applicationsupport.userHomeDirectory
import java.nio.file.Path

@BindingContainer
@ContributesTo(AppScope::class)
public object JvmFileModule {
    @Provides
    @AppFileDirectory
    internal fun providesAppFileDirectory(
        @AppFileDirectoryName
        directoryName: String,
    ): String =
        resolveAppFileDirectory(userHome = userHomeDirectory(), directoryName = directoryName)
            .toAbsolutePath()
            .toString()

    @Provides
    @FileDownloadTemporaryDirectory
    internal fun providesFileDownloadTemporaryDirectory(
        @AppFileDirectory
        appFileDirectory: String,
    ): String = resolveFileDownloadTemporaryDirectory(appFileDirectory = Path.of(appFileDirectory)).toString()
}

internal fun resolveAppFileDirectory(
    userHome: Path,
    directoryName: String,
): Path = applicationSupportDirectory(directoryName = directoryName, userHome = userHome)

internal fun resolveFileDownloadTemporaryDirectory(appFileDirectory: Path): Path = appFileDirectory.resolve(DOWNLOAD_TEMPORARY_DIRECTORY_NAME)

private const val DOWNLOAD_TEMPORARY_DIRECTORY_NAME = "DownloadTemporary"
