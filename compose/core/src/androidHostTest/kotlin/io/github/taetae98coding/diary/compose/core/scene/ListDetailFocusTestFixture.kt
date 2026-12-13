@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.compose.core.scene

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.taetae98coding.diary.compose.core.shortcut.addShortcut
import io.github.taetae98coding.diary.compose.core.shortcut.isAddShortcut
import io.github.taetae98coding.diary.compose.core.shortcut.keyShortcut
import io.github.taetae98coding.diary.compose.theme.DiaryTheme

internal const val LIST_ITEM_TAG = "ListItem"
internal const val DETAIL_ITEM_TAG = "DetailItem"
internal const val DETAIL_INPUT_TAG = "DetailInput"
internal const val PLACEHOLDER_INPUT_TAG = "PlaceholderInput"

// 단축키는 초점이 있는 요소와 그 조상만 받으므로, 화면을 누르지 않은 채 목록의 단축키가 동작하면 목록이 초점을 받은 것이다.
internal class ListDetailFocusTestHost(
    private val composeRule: ComposeContentTestRule,
) {
    val backStack: SnapshotStateList<Any> = mutableStateListOf(ListKey)
    var listAddCount = 0
        private set
    var detailAddCount = 0
        private set

    @Composable
    fun FocusNavDisplay() {
        val holder = rememberListDetailPlaceholderStateHolder()

        CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
            DiaryTheme {
                NavDisplay(
                    backStack = backStack,
                    sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberListDetailPlaceholderNavEntryDecorator(holder),
                            rememberListDetailFocusNavEntryDecorator(holder),
                        ),
                    entryProvider =
                        entryProvider {
                            entry<ListKey>(
                                clazzContentKey = { LIST_CONTENT_KEY },
                                metadata =
                                    ListDetailSceneStrategy.listPane(
                                        sceneKey = ListKey,
                                        detailPlaceholder = {
                                            ListDetailPlaceholderStateProvider(listContentKey = LIST_CONTENT_KEY) {
                                                BasicTextField(state = rememberTextFieldState(), modifier = Modifier.testTag(PLACEHOLDER_INPUT_TAG))
                                            }
                                        },
                                    ),
                            ) { ListContent() }
                            entry<PlainDetailKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = ListKey)) { Text(text = PLAIN_DETAIL_CONTENT) }
                            entry<InputDetailKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = ListKey)) {
                                BasicTextField(state = rememberTextFieldState(), modifier = Modifier.testTag(DETAIL_INPUT_TAG))
                            }
                            entry<ShortcutDetailKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = ListKey)) { ShortcutDetailContent() }
                            entry<OtherShortcutDetailKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = ListKey)) { ShortcutDetailContent() }
                        },
                )
            }
        }
    }

    fun performAddShortcut() {
        composeRule.onRoot().performKeyInput {
            keyDown(Key.MetaLeft)
            keyDown(Key.A)
            keyUp(Key.A)
            keyUp(Key.MetaLeft)
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun ListContent() {
        Box(modifier = Modifier.fillMaxSize().addShortcut { listAddCount++ }) {
            Column {
                Text(text = LIST_CONTENT)
                Box(
                    modifier =
                        Modifier
                            .size(10.dp)
                            .testTag(LIST_ITEM_TAG)
                            .focusable(),
                )
            }
        }
    }

    @Composable
    private fun ShortcutDetailContent() {
        Box(
            modifier =
                Modifier.fillMaxSize().keyShortcut { keyEvent ->
                    if (keyEvent.isAddShortcut()) {
                        detailAddCount++
                        true
                    } else {
                        false
                    }
                },
        ) {
            Column {
                Text(text = SHORTCUT_DETAIL_CONTENT)
                Box(
                    modifier =
                        Modifier
                            .size(10.dp)
                            .testTag(DETAIL_ITEM_TAG)
                            .focusable(),
                )
            }
        }
    }

    private companion object {
        const val LIST_CONTENT_KEY = "ListKey"
        const val LIST_CONTENT = "ListContent"
        const val PLAIN_DETAIL_CONTENT = "PlainDetailContent"
        const val SHORTCUT_DETAIL_CONTENT = "ShortcutDetailContent"
    }
}

internal data object ListKey

internal data object PlainDetailKey

internal data object InputDetailKey

internal data object ShortcutDetailKey

internal data object OtherShortcutDetailKey
