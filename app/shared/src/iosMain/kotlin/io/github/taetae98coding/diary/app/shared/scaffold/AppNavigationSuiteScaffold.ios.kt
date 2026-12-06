package io.github.taetae98coding.diary.app.shared.scaffold

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.uikit.LocalUIViewController
import io.github.taetae98coding.diary.app.shared.AppState
import io.github.taetae98coding.diary.app.shared.navigation.topLevelNavigationList
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import platform.UIKit.UIColor
import platform.UIKit.tabBarController

@Composable
internal actual fun AppNavigationSuiteScaffold(
    appState: AppState,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    // 다른 플랫폼의 NavigationSuiteScaffold처럼 앱 배경을 칠해, 화면이 가로 시스템 영역을 피해 비운 자리(탭 사이드바 뒤)도 같은 배경이 되게 한다.
    Box(modifier = modifier.background(DiaryTheme.colorScheme.background)) {
        content()
    }

    val tabBarController = LocalUIViewController.current.tabBarController as? TopLevelTabBarController

    if (tabBarController != null) {
        TopLevelTabBarEffect(
            appState = appState,
            tabBarController = tabBarController,
        )
    }
}

@Composable
private fun TopLevelTabBarEffect(
    appState: AppState,
    tabBarController: TopLevelTabBarController,
) {
    val titleList = topLevelNavigationList.map { topLevelNavigation -> topLevelNavigation.label() }
    val imageList = topLevelNavigationList.map { topLevelNavigation -> rememberTopLevelTabBarImage(topLevelNavigation) }
    val tintColor = DiaryTheme.colorScheme.primary
    val currentTopLevelNavigation = appState.currentTopLevelNavigation
    val isNavigationVisible = appState.isNavigationVisible
    val navigateTo by rememberUpdatedState(appState::navigateTo)

    DisposableEffect(tabBarController) {
        tabBarController.onSelect = { topLevelNavigation -> navigateTo(topLevelNavigation) }

        onDispose { tabBarController.onSelect = null }
    }

    SideEffect(tabBarController, titleList, imageList) {
        tabBarController.updateTabs(titleList = titleList, imageList = imageList)
    }

    SideEffect(tabBarController, tintColor) {
        tabBarController.view.tintColor = tintColor.toUIColor()
    }

    SideEffect(tabBarController, currentTopLevelNavigation) {
        currentTopLevelNavigation?.let(tabBarController::select)
    }

    SideEffect(tabBarController, isNavigationVisible) {
        tabBarController.setTabBarHidden(!isNavigationVisible, animated = true)
    }
}

private fun Color.toUIColor(): UIColor =
    UIColor(
        red = red.toDouble(),
        green = green.toDouble(),
        blue = blue.toDouble(),
        alpha = alpha.toDouble(),
    )
