package io.github.taetae98coding.diary.core.file.impl.datasource

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.io.RawSink
import kotlinx.io.asSink
import java.io.FileNotFoundException

// 저장 창은 고른 곳을 문서 주소로 돌려주고, 그 주소에 쓰는 허락도 함께 준다.
@Inject
@ContributesBinding(AppScope::class)
internal class AndroidDownloadDestination(
    private val context: Context,
) : DownloadDestination {
    override fun openSink(destination: String): RawSink =
        context.contentResolver.openOutputStream(Uri.parse(destination), "wt")?.asSink()
            ?: throw FileNotFoundException("Destination cannot be opened. uri=$destination")

    // 저장 창이 만든 문서라 지울 수 있다. 지우지 못하면 false를 돌려주거나 FileNotFoundException을 던진다.
    override fun delete(destination: String) {
        val _ = DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(destination))
    }
}
