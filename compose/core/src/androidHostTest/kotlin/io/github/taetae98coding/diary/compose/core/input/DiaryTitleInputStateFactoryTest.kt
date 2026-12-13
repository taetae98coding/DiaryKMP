package io.github.taetae98coding.diary.compose.core.input

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DiaryTitleInputStateFactoryTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `rememberDiaryTitleInputState는 초기 텍스트로 상태를 만든다`() {
        lateinit var state: DiaryTitleInputState
        composeRule.setContent {
            state = rememberDiaryTitleInputState(initialText = INITIAL_TEXT)
        }

        composeRule.runOnIdle {
            state.text.toString() shouldBe INITIAL_TEXT
        }
    }

    @Test
    fun `requestFocus를 호출하면 제목 입력 칸에 초점이 맞춰진다`() {
        lateinit var state: DiaryTitleInputState
        composeRule.setContent {
            DiaryTheme {
                state = rememberDiaryTitleInputState()
                DiaryTitleInput(state = state)
            }
        }

        composeRule.runOnIdle { state.requestFocus() }

        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `TC-22de3370-9d10-4feb-88db-0f677df4afbd 화면 재생성 후에도 입력한 텍스트를 복원한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var state: DiaryTitleInputState
        restorationTester.setContent {
            state = rememberDiaryTitleInputState()
        }
        composeRule.runOnIdle { state.setText(RESTORED_TEXT) }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            state.text.toString() shouldBe RESTORED_TEXT
        }
    }

    @Test
    fun `TC-ad3aeb0c-4197-4f62-af49-a813f32dba0f 진입할 때 초점을 두도록 정한 화면이 보이면 제목 입력에 초점이 놓인다`() {
        setFocusEffectContent(restorationTester = StateRestorationTester(composeRule), store = ManagedRetainedValuesStore())

        composeRule.onNode(hasSetTextAction() and hasText(TITLE_LABEL)).assertIsFocused()
    }

    @Test
    fun `TC-5e874719-7686-4891-b321-a035de15bc6e 화면이 회전해도 제목 입력으로 초점을 다시 옮기지 않는다`() {
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()
        setFocusEffectContent(restorationTester = restorationTester, store = store)
        composeRule.onNode(hasSetTextAction() and hasText(TITLE_LABEL)).assertIsFocused()
        composeRule.onNodeWithTag(OTHER_TEST_TAG).performClick()
        composeRule.onNodeWithTag(OTHER_TEST_TAG).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction() and hasText(TITLE_LABEL)).assertIsNotFocused()
    }

    @Test
    fun `TC-06cb69fc-7cec-49b9-89df-3d2f04c94e8b 시스템이 앱을 정리한 뒤 다시 만들면 제목 입력에 초점을 다시 둔다`() {
        val restorationTester = StateRestorationTester(composeRule)
        setFocusEffectContent(restorationTester = restorationTester, store = null)
        composeRule.onNodeWithTag(OTHER_TEST_TAG).performClick()
        composeRule.onNodeWithTag(OTHER_TEST_TAG).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction() and hasText(TITLE_LABEL)).assertIsFocused()
    }

    @Test
    fun `TC-0f3295c0-e9dd-44c0-a22d-afee438fe764 시스템이 앱을 정리한 뒤 다시 만들어도 입력 중이던 제목을 되살린다`() {
        val restorationTester = StateRestorationTester(composeRule)
        setFocusEffectContent(restorationTester = restorationTester, store = null)
        composeRule.onNode(hasSetTextAction() and hasText(TITLE_LABEL)).performTextReplacement(RESTORED_TEXT)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction() and hasText(TITLE_LABEL)).assert(hasText(RESTORED_TEXT))
    }

    private fun setFocusEffectContent(
        restorationTester: StateRestorationTester,
        store: ManagedRetainedValuesStore?,
    ) {
        restorationTester.setContent {
            DiaryTheme {
                if (store == null) {
                    FocusEffectContent()
                } else {
                    LocalRetainedValuesStoreProvider(store = store) { FocusEffectContent() }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun FocusEffectContent() {
        val state = rememberDiaryTitleInputState()
        DiaryTitleInputFocusEffect(state = state)
        Column {
            DiaryTitleInput(state = state)
            TextField(
                state = rememberTextFieldState(),
                modifier = Modifier.testTag(OTHER_TEST_TAG),
            )
        }
    }

    public companion object {
        private const val INITIAL_TEXT = "DiaryTitleInputInitial"
        private const val RESTORED_TEXT = "DiaryTitleInputRestored"
        private const val TITLE_LABEL = "Title"
        private const val OTHER_TEST_TAG = "DiaryTitleInputOther"
    }
}
