@file:OptIn(ExperimentalForeignApi::class)

package io.github.taetae98coding.diary.feature.account.ui.photo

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
import io.github.taetae98coding.diary.core.model.file.FileUri
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private const val IMAGE_TYPE_IDENTIFIER = "public.image"

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<PhotoPickerFactory>())
internal class IosPhotoPickerFactory : PhotoPickerFactory {
    @Composable
    override fun rememberPhotoPicker(onPick: (PhotoPickResult) -> Unit): PhotoPicker {
        val viewController = LocalUIViewController.current
        val latestOnPick by rememberUpdatedState(onPick)

        return remember(viewController) { IosPhotoPicker(viewController = viewController, onPick = { result -> latestOnPick(result) }) }
    }
}

private class IosPhotoPicker(
    private val viewController: UIViewController,
    onPick: (PhotoPickResult) -> Unit,
) : PhotoPicker {
    // PHPickerViewController가 delegate를 약한 참조로 잡으므로 picker가 대신 붙들고 있는다.
    private val delegate = PickResultDelegate(onPick = onPick)

    override fun open() {
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter()

        val pickerViewController = PHPickerViewController(configuration = configuration)
        pickerViewController.delegate = delegate

        viewController.presentViewController(pickerViewController, animated = true, completion = null)
    }

    private class PickResultDelegate(
        private val onPick: (PhotoPickResult) -> Unit,
    ) : NSObject(),
        PHPickerViewControllerDelegateProtocol {
        override fun picker(
            picker: PHPickerViewController,
            didFinishPicking: List<*>,
        ) {
            picker.dismissViewControllerAnimated(flag = true, completion = null)

            // 고른 사진이 없으면 사용자가 고르지 않고 닫은 것이다.
            val itemProvider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider ?: return

            itemProvider.loadFileRepresentationForTypeIdentifier(IMAGE_TYPE_IDENTIFIER) { url, _ ->
                // 시스템이 준 위치는 이 블록이 끝나면 사라지므로 앱 임시 디렉터리로 복사한 위치를 넘긴다.
                val result = url?.copyToTemporary()?.let { uri -> PhotoPickResult.Picked(uri = uri) } ?: PhotoPickResult.Unreadable

                // 이 블록은 시스템의 작업 스레드에서 불리므로 화면 상태는 메인 큐에서 바꾼다.
                dispatch_async(dispatch_get_main_queue()) { onPick(result) }
            }
        }
    }
}

// 사진 내용은 뒤에서 변환기가 위치로 직접 읽으므로, 여기서는 메모리에 올리지 않고 파일 시스템에 복사만 맡긴다.
private fun NSURL.copyToTemporary(): FileUri? {
    val extension = pathExtension.orEmpty()
    val name = if (extension.isEmpty()) NSUUID().UUIDString else "${NSUUID().UUIDString}.$extension"
    val destination = NSURL.fileURLWithPath(NSTemporaryDirectory() + name)

    return if (NSFileManager.defaultManager.copyItemAtURL(this, destination, null)) {
        destination.absoluteString?.let { absoluteString -> FileUri(absoluteString) }
    } else {
        null
    }
}
