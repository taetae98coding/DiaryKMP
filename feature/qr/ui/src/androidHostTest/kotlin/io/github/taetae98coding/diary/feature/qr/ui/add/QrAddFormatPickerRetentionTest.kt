package io.github.taetae98coding.diary.feature.qr.ui.add

import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.result.ResultEventBus
import io.github.taetae98coding.diary.compose.permission.rememberPermissionManager
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.feature.qr.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.qr.ui.addTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.qr.ui.scan.qrScanner
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class QrAddFormatPickerRetentionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-069b75df-c6b8-468a-b562-25270c255ff4 포맷 선택을 펼친 채 화면이 재생성되거나 시스템이 앱을 되살리면 펼친 목록이 그대로 보인다`() {
        val viewModel = screenTestViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                QrAddScreen(
                    isEntryFocusRequested = true,
                    navigateUp = {},
                    scanner = remember { qrScanner() },
                    permissionManager = rememberPermissionManager(),
                    resultEventBus = remember { ResultEventBus() },
                    componentVisibleProvider = { QrAddScaffoldComponentVisible() },
                    addViewModel = viewModel,
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    tagViewModel = addTagScreenTestViewModel(),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.onNode(hasText(FORMAT_LABEL) and hasClickAction()).performClick()
        composeRule.waitForIdle()
        composeRule.formatMenuItemList() shouldContainExactly FORMAT_NAME_LIST

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.formatMenuItemList() shouldContainExactly FORMAT_NAME_LIST
    }

    private fun SemanticsNodeInteractionsProvider.formatMenuItemList(): List<String> =
        onAllNodes(hasClickAction() and hasAnyAncestor(isPopup()))
            .fetchSemanticsNodes()
            .map { node -> node.config[SemanticsProperties.Text].joinToString { text -> text.text } }

    private companion object {
        const val FORMAT_LABEL = "Format"
        val FORMAT_NAME_LIST = listOf("Text", "URL", "Contact", "Wi-Fi", "Location", "Email", "Phone", "SMS", "Event")
    }
}
