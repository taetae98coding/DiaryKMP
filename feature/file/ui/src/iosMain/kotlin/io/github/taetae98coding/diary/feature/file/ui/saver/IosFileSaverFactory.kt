package io.github.taetae98coding.diary.feature.file.ui.saver

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.uikit.LocalUIViewController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.darwin.NSObject

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<FileSaverFactory>())
internal class IosFileSaverFactory : FileSaverFactory {
    @Composable
    override fun rememberFileSaver(onResult: (FileSaveResult) -> Unit): FileSaver {
        val viewController = LocalUIViewController.current
        val latestOnResult by rememberUpdatedState(onResult)

        return remember(viewController) { IosFileSaver(viewController = viewController, onResult = { result -> latestOnResult(result) }) }
    }
}

private class IosFileSaver(
    private val viewController: UIViewController,
    onResult: (FileSaveResult) -> Unit,
) : FileSaver {
    // UIDocumentPickerViewController가 delegate를 약한 참조로 잡으므로 saver가 대신 붙들고 있는다.
    private val delegate = SaveDelegate(onResult = onResult)

    // 내보내기 창은 고른 곳에 시스템이 직접 사본을 만든다.
    override fun save(file: DownloadedFile) {
        delegate.file = file
        val pickerViewController = UIDocumentPickerViewController(forExportingURLs = listOf(NSURL.fileURLWithPath(file.path)), asCopy = true)
        pickerViewController.delegate = delegate

        viewController.presentViewController(pickerViewController, animated = true, completion = null)
    }

    private class SaveDelegate(
        private val onResult: (FileSaveResult) -> Unit,
    ) : NSObject(),
        UIDocumentPickerDelegateProtocol {
        var file: DownloadedFile? = null

        override fun documentPicker(
            controller: UIDocumentPickerViewController,
            didPickDocumentsAtURLs: List<*>,
        ) {
            file?.let { saved -> onResult(FileSaveResult.Saved(file = saved)) }
            file = null
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            file?.let { cancelled -> onResult(FileSaveResult.Cancelled(file = cancelled)) }
            file = null
        }
    }
}
