package io.github.taetae98coding.diary.app.shared.scaffold

import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import io.github.taetae98coding.diary.app.shared.AppState
import io.github.taetae98coding.diary.app.shared.navigation.TopLevelNavigation
import io.github.taetae98coding.diary.app.shared.navigation.TopLevelReselectEvent
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ScreenPreview

@Composable
internal fun AppScaffold(
    appState: AppState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    NavigationVisibleEffect(
        appState = appState,
    )

    AppNavigationSuiteScaffold(
        appState = appState,
        modifier = modifier.navigationShortcut(appState),
        content = content,
    )
}

@ScreenPreview
@Composable
private fun AppScaffoldPreview() {
    val scaffoldState = rememberNavigationSuiteScaffoldState()
    val appState =
        remember(scaffoldState) {
            AppState(
                backStack = NavBackStack(TopLevelNavigation.DEFAULT.key),
                scaffoldState = scaffoldState,
                reselectEvent = TopLevelReselectEvent(),
                paneScaffoldDirectiveProvider = { PaneScaffoldDirective.Default },
            )
        }

    DiaryTheme {
        AppScaffold(
            appState = appState,
            content = { Text(text = "본문") },
        )
    }
}
