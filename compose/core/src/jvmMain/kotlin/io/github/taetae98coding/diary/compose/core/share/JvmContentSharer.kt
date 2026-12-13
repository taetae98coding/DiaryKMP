@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalPathApi::class)

package io.github.taetae98coding.diary.compose.core.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.awt.ComposeDialog
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.awt.LocalAwtWindow
import io.github.taetae98coding.diary.library.appkit.AppKitSharingItem
import io.github.taetae98coding.diary.library.appkit.AppKitSharingMenu
import io.github.taetae98coding.diary.library.appkit.AppKitSharingOutcome
import io.github.taetae98coding.diary.library.appkit.AppKitSharingServicePicker
import io.github.taetae98coding.diary.library.objc.AppKitRect
import io.github.taetae98coding.diary.library.objc.appKitFrame
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.awt.Window
import java.io.IOException
import java.nio.file.Path
import javax.swing.SwingUtilities
import kotlin.coroutines.resume
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeBytes

public class JvmContentSharerFactory(
    private val dispatcher: CoroutineDispatcher,
) : ContentSharerFactory {
    @Composable
    override fun rememberContentSharer(): ContentSharer {
        val window = LocalAwtWindow.current

        return remember(window) {
            JvmContentSharer(
                presenter = AppKitSharePresenter(window = window, menu = AppKitSharingServicePicker),
                shareDirectory = Path.of(System.getProperty(TEMPORARY_DIRECTORY_PROPERTY), APP_DIRECTORY_NAME, SHARE_DIRECTORY_NAME),
                dispatcher = dispatcher,
            )
        }
    }
}

// 공유 메뉴를 띄우고 사용자가 서비스를 고르거나 닫을 때까지 기다린다.
internal fun interface SharePresenter {
    suspend fun present(
        itemList: List<AppKitSharingItem>,
        subject: String,
    ): ShareResult
}

internal class JvmContentSharer(
    private val presenter: SharePresenter,
    private val shareDirectory: Path,
    private val dispatcher: CoroutineDispatcher,
) : ContentSharer {
    override suspend fun share(content: ShareContent): ShareResult =
        when (content) {
            is ShareContent.Text -> {
                presenter.present(itemList = listOf(AppKitSharingItem.Text(value = content.text)), subject = content.title)
            }

            is ShareContent.File -> {
                val file = write(content = content) ?: return ShareResult.FAILED
                val itemList = listOfNotNull(AppKitSharingItem.File(path = file.toString()), content.text.takeIf(String::isNotEmpty)?.let(AppKitSharingItem::Text))

                presenter.present(itemList = itemList, subject = content.title)
            }
        }

    private suspend fun write(content: ShareContent.File): Path? =
        withContext(dispatcher) {
            try {
                shareDirectory.deleteRecursively()
                shareDirectory.createDirectories()

                shareDirectory.resolve(content.fileName).apply { writeBytes(content.bytes) }
            } catch (_: IOException) {
                null
            }
        }
}

internal class AppKitSharePresenter(
    private val window: Window?,
    private val menu: AppKitSharingMenu,
) : SharePresenter {
    override suspend fun present(
        itemList: List<AppKitSharingItem>,
        subject: String,
    ): ShareResult {
        val nsWindowHandle = window?.nsWindowHandle()
        val rootPane = window?.let(SwingUtilities::getRootPane)

        return if (nsWindowHandle == null || rootPane == null) {
            ShareResult.FAILED
        } else {
            menu.awaitShare(
                nsWindowHandle = nsWindowHandle,
                anchor = topBarTrailingAnchor(width = rootPane.width, height = rootPane.height),
                itemList = itemList,
                subject = subject,
            )
        }
    }

    private fun Window.nsWindowHandle(): Long? =
        when (this) {
            is ComposeWindow -> windowHandle
            is ComposeDialog -> windowHandle
            else -> null
        }
}

// 메뉴가 알린 결과로 끝내고, 기다리는 동안 공유를 그만두면 메뉴를 닫는다.
internal suspend fun AppKitSharingMenu.awaitShare(
    nsWindowHandle: Long,
    anchor: AppKitRect,
    itemList: List<AppKitSharingItem>,
    subject: String,
): ShareResult =
    suspendCancellableCoroutine { continuation ->
        val session =
            show(nsWindowHandle = nsWindowHandle, anchor = anchor, itemList = itemList, subject = subject) { outcome ->
                if (continuation.isActive) {
                    continuation.resume(outcome.toShareResult())
                }
            }

        continuation.invokeOnCancellation { session.close() }
    }

private fun AppKitSharingOutcome.toShareResult(): ShareResult =
    when (this) {
        AppKitSharingOutcome.CHOSEN -> ShareResult.COMPLETED
        AppKitSharingOutcome.DISMISSED -> ShareResult.DISMISSED
        AppKitSharingOutcome.FAILED -> ShareResult.FAILED
    }

// 공유 버튼은 상단 바 끝 쪽에 있으므로 그 자리를 가리킨다. AWT 좌표는 point 단위라 dp 값을 그대로 쓴다.
private fun topBarTrailingAnchor(
    width: Int,
    height: Int,
) = appKitFrame(
    x = width - TOP_BAR_TRAILING_PADDING - TOP_BAR_BUTTON_SIZE,
    y = (TOP_BAR_HEIGHT - TOP_BAR_BUTTON_SIZE) / 2,
    width = TOP_BAR_BUTTON_SIZE,
    height = TOP_BAR_BUTTON_SIZE,
    contentHeight = height,
)

private const val TEMPORARY_DIRECTORY_PROPERTY = "java.io.tmpdir"

// App Store 밖 배포는 샌드박스가 없어 임시 폴더를 다른 앱과 함께 쓰므로, 앱 이름의 폴더 안에 둔다.
private const val APP_DIRECTORY_NAME = "io.github.taetae98coding.diary"
private const val SHARE_DIRECTORY_NAME = "share"

// Material 3 상단 바의 높이, 끝 쪽 여백, 아이콘 버튼 크기다.
private const val TOP_BAR_HEIGHT = 64
private const val TOP_BAR_TRAILING_PADDING = 4
private const val TOP_BAR_BUTTON_SIZE = 48
