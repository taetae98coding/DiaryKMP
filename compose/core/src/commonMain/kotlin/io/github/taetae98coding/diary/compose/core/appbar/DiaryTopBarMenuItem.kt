package io.github.taetae98coding.diary.compose.core.appbar

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
public data class DiaryTopBarMenuItem(
    val icon: ImageVector,
    val text: String,
    val onClick: () -> Unit,
    val key: String = icon.name,
    val isEnabled: Boolean = true,
    val isInProgress: Boolean = false,
    val isDestructive: Boolean = false,
)
