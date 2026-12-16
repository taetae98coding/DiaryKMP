package io.github.taetae98coding.diary.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import kotlinx.serialization.modules.PolymorphicModuleBuilder

public interface ScreenEntryInstaller {
    public fun EntryProviderScope<ScreenNavKey>.install(navigator: ScreenNavigator)

    public fun PolymorphicModuleBuilder<ScreenNavKey>.registerNavKeys()
}
