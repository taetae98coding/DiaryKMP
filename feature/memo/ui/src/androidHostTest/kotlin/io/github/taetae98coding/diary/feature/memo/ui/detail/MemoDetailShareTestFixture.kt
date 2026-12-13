package io.github.taetae98coding.diary.feature.memo.ui.detail

import androidx.compose.runtime.Composable
import io.github.taetae98coding.diary.compose.core.share.ContentSharer
import io.github.taetae98coding.diary.compose.core.share.ContentSharerFactory
import io.github.taetae98coding.diary.compose.core.share.ShareResult
import io.mockk.coEvery
import io.mockk.mockk

internal fun screenTestContentSharer(result: ShareResult = ShareResult.COMPLETED): ContentSharer {
    val sharer = mockk<ContentSharer>()
    coEvery { sharer.share(content = any()) } returns result
    return sharer
}

internal fun screenTestContentSharerFactory(sharer: ContentSharer = screenTestContentSharer()): ContentSharerFactory =
    object : ContentSharerFactory {
        @Composable
        override fun rememberContentSharer(): ContentSharer = sharer
    }
