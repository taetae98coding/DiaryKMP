package io.github.taetae98coding.diary.feature.file.ui

import androidx.navigation3.runtime.EntryProviderScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.core.navigation.ScreenEntryInstaller
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.core.navigation.ScreenNavigator
import io.github.taetae98coding.diary.feature.file.api.fileNavKeys
import io.github.taetae98coding.diary.feature.file.ui.picker.FilePickerFactory
import io.github.taetae98coding.diary.feature.file.ui.saver.FileSaverFactory
import kotlinx.serialization.modules.PolymorphicModuleBuilder

@Inject
@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class, binding = binding<ScreenEntryInstaller>())
internal class FileEntryInstaller(
    private val filePickerFactory: FilePickerFactory,
    private val fileSaverFactory: FileSaverFactory,
) : ScreenEntryInstaller {
    override fun EntryProviderScope<ScreenNavKey>.install(navigator: ScreenNavigator) {
        fileEntry(backStack = navigator.backStack, filePickerFactory = filePickerFactory, fileSaverFactory = fileSaverFactory)
    }

    override fun PolymorphicModuleBuilder<ScreenNavKey>.registerNavKeys() {
        fileNavKeys()
    }
}
