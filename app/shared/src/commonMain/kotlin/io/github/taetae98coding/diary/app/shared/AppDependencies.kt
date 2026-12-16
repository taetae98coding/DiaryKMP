package io.github.taetae98coding.diary.app.shared

import androidx.savedstate.serialization.SavedStateConfiguration
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import io.github.taetae98coding.diary.app.shared.navigation.AppDeepLink
import io.github.taetae98coding.diary.compose.map.DiaryMapContentOverride
import io.github.taetae98coding.diary.core.navigation.DeepLinkNavigation
import io.github.taetae98coding.diary.core.navigation.ScreenEntryInstaller
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Inject
@SingleIn(AppScope::class)
public class AppDependencies internal constructor(
    internal val appDeepLink: AppDeepLink,
    deepLinkNavigationSet: Set<DeepLinkNavigation>,
    entryInstallerSet: Set<ScreenEntryInstaller>,
    internal val mapContentOverride: DiaryMapContentOverride,
    internal val viewModelFactory: MetroViewModelFactory,
) {
    internal val deepLinkNavigationList: List<DeepLinkNavigation> = deepLinkNavigationSet.toList()
    internal val entryInstallerList: List<ScreenEntryInstaller> = entryInstallerSet.toList()
    internal val navKeySavedStateConfiguration: SavedStateConfiguration =
        SavedStateConfiguration {
            serializersModule =
                SerializersModule {
                    polymorphic(ScreenNavKey::class) {
                        entryInstallerList.forEach { installer -> with(installer) { registerNavKeys() } }
                    }
                }
        }
}
