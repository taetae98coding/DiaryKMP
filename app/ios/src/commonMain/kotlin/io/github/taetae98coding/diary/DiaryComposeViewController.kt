package io.github.taetae98coding.diary

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.window.ComposeUIViewController
import io.github.taetae98coding.diary.app.shared.App
import io.github.taetae98coding.diary.app.shared.scaffold.AppTabBarController
import io.github.taetae98coding.diary.compose.core.ProvideUiKitComponentOverrides
import io.github.taetae98coding.diary.compose.qr.scan.LocalUiKitQrScanner
import platform.UIKit.UIViewController

@Suppress("FunctionName")
public fun DiaryComposeViewController(
    topBarRenderer: DiaryTopBarRenderer,
    floatingActionButtonRenderer: DiaryFloatingActionButtonRenderer,
    qrScanner: DiaryQrScanner,
): UIViewController {
    val uiKitTopBarRenderer = DiaryTopBarRendererAdapter(renderer = topBarRenderer)
    val uiKitFloatingActionButtonRenderer = DiaryFloatingActionButtonRendererAdapter(renderer = floatingActionButtonRenderer)
    val uiKitQrScanner = DiaryQrScannerAdapter(scanner = qrScanner)

    return AppTabBarController(
        content =
            ComposeUIViewController {
                ProvideUiKitComponentOverrides(
                    topBarRenderer = uiKitTopBarRenderer,
                    floatingActionButtonRenderer = uiKitFloatingActionButtonRenderer,
                ) {
                    CompositionLocalProvider(LocalUiKitQrScanner provides uiKitQrScanner) {
                        App(dependencies = DiaryStartupInitializer.startedGraph().appDependencies)
                    }
                }
            },
    )
}
