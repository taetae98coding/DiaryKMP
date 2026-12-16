package io.github.taetae98coding.diary.feature.qr.ui.detail

import androidx.compose.runtime.Composable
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
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.qr.QrDetail
import io.github.taetae98coding.diary.feature.qr.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.qr.ui.add.QR_TAB_INDEX
import io.github.taetae98coding.diary.feature.qr.ui.add.isTabSelected
import io.github.taetae98coding.diary.feature.qr.ui.add.selectTab
import io.github.taetae98coding.diary.feature.qr.ui.add.stubScanWaiting
import io.github.taetae98coding.diary.feature.qr.ui.detail.action.AndroidQrActionLauncherFactory
import io.github.taetae98coding.diary.feature.qr.ui.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.qr.ui.onMoreButton
import io.github.taetae98coding.diary.feature.qr.ui.scan.qrScanner
import io.github.taetae98coding.diary.feature.qr.ui.testContentSharerFactory
import io.github.taetae98coding.diary.feature.qr.ui.testQrCodePngEncoder
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-w480dp-h1200dp")
class QrDetailMenuRetentionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-383f3d37-ec6e-4987-a121-ea24f52cfb8e 포맷 선택을 연 채 화면이 재생성되어도 목록이 열려 있다`() {
        assertListRetained(isProcessRecreated = false, openList = ::openFormatPicker, assertListOpened = ::assertFormatPickerOpened)
    }

    @Test
    fun `TC-383f3d37-ec6e-4987-a121-ea24f52cfb8e 포맷 선택을 연 채 시스템이 앱을 되살리면 목록이 다시 열린다`() {
        assertListRetained(isProcessRecreated = true, openList = ::openFormatPicker, assertListOpened = ::assertFormatPickerOpened)
    }

    @Test
    fun `TC-383f3d37-ec6e-4987-a121-ea24f52cfb8e 더보기 메뉴를 연 채 화면이 재생성되어도 메뉴가 열려 있다`() {
        assertListRetained(isProcessRecreated = false, openList = ::openMoreMenu, assertListOpened = ::assertMoreMenuOpened)
    }

    @Test
    fun `TC-383f3d37-ec6e-4987-a121-ea24f52cfb8e 더보기 메뉴를 연 채 시스템이 앱을 되살리면 메뉴가 다시 열린다`() {
        assertListRetained(isProcessRecreated = true, openList = ::openMoreMenu, assertListOpened = ::assertMoreMenuOpened)
    }

    private fun assertListRetained(
        isProcessRecreated: Boolean,
        openList: () -> Unit,
        assertListOpened: () -> Unit,
    ) {
        val id = Arb.kotlinUuid().next()
        val detail = QrDetail(title = Arb.nonBlankString().next(), description = "", value = HELLO)
        val restoredUiState = MutableStateFlow<QrDetailUiState>(QrDetailUiState.Loading)
        var viewModel = qrDetailViewModel(uiState = MutableStateFlow(QrDetailUiState.Content(id = id, detail = detail)))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(viewModel = viewModel) }
        composeRule.waitForIdle()
        openList()
        assertListOpened()

        if (isProcessRecreated) {
            viewModel = qrDetailViewModel(uiState = restoredUiState)
        }
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        if (isProcessRecreated) {
            composeRule.runOnIdle { restoredUiState.value = QrDetailUiState.Content(id = id, detail = detail) }
            composeRule.waitForIdle()
        }

        assertListOpened()
    }

    private fun openFormatPicker() {
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.onNode(hasText(FORMAT_LABEL) and hasClickAction()).performClick()
        composeRule.waitForIdle()
    }

    private fun assertFormatPickerOpened() {
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.popupItemNameList() shouldContainExactly FORMAT_NAME_LIST
    }

    private fun openMoreMenu() {
        composeRule.onMoreButton().performClick()
        composeRule.waitForIdle()
    }

    private fun assertMoreMenuOpened() {
        val itemNameList = composeRule.popupItemNameList()
        itemNameList shouldContain UNDO
        itemNameList shouldContain DELETE
    }

    private fun SemanticsNodeInteractionsProvider.popupItemNameList(): List<String> =
        onAllNodes(hasClickAction() and hasAnyAncestor(isPopup()))
            .fetchSemanticsNodes()
            .map { node ->
                node.config
                    .getOrElse(SemanticsProperties.Text) { emptyList() }
                    .joinToString { text -> text.text }
            }

    @Composable
    private fun ScreenContent(viewModel: QrDetailViewModel) {
        DiaryTheme {
            QrDetailScreen(
                navigateUp = {},
                scanner = remember { qrScanner() },
                permissionManager = rememberPermissionManager(),
                qrActionLauncherFactory = remember { AndroidQrActionLauncherFactory() },
                contentSharerFactory = remember { testContentSharerFactory() },
                qrCodePngEncoder = remember { testQrCodePngEncoder() },
                resultEventBus = remember { ResultEventBus() },
                componentVisibleProvider = { QrDetailScaffoldComponentVisible() },
                qrViewModel = viewModel,
                navigateToTagAdd = {},
                navigateToTagDetail = {},
                tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                tagViewModel = detailTagScreenTestViewModel(),
            )
        }
    }

    private fun qrDetailViewModel(uiState: MutableStateFlow<QrDetailUiState>): QrDetailViewModel {
        val effect = Channel<QrDetailEffect>(capacity = Channel.BUFFERED)

        return mockk<QrDetailViewModel>(relaxed = true).apply {
            every { this@apply.uiState } returns uiState
            every { this@apply.effect } returns effect.receiveAsFlow()
            stubScanWaiting()
        }
    }

    private companion object {
        const val HELLO = "hello"
        const val FORMAT_LABEL = "포맷"
        const val UNDO = "되돌리기"
        const val DELETE = "QR 삭제"
        val FORMAT_NAME_LIST = listOf("텍스트", "URL", "연락처", "Wi-Fi", "위치", "이메일", "전화", "SMS", "일정")
    }
}
