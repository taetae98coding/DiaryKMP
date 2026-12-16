@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.app.shared.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.entryProvider
import androidx.savedstate.serialization.SavedStateConfiguration
import dev.zacsweers.metro.createGraph
import io.github.taetae98coding.diary.app.shared.AppDependencies
import io.github.taetae98coding.diary.app.shared.di.JvmAppGraph
import io.github.taetae98coding.diary.core.navigation.ScreenEntryInstaller
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.core.navigation.ScreenNavigator

private val appDependencies: AppDependencies by lazy {
    createGraph<JvmAppGraph>().appDependencies
}

internal val appEntryInstallerList: List<ScreenEntryInstaller> by lazy {
    appDependencies.entryInstallerList
}

internal val appNavKeySavedStateConfiguration: SavedStateConfiguration by lazy {
    appDependencies.navKeySavedStateConfiguration
}

internal fun ScreenNavigator.detailPaneMetadataKeysOf(key: ScreenNavKey): Set<String> {
    val provider =
        entryProvider<ScreenNavKey> {
            appEntryInstallerList.forEach { installer -> with(installer) { install(navigator = this@detailPaneMetadataKeysOf) } }
        }

    return provider(key).metadata.keys intersect ListDetailSceneStrategy.detailPane().keys
}
