package io.github.taetae98coding.diary.app.shared.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

@Composable
internal fun RestoreWebLoginEffect(restore: () -> Unit) {
    SideEffect(Unit) { restore() }
}
