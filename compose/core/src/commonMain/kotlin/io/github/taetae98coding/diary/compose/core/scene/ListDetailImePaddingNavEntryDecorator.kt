@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.compose.core.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntryDecorator

/**
 * 함께 표시하는지에 따라 `Box`를 넣고 빼면 창 너비가 바뀔 때 entry의 composition이 새로 만들어져 `remember` 상태를 잃는다. `Box`는 항상 두고 modifier만 바꾼다.
 */
public class ListDetailImePaddingNavEntryDecorator<T : Any> :
    NavEntryDecorator<T>(
        decorate = { entry ->
            val isListDetailVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List) && isPaneVisible(role = ListDetailPaneScaffoldRole.Detail)

            Box(
                modifier = if (isListDetailVisible) Modifier.windowInsetsPadding(WindowInsets.ime) else Modifier,
                propagateMinConstraints = true,
            ) {
                entry.Content()
            }
        },
    )

@Composable
public fun <T : Any> rememberListDetailImePaddingNavEntryDecorator(): ListDetailImePaddingNavEntryDecorator<T> = remember { ListDetailImePaddingNavEntryDecorator() }
