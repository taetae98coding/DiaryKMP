package io.github.taetae98coding.diary

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.taetae98coding.diary.app.shared.App
import io.github.taetae98coding.diary.app.shared.initializer.StartupInitializer
import io.github.taetae98coding.diary.app.shared.web.saveWebLoginOnExit
import io.github.taetae98coding.diary.compose.core.interop.ProvideNativeViewInputOverlays
import kotlinx.coroutines.delay
import java.awt.Dimension
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.seconds

private const val WIDTH = 1080
private const val HEIGHT = 920
private const val MIN_WIDTH = 360
private const val MIN_HEIGHT = 784

// 앱 이름은 flavor에 따라 Gradle이 실행 인자로 전달한다.
private const val APP_NAME_PROPERTY = "io.github.taetae98coding.diary.appName"

// Compose 플러그인이 AOT 캐시를 만들려고 패키징 중에 앱을 학습 실행할 때 켜는 속성이다.
private const val AOT_TRAINING_RUN_PROPERTY = "compose.aot.training-run"

// 학습 실행은 시작 화면이 데이터를 불러와 그릴 때까지 쓰인 클래스만 캐시에 담는다.
private val AOT_TRAINING_RUN_DURATION = 10.seconds

internal fun main() {
    // 끄면 Compose 아래에 붙인 웹뷰 자리가 가려지거나 웹뷰 위의 다이얼로그·팝업이 보이지 않는다.
    System.setProperty("compose.interop.blending", "true")
    val graph = StartupInitializer.initialize(isDebug = true)

    application(exitProcessOnExit = false) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(width = WIDTH.dp, height = HEIGHT.dp)),
            title = requireNotNull(System.getProperty(APP_NAME_PROPERTY)) { "$APP_NAME_PROPERTY is missing" },
        ) {
            window.minimumSize = Dimension(MIN_WIDTH, MIN_HEIGHT)

            ProvideNativeViewInputOverlays {
                App(dependencies = graph.appDependencies)
            }
        }

        if (System.getProperty(AOT_TRAINING_RUN_PROPERTY).toBoolean()) {
            ExitAfterAotTrainingRunEffect()
        }
    }

    saveWebLoginOnExit(graph = graph)
    exitProcess(0)
}

// 학습 실행은 앱이 스스로 끝나야 캐시를 기록하고 패키징을 이어 간다.
@Composable
private fun ApplicationScope.ExitAfterAotTrainingRunEffect() {
    LaunchedEffect(Unit) {
        delay(AOT_TRAINING_RUN_DURATION)
        exitApplication()
    }
}
