@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.taetae98coding.diary.compose.core.appbar

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewParameter
import io.github.taetae98coding.diary.compose.core.animation.DiaryCrossfade
import io.github.taetae98coding.diary.compose.icon.Delete
import io.github.taetae98coding.diary.compose.icon.DiaryIcons
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.BooleanPreviewParameter
import io.github.taetae98coding.diary.compose.theme.preview.ComponentPreview

@Composable
internal fun MaterialTopBarActionIcon(
    icon: ImageVector,
    actionKey: String,
    isInProgress: Boolean,
) {
    key(actionKey) {
        // 진행 표시와 상태별 아이콘이 같은 자리에서 서로를 대체하므로 전환 대상을 하나로 묶어 한 번만 교차 전환한다.
        DiaryCrossfade(targetState = MaterialTopBarActionIconContent(icon = icon, isInProgress = isInProgress)) { content ->
            if (content.isInProgress) {
                CircularWavyProgressIndicator(modifier = Modifier.size(DiaryTheme.dimens.inProgressIndicatorSize))
            } else {
                Icon(imageVector = content.icon, contentDescription = null)
            }
        }
    }
}

private data class MaterialTopBarActionIconContent(
    val icon: ImageVector,
    val isInProgress: Boolean,
)

@ComponentPreview
@Composable
private fun MaterialTopBarActionIconPreview(
    @PreviewParameter(BooleanPreviewParameter::class) isInProgress: Boolean,
) {
    DiaryTheme {
        MaterialTopBarActionIcon(icon = DiaryIcons.Delete, actionKey = DiaryIcons.Delete.name, isInProgress = isInProgress)
    }
}
