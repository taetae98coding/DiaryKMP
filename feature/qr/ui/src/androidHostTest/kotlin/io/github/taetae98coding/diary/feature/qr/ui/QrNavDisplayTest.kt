package io.github.taetae98coding.diary.feature.qr.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import io.github.taetae98coding.diary.compose.qr.QR_CARD_TEST_TAG
import io.github.taetae98coding.diary.compose.testing.refreshableList
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.testing.viewmodel.TestViewModelFactory
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.qr.Qr
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.feature.qr.api.QrAddNavKey
import io.github.taetae98coding.diary.feature.qr.api.QrDetailNavKey
import io.github.taetae98coding.diary.feature.qr.api.QrHomeNavKey
import io.github.taetae98coding.diary.feature.qr.api.QrScanNavKey
import io.github.taetae98coding.diary.feature.qr.ui.add.INFO_TAB_INDEX
import io.github.taetae98coding.diary.feature.qr.ui.add.QR_TAB_INDEX
import io.github.taetae98coding.diary.feature.qr.ui.add.QrAddUiState
import io.github.taetae98coding.diary.feature.qr.ui.add.QrAddViewModel
import io.github.taetae98coding.diary.feature.qr.ui.add.descriptionInputText
import io.github.taetae98coding.diary.feature.qr.ui.add.editableText
import io.github.taetae98coding.diary.feature.qr.ui.add.isTabSelected
import io.github.taetae98coding.diary.feature.qr.ui.add.onDescriptionInput
import io.github.taetae98coding.diary.feature.qr.ui.add.onQrFieldInput
import io.github.taetae98coding.diary.feature.qr.ui.add.onQrTextInput
import io.github.taetae98coding.diary.feature.qr.ui.add.onTitleInput
import io.github.taetae98coding.diary.feature.qr.ui.add.qrCodeValue
import io.github.taetae98coding.diary.feature.qr.ui.add.qrTextInputText
import io.github.taetae98coding.diary.feature.qr.ui.add.selectFormat
import io.github.taetae98coding.diary.feature.qr.ui.add.selectTab
import io.github.taetae98coding.diary.feature.qr.ui.add.stubScanWaiting
import io.github.taetae98coding.diary.feature.qr.ui.add.titleInputText
import io.github.taetae98coding.diary.feature.qr.ui.detail.QrDetailEffect
import io.github.taetae98coding.diary.feature.qr.ui.detail.QrDetailUiState
import io.github.taetae98coding.diary.feature.qr.ui.detail.QrDetailViewModel
import io.github.taetae98coding.diary.feature.qr.ui.detail.action.AndroidQrActionLauncherFactory
import io.github.taetae98coding.diary.feature.qr.ui.home.QrHomeViewModel
import io.github.taetae98coding.diary.feature.qr.ui.home.qrPagingDataOf
import io.github.taetae98coding.diary.feature.qr.ui.home.testQr
import io.github.taetae98coding.diary.feature.qr.ui.scan.AndroidQrScanCameraPreviewContent
import io.github.taetae98coding.diary.feature.qr.ui.scan.DeviceQrScannerFactory
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScannerFactory
import io.github.taetae98coding.diary.feature.qr.ui.scan.ScanScreenQrScannerFactory
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class QrNavDisplayTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val backStack = NavBackStack<ScreenNavKey>(QrNavDisplayMoreNavKey, QrHomeNavKey)
    private val resultEventBus = ResultEventBus()
    private val addViewModelList = mutableListOf<QrAddViewModel>()
    private val detailViewModelList = mutableListOf<QrDetailViewModel>()
    private var detailEffect: QrDetailEffect? = null
    private var homeQrList: List<Qr> = emptyList()
    private var launchCount by mutableIntStateOf(0)

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-f9bff6e7-f638-4c0d-99ea-f6279ca0b857 TC-f868d081-61f3-4ee0-b902-551b84aaea24 QrScan 화면에서 읽지 않고 돌아오면 입력 값과 보고 있던 탭을 그대로 둔다`() {
        setQrNavDisplay()
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.selectFormat(formatLabel = DEFAULT_FORMAT_LABEL, formatName = "URL")
        composeRule.onQrFieldInput("URL").performTextInput(URL)
        composeRule.selectTab(INFO_TAB_INDEX)
        composeRule.waitForIdle()
        composeRule.runOnIdle { backStack.add(QrScanNavKey) }
        composeRule.onNodeWithText(DEFAULT_SCAN_TITLE).assertExists()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrAddNavKey())
        composeRule.isTabSelected(INFO_TAB_INDEX) shouldBe true
        composeRule.qrCodeValue() shouldBe URL
        composeRule.onQrFieldInput("URL").editableText() shouldBe URL
    }

    @Test
    fun `TC-efe28016-74d1-4182-bde1-52dc53de2817 QrScan 화면에서 텍스트 QR을 읽어 돌아오면 QR 탭과 텍스트 포맷으로 읽은 값을 보여 주고 제목과 설명은 그대로 둔다`() {
        val scannedValue = Arb.qrDetail().next().value
        val detail = Arb.qrDetail().next()
        setQrNavDisplay()
        openQrScanWithValue(value = detail.value, title = detail.title, description = detail.description)

        composeRule.runOnIdle { backStack.navigateUpWithQrScannedValue(resultEventBus = resultEventBus, value = scannedValue) }
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrAddNavKey())
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.qrTextInputText() shouldBe scannedValue
        composeRule.qrCodeValue() shouldBe scannedValue
        composeRule.titleInputText() shouldBe detail.title
        composeRule.descriptionInputText() shouldBe detail.description
    }

    @Test
    fun `TC-39760b0f-24f6-411f-b977-dcb1265c1a75 QR을 읽으면 읽은 값을 넘기고 이전 화면으로 돌아간다`() {
        val scannedValue = Arb.qrDetail().next().value
        setQrNavDisplay()
        openQrScanWithValue(value = Arb.qrDetail().next().value)

        composeRule.runOnIdle { backStack.navigateUpWithQrScannedValue(resultEventBus = resultEventBus, value = scannedValue) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_SCAN_TITLE).assertDoesNotExist()
        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrAddNavKey())
        composeRule.qrTextInputText() shouldBe scannedValue
    }

    @Test
    fun `TC-3db4bfcd-f87f-49da-87bf-245dc66189c5 기기의 QR 스캐너가 QR을 읽으면 QrAdd 화면에 머무르고 읽은 값을 반영한다`() {
        val scannedValue = Arb.qrDetail().next().value
        setQrNavDisplay(qrScannerFactory = DeviceQrScannerFactory(scannedValue = scannedValue))
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrAddNavKey())
        composeRule.qrCodeValue() shouldBe scannedValue
    }

    @Test
    fun `TC-3db4bfcd-f87f-49da-87bf-245dc66189c5 기기의 QR 스캐너가 QR을 읽으면 QrDetail 화면에 머무르고 읽은 값을 반영한다`() {
        val qr = testQr()
        val scannedValue = Arb.qrDetail().next().value
        setQrNavDisplay(qrList = listOf(qr), qrScannerFactory = DeviceQrScannerFactory(scannedValue = scannedValue))
        waitUntilQrIsDisplayed(qr)
        composeRule.onNode(qrCard(qr)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrDetailNavKey(id = qr.id))
        composeRule.qrCodeValue() shouldBe scannedValue
    }

    @Test
    fun `TC-2e236283-4a78-4198-913a-42a6bcc3694b 뒤로가기로 떠났다가 다시 들어오면 입력이 비어 있고 QR은 추가되지 않는다`() {
        setQrNavDisplay()
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        val detail = Arb.qrDetail().next()
        composeRule.onTitleInput().performTextInput(detail.title)
        composeRule.onDescriptionInput().performTextInput(detail.description)
        composeRule.onQrTextInput().performTextInput(detail.value)
        composeRule.selectFormat(formatLabel = DEFAULT_FORMAT_LABEL, formatName = "URL")
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey)
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrAddNavKey())
        composeRule.isTabSelected(INFO_TAB_INDEX) shouldBe true
        composeRule.titleInputText() shouldBe ""
        composeRule.descriptionInputText() shouldBe ""
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.onNode(hasText(DEFAULT_FORMAT_LABEL) and hasClickAction()).editableText() shouldBe "Text"
        composeRule.qrTextInputText() shouldBe ""
        composeRule.qrCodeValue() shouldBe ""
        addViewModelList.forEach { viewModel -> verify(exactly = 0) { viewModel.add(detail = any(), tagIdSet = any()) } }
    }

    @Test
    fun `TC-5e547ce5-43fa-4d25-9c52-91c6826d69ba QR 추가로 이동한 뒤 뒤로가도 보던 목록 위치를 유지한다`() {
        val qrList = positionQrList()
        setQrNavDisplay(qrList = qrList)
        scrollToPositionQr(qrList)

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.refreshableList().assertDoesNotExist()
        pressBack()

        assertPositionQrDisplayed(qrList)
    }

    @Test
    fun `TC-5e547ce5-43fa-4d25-9c52-91c6826d69ba QR 상세로 이동한 뒤 뒤로가도 보던 목록 위치를 유지한다`() {
        val qrList = positionQrList()
        setQrNavDisplay(qrList = qrList)
        scrollToPositionQr(qrList)

        composeRule.onNode(qrCard(qrList[POSITION_SCROLL_INDEX])).performClick()
        composeRule.waitForIdle()
        composeRule.refreshableList().assertDoesNotExist()
        pressBack()

        assertPositionQrDisplayed(qrList)
    }

    @Test
    fun `TC-faf59225-fd29-4e65-a963-5f79e88347ee 목록의 QR을 선택하면 그 QR의 QrDetail 화면으로 이동한다`() {
        val qrList = listOf(testQr(), testQr())
        setQrNavDisplay(qrList = qrList)
        waitUntilQrIsDisplayed(qrList.last())

        composeRule.onNode(qrCard(qrList.last())).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrDetailNavKey(id = qrList.last().id))
        composeRule.titleInputText() shouldBe qrList.last().detail.title
    }

    @Test
    fun `TC-ff23013a-f4c3-484d-b4e7-e8207ea7ae8d TC-2e716a41-127e-4874-9212-a983f49da418 뒤로가기로 떠났다가 다시 선택하면 수정하지 않은 저장된 내용으로 다시 시작한다`() {
        val qr = testQr()
        setQrNavDisplay(qrList = listOf(qr))
        waitUntilQrIsDisplayed(qr)
        composeRule.onNode(qrCard(qr)).performClick()
        composeRule.waitForIdle()
        composeRule.onTitleInput().performTextInput("2")
        composeRule.onQrTextInput().performTextInput("3")
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey)
        composeRule.onNode(qrCard(qr)).performClick()
        composeRule.waitForIdle()

        composeRule.isTabSelected(INFO_TAB_INDEX) shouldBe true
        composeRule.titleInputText() shouldBe qr.detail.title
        composeRule.qrCodeValue() shouldBe qr.detail.value
        composeRule.onMoreMenuItem(DEFAULT_UNDO_DESCRIPTION).assertIsNotEnabled()
        detailViewModelList.forEach { viewModel -> verify(exactly = 0) { viewModel.update(detail = any()) } }
    }

    @Test
    fun `TC-3dfc9b71-b8a2-462d-a87b-22aa53d6755f TC-39760b0f-24f6-411f-b977-dcb1265c1a75 QrDetail에서 QrScan으로 이동해 QR을 읽어 돌아오면 QR 값을 바꾼다`() {
        val qr = testQr()
        val scannedValue = "https://example.com/scanned"
        setQrNavDisplay(qrList = listOf(qr))
        waitUntilQrIsDisplayed(qr)
        composeRule.onNode(qrCard(qr)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { backStack.add(QrScanNavKey) }
        composeRule.onNodeWithText(DEFAULT_SCAN_TITLE).assertExists()

        composeRule.runOnIdle { backStack.navigateUpWithQrScannedValue(resultEventBus = resultEventBus, value = scannedValue) }
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrDetailNavKey(id = qr.id))
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.qrCodeValue() shouldBe scannedValue
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_DESCRIPTION).assertExists()
    }

    @Test
    fun `TC-af27db98-f08d-4920-a173-76a13cafb1c0 TC-f868d081-61f3-4ee0-b902-551b84aaea24 QrScan 화면에서 읽지 않고 돌아오면 QrDetail의 입력, 포맷과 탭을 그대로 둔다`() {
        val qr = testQr()
        val editedTitle = "edited-" + qr.detail.title
        setQrNavDisplay(qrList = listOf(qr))
        waitUntilQrIsDisplayed(qr)
        composeRule.onNode(qrCard(qr)).performClick()
        composeRule.waitForIdle()
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.selectFormat(formatLabel = DEFAULT_FORMAT_LABEL, formatName = "URL")
        composeRule.onQrFieldInput("URL").performTextReplacement(URL)
        composeRule.selectTab(INFO_TAB_INDEX)
        composeRule.waitForIdle()
        composeRule.runOnIdle { backStack.add(QrScanNavKey) }
        composeRule.onNodeWithText(DEFAULT_SCAN_TITLE).assertExists()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey, QrDetailNavKey(id = qr.id))
        composeRule.isTabSelected(INFO_TAB_INDEX) shouldBe true
        composeRule.titleInputText() shouldBe editedTitle
        composeRule.qrCodeValue() shouldBe URL
        composeRule.onQrFieldInput("URL").editableText() shouldBe URL
    }

    @Test
    fun `TC-3dc4367d-fbd0-4936-90d4-13257b7d70ec 상세에서 삭제한 QR에는 QrHome의 삭제 안내와 실행 취소를 표시하지 않는다`() {
        val qr = testQr()
        detailEffect = QrDetailEffect.DeleteSucceeded
        setQrNavDisplay(qrList = listOf(qr))
        waitUntilQrIsDisplayed(qr)
        composeRule.onNode(qrCard(qr)).performClick()
        composeRule.waitForIdle()

        composeRule.onMoreMenuItem(DEFAULT_DELETE_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(QrNavDisplayMoreNavKey, QrHomeNavKey)
        composeRule.onNodeWithText(DEFAULT_DELETED_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).assertDoesNotExist()
    }

    @Test
    fun `TC-00427a56-819d-4a24-a374-818136412935 더보기로 나갔다 QR 바로가기로 다시 진입하면 목록의 맨 위부터 보여 준다`() {
        val qrList = positionQrList()
        setQrNavDisplay(qrList = qrList)
        scrollToPositionQr(qrList)

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
        composeRule.runOnIdle { backStack.add(QrHomeNavKey) }
        composeRule.waitForIdle()

        composeRule.onNode(qrCard(qrList.first())).assertIsDisplayed()
        composeRule.onNode(qrCard(qrList[POSITION_SCROLL_INDEX])).assertDoesNotExist()
    }

    @Test
    fun `TC-00427a56-819d-4a24-a374-818136412935 앱을 다시 실행해 진입하면 목록의 맨 위부터 보여 준다`() {
        val qrList = positionQrList()
        setQrNavDisplay(qrList = qrList)
        scrollToPositionQr(qrList)

        // 앱을 다시 실행하면 저장된 화면 상태와 ViewModel이 모두 사라지고 전환 이력도 처음부터 다시 쌓인다.
        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(QrNavDisplayMoreNavKey)
            launchCount += 1
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MORE_CONTENT).assertIsDisplayed()
        composeRule.runOnIdle { backStack.add(QrHomeNavKey) }
        waitUntilQrIsDisplayed(qrList.first())

        composeRule.onNode(qrCard(qrList.first())).assertIsDisplayed()
        composeRule.onNode(qrCard(qrList[POSITION_SCROLL_INDEX])).assertDoesNotExist()
    }

    private fun scrollToPositionQr(qrList: List<Qr>) {
        waitUntilQrIsDisplayed(qrList.first())
        composeRule.refreshableList().performScrollToIndex(POSITION_SCROLL_INDEX)
        composeRule.waitForIdle()
        assertPositionQrDisplayed(qrList)
    }

    private fun assertPositionQrDisplayed(qrList: List<Qr>) {
        composeRule.onNode(qrCard(qrList[POSITION_SCROLL_INDEX])).assertIsDisplayed()
        composeRule.onNode(qrCard(qrList.first())).assertDoesNotExist()
    }

    private fun waitUntilQrIsDisplayed(qr: Qr) {
        composeRule.waitUntil(timeoutMillis = PAGING_ITEMS_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(qr.detail.title).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun pressBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun openQrScanWithValue(
        value: String,
        title: String = "",
        description: String = "",
    ) {
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        if (title.isNotEmpty()) composeRule.onTitleInput().performTextInput(title)
        if (description.isNotEmpty()) composeRule.onDescriptionInput().performTextInput(description)
        composeRule.onQrTextInput().performTextInput(value)
        composeRule.waitForIdle()
        composeRule.runOnIdle { backStack.add(QrScanNavKey) }
        composeRule.onNodeWithText(DEFAULT_SCAN_TITLE).assertExists()
    }

    private fun setQrNavDisplay(
        qrList: List<Qr> = emptyList(),
        qrScannerFactory: QrScannerFactory = ScanScreenQrScannerFactory,
    ) {
        homeQrList = qrList
        composeRule.setContent {
            // 실행 횟수가 바뀌면 저장 상태와 ViewModel 보관소 없이 화면 전체를 처음부터 다시 구성한다.
            key(launchCount) {
                QrNavDisplayTestHost {
                    NavDisplay(
                        backStack = backStack,
                        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                        entryProvider =
                            entryProvider {
                                entry<QrNavDisplayMoreNavKey> { Text(text = MORE_CONTENT) }
                                qrEntry(
                                    backStack = backStack,
                                    cameraPreviewContent = AndroidQrScanCameraPreviewContent(),
                                    qrScannerFactory = qrScannerFactory,
                                    qrActionLauncherFactory = AndroidQrActionLauncherFactory(),
                                    contentSharerFactory = testContentSharerFactory(),
                                    qrCodePngEncoder = testQrCodePngEncoder(),
                                )
                            },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun QrNavDisplayTestHost(content: @Composable () -> Unit) {
        val savedStateRegistryOwner = LocalSavedStateRegistryOwner.current
        val viewModelStoreOwner =
            remember(savedStateRegistryOwner) { ViewModelStoreOwner(viewModelStore = ViewModelStore(), savedStateRegistryOwner = savedStateRegistryOwner) }

        CompositionLocalProvider(
            LocalViewModelStoreOwner provides viewModelStoreOwner,
            LocalResultEventBus provides resultEventBus,
            LocalMetroViewModelFactory provides remember { navDisplayViewModelFactory() },
        ) {
            DiaryTheme(content = content)
        }
    }

    // 화면을 떠나면 ViewModel이 정리되므로 정리 호출에 답하는 relaxed mock을 쓴다.
    private fun navDisplayViewModelFactory(): MetroViewModelFactory =
        TestViewModelFactory(
            viewModelProviders =
                mapOf(
                    QrHomeViewModel::class to {
                        mockk<QrHomeViewModel>(relaxed = true).apply {
                            every { qrPagingData } returns MutableStateFlow(qrPagingDataOf(homeQrList))
                            every { effect } returns emptyFlow()
                        }
                    },
                    SyncRefreshViewModel::class to {
                        mockk<SyncRefreshViewModel>(relaxed = true).apply {
                            every { uiState } returns MutableStateFlow(SyncRefreshUiState())
                        }
                    },
                    QrAddViewModel::class to {
                        mockk<QrAddViewModel>(relaxed = true)
                            .apply {
                                stubScanWaiting()
                                every { uiState } returns MutableStateFlow(QrAddUiState())
                                every { effect } returns emptyFlow()
                            }.also(addViewModelList::add)
                    },
                ),
            manualAssistedFactoryProviders =
                mapOf(
                    EntityAddTagViewModel.Factory::class to { EntityAddTagViewModel.Factory { _, _ -> addTagScreenTestViewModel() } },
                    EntityDetailTagViewModel.Factory::class to { EntityDetailTagViewModel.Factory { _, _ -> detailTagScreenTestViewModel() } },
                    QrDetailViewModel.Factory::class to {
                        QrDetailViewModel.Factory { id ->
                            val qr = homeQrList.first { qr -> qr.id == id }
                            mockk<QrDetailViewModel>(relaxed = true)
                                .apply {
                                    stubScanWaiting()
                                    val effectChannel = Channel<QrDetailEffect>(capacity = Channel.BUFFERED)
                                    every { uiState } returns MutableStateFlow(QrDetailUiState.Content(id = qr.id, detail = qr.detail))
                                    every { effect } returns effectChannel.receiveAsFlow()
                                    every { delete() } answers { detailEffect?.let(effectChannel::trySend) }
                                }.also(detailViewModelList::add)
                        }
                    },
                ),
        )

    public companion object {
        private const val DEFAULT_ADD_DESCRIPTION = "Add QR code"
        private const val DEFAULT_FORMAT_LABEL = "Format"
        private const val URL = "https://a.com"
        private const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        private const val DEFAULT_SCAN_TITLE = "Scan QR code"
        private const val DEFAULT_SCAN_DESCRIPTION = "Scan QR code"
        private const val DEFAULT_UPDATE_DESCRIPTION = "Update QR code"
        private const val DEFAULT_DELETE_DESCRIPTION = "Delete QR code"
        private const val DEFAULT_DELETED_MESSAGE = "QR code deleted."
        private const val DEFAULT_UNDO_ACTION = "Undo"
        private const val DEFAULT_UNDO_DESCRIPTION = "Undo"
        private const val MORE_CONTENT = "MoreContent"
        private const val POSITION_QR_COUNT = 30
        private const val POSITION_SCROLL_INDEX = 25
        private const val PAGING_ITEMS_TIMEOUT_MILLIS = 5_000L

        private fun qrCard(qr: Qr): SemanticsMatcher = hasTestTag(QR_CARD_TEST_TAG) and hasText(qr.detail.title)

        private fun positionQrList(): List<Qr> =
            List(POSITION_QR_COUNT) { index ->
                testQr(titlePrefix = "${index.toString().padStart(length = 2, padChar = '0')}-")
            }
    }
}

// QR 화면으로 들어가는 `더보기` 화면을 대신한다. 더보기 기능의 화면 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object QrNavDisplayMoreNavKey : ScreenNavKey {
    override val screenName: String
        get() = "More"
}
