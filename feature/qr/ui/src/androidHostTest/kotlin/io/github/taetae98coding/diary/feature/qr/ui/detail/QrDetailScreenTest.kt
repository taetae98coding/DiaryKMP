package io.github.taetae98coding.diary.feature.qr.ui.detail

import android.Manifest
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.navigation3.runtime.result.ResultEventBus
import io.github.taetae98coding.diary.compose.map.DiaryMapContentOverride
import io.github.taetae98coding.diary.compose.map.DiaryMapContentOverrideScope
import io.github.taetae98coding.diary.compose.map.DiaryMapCoordinate
import io.github.taetae98coding.diary.compose.map.LocalDiaryMapContentOverride
import io.github.taetae98coding.diary.compose.permission.rememberPermissionManager
import io.github.taetae98coding.diary.compose.qr.QrCodeValueKey
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.github.taetae98coding.diary.core.model.qr.QrDetail
import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.github.taetae98coding.diary.feature.qr.ui.KOREAN_MORE_BUTTON_DESCRIPTION
import io.github.taetae98coding.diary.feature.qr.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.qr.ui.add.INFO_TAB_INDEX
import io.github.taetae98coding.diary.feature.qr.ui.add.QR_TAB_INDEX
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
import io.github.taetae98coding.diary.feature.qr.ui.detail.action.AndroidQrActionLauncherFactory
import io.github.taetae98coding.diary.feature.qr.ui.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.qr.ui.moreMenuItemNameList
import io.github.taetae98coding.diary.feature.qr.ui.onMoreMenuItem
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScannedResult
import io.github.taetae98coding.diary.feature.qr.ui.scan.qrScanner
import io.github.taetae98coding.diary.feature.qr.ui.testContentSharerFactory
import io.github.taetae98coding.diary.feature.qr.ui.testQrCodePngEncoder
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.spyk
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-w480dp-h1200dp")
class QrDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-333ab481-c071-43fd-949b-d8cf7eab137a 조회에 성공하면 저장된 내용으로 화면을 채운다`() {
        val caseList =
            listOf(
                FillCase(value = HELLO, format = TEXT_FORMAT, fieldList = emptyList()),
                FillCase(value = EXAMPLE_URL, format = URL_LABEL, fieldList = listOf(URL_LABEL to EXAMPLE_URL)),
                FillCase(value = "WIFI:T:WPA;S:home;P:pw;;", format = WIFI_FORMAT, fieldList = listOf(NETWORK_NAME_LABEL to "home", "비밀번호" to "pw")),
                FillCase(value = "tel:010", format = "전화", fieldList = listOf("전화번호" to "010")),
                FillCase(value = "geo:37.5665,126.978", format = "위치", fieldList = listOf("위도" to "37.5665", "경도" to "126.978")),
            )
        val fake = setScreen()

        caseList.forEach { fillCase ->
            val detail = Arb.qrDetail(value = fillCase.value).next()
            fake.reload(detail = detail)

            composeRule.onNode(screenTitle(detail.title), useUnmergedTree = true).assertExists()
            composeRule.isTabSelected(INFO_TAB_INDEX) shouldBe true
            composeRule.titleInputText() shouldBe detail.title
            composeRule.descriptionInputText() shouldBe detail.description
            composeRule.qrCodeValue() shouldBe detail.value
            composeRule.onMoreMenuItem(UNDO).assertIsNotEnabled()
            composeRule.selectTab(QR_TAB_INDEX)
            composeRule.waitForIdle()
            composeRule.selectedFormat() shouldBe fillCase.format
            if (fillCase.fieldList.isEmpty()) composeRule.qrTextInputText() shouldBe detail.value
            fillCase.fieldList.forEach { (label, text) -> composeRule.onQrFieldInput(label).editableText() shouldBe text }
            if (fillCase.format == WIFI_FORMAT) composeRule.onNode(hasText("WPA/WPA2/WPA3") and hasClickAction()).assertIsSelected()
        }
    }

    @Test
    fun `TC-b44a9acc-e924-41e2-b9b1-e305f67b6a5b QR 하나에 담을 수 없는 값이 기록된 QR도 기록된 QR 값을 그대로 보여 준다`() {
        val detail = Arb.qrDetail(value = "1".repeat(7090)).next()
        val fake = setScreen()

        fake.reload(detail = detail)
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.waitForIdle()

        composeRule.selectedFormat() shouldBe TEXT_FORMAT
        composeRule.qrTextInputText() shouldBe detail.value
    }

    @Test
    fun `TC-ed8c3ac9-ba76-4a24-8ecd-e51a88636825 QR 하나에 담을 수 없는 값이 기록된 QR에서 글자를 지우기만 하는 입력은 기준 안에 들기 전이어도 받는다`() {
        val digitValue = (0 until TOO_LONG_NUMERIC_LENGTH).joinToString(separator = "") { index -> (index % 10).toString() }
        val longAddress = "가".repeat(TOO_LONG_KOREAN_LENGTH)
        val contactValue = listOf("BEGIN:VCARD", "VERSION:3.0", "N:홍길동", "FN:홍길동", "ADR:;;$longAddress;;;;", "END:VCARD").joinToString(separator = "\r\n")
        val fake = setScreen()

        listOf(
            DeletionCase(value = digitValue, label = TEXT_CONTENT_LABEL, before = digitValue, after = digitValue.dropLast(1)),
            DeletionCase(value = digitValue, label = TEXT_CONTENT_LABEL, before = digitValue, after = digitValue.removeRange(startIndex = 3000, endIndex = 3007)),
            DeletionCase(value = contactValue, label = CONTACT_ADDRESS_LABEL, before = longAddress, after = longAddress.dropLast(1)),
        ).forEach { case ->
            withClue(case.after.length) {
                fake.reload(detail = Arb.qrDetail(value = case.value).next())
                composeRule.selectTab(QR_TAB_INDEX)
                composeRule.waitForIdle()
                composeRule.onQrFieldInput(case.label).editableText() shouldBe case.before

                composeRule.onQrFieldInput(case.label).performTextReplacement(case.after)
                composeRule.waitForIdle()

                composeRule.onQrFieldInput(case.label).editableText() shouldBe case.after
            }
        }
    }

    @Test
    fun `TC-421991ae-d1c3-414d-af2c-a97b589ef138 QR 하나에 담을 수 없는 값이 기록된 QR에서 글자를 더하는 입력은 받지 않는다`() {
        val storedValue = "1".repeat(TOO_LONG_NUMERIC_LENGTH)
        val fake = setScreen()
        fake.reload(detail = Arb.qrDetail(value = storedValue).next())
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.waitForIdle()

        composeRule.onQrFieldInput(TEXT_CONTENT_LABEL).performTextInput(APPENDED_TEXT)
        composeRule.waitForIdle()

        composeRule.qrTextInputText() shouldBe storedValue
        composeRule.onNodeWithText(VALUE_TOO_LONG).assertDoesNotExist()
    }

    @Test
    fun `TC-c59fe130-4894-4b18-8d4b-5d0aec3cc117 QR 하나에 담을 수 없는 값이 기록된 QR에서 지우면서 넣는 입력과 글자가 아닌 입력은 결과가 기준을 넘으면 받지 않는다`() {
        val digitValue = (0 until TOO_LONG_NUMERIC_LENGTH).joinToString(separator = "") { index -> (index % 10).toString() }
        val wifiValue = "WIFI:T:WPA;S:${"a".repeat(TOO_LONG_SSID_LENGTH)};P:secret;H:true;;"
        val fake = setScreen()

        fake.reload(detail = Arb.qrDetail(value = digitValue).next())
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.waitForIdle()
        composeRule.onQrFieldInput(TEXT_CONTENT_LABEL).performTextReplacement(digitValue.replaceRange(startIndex = 100, endIndex = 2100, replacement = "안녕"))
        composeRule.waitForIdle()

        composeRule.qrTextInputText() shouldBe digitValue
        composeRule.onNodeWithText(VALUE_TOO_LONG).assertDoesNotExist()

        fake.reload(detail = Arb.qrDetail(value = wifiValue).next())
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.waitForIdle()
        composeRule.selectedFormat() shouldBe WIFI_FORMAT
        composeRule.onNode(hasText(HIDDEN_NETWORK_LABEL) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasText(HIDDEN_NETWORK_LABEL) and hasClickAction()).assertIsOn()
        composeRule.onNodeWithText(VALUE_TOO_LONG).assertDoesNotExist()
    }

    @Test
    fun `TC-85184e9b-a938-4802-9080-8b3396e7496b 진입할 때 어느 입력에도 초점을 두지 않는다`() {
        setScreen()

        composeRule.onAllNodes(isFocused() and hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `TC-9191c7c2-e4a2-4a27-b480-aeac89784832 조회 중에는 뒤로가기 외의 입력과 동작을 실행할 수 없다`() {
        val fake = FakeViewModel()
        fake.uiState.value = QrDetailUiState.Loading
        composeRule.setContent { ScreenContent(viewModel = fake.viewModel) }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(LOADING).assertExists()
        composeRule.buttonNameList() shouldContainExactlyInAnyOrder listOf(NAVIGATE_UP)
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `TC-549da963-ebd8-467c-995f-f71e1836c83c 화면에는 정해진 탭, 입력과 동작만 둔다`() {
        setScreen(detail = Arb.qrDetail(description = Arb.nonBlankString().next(), value = HELLO).next())
        composeRule.onTitleInput().performTextInput(APPENDED_TEXT)
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(2)
        // 태그 입력의 추가 칩은 내용 설명 대신 글자로 이름을 드러내므로 이름 없는 버튼 하나로 센다.
        composeRule.buttonNameList() shouldContainExactlyInAnyOrder listOf(NAVIGATE_UP, SCAN, KOREAN_MORE_BUTTON_DESCRIPTION, UPDATE, INFO_TAB, QR_TAB, "") + INFO_INPUT_CONTROL_LIST
        composeRule.moreMenuItemNameList() shouldBe listOf(SHARE, UNDO, DELETE)
        composeRule.onNodeWithText(TAG_INPUT_LABEL).assertExists()
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(FORMAT_LABEL, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `TC-706b2755-da8f-4b96-ad1c-ac2f7734701b 입력이 저장된 내용과 다를 때만 수정 동작을 제공한다`() {
        val storedTitle = Arb.nonBlankString().next()
        val storedDescription = Arb.nonBlankString().next()
        val detail = QrDetail(title = storedTitle, description = storedDescription, value = HELLO)
        val caseList: List<Pair<() -> Unit, Boolean>> =
            listOf(
                {} to false,
                { composeRule.onTitleInput().performTextReplacement("${storedTitle}2") } to true,
                { composeRule.onDescriptionInput().performTextReplacement("$storedDescription ") } to false,
                { composeRule.onQrTextInput().performTextReplacement(" $HELLO") } to false,
                { composeRule.onQrTextInput().performTextReplacement("hello!") } to true,
                {
                    composeRule.onTitleInput().performTextReplacement("${storedTitle}2")
                    composeRule.onTitleInput().performTextReplacement(storedTitle)
                } to false,
                { composeRule.selectFormat(formatLabel = FORMAT_LABEL, formatName = URL_LABEL) } to false,
                { composeRule.onQrTextInput().performTextClearance() } to true,
            )
        val fake = setScreen(detail = detail)

        caseList.forEach { (action, isProvided) ->
            fake.reload(detail = detail)

            action()
            composeRule.waitForIdle()

            composeRule.onAllNodes(updateButton()).fetchSemanticsNodes().size shouldBe if (isProvided) 1 else 0
        }
    }

    @Test
    fun `TC-6eac81d7-9218-4b4d-a57e-205557922e2e 수정에 성공하면 화면과 입력을 유지하고 성공 피드백을 제공한다`() {
        val storedTitle = Arb.nonBlankString().next()
        val editedTitle = editedText()
        val fake = setScreen(detail = QrDetail(title = storedTitle, description = "", value = HELLO))
        every { fake.viewModel.update(detail = any()) } answers {
            fake.uiState.value = fake.content().copy(detail = firstArg())
            fake.effect.trySend(QrDetailEffect.UpdateSucceeded)
        }
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.selectFormat(formatLabel = FORMAT_LABEL, formatName = WIFI_FORMAT)
        composeRule.onQrFieldInput(NETWORK_NAME_LABEL).performTextInput("home")
        composeRule.waitForIdle()

        composeRule.onNode(updateButton()).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UPDATE_SUCCEEDED).assertExists()
        composeRule.onNode(screenTitle(editedTitle), useUnmergedTree = true).assertExists()
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.onQrFieldInput(NETWORK_NAME_LABEL).editableText() shouldBe "home"
        composeRule.onMoreMenuItem(UNDO).performClick()
        composeRule.waitForIdle()
        composeRule.qrTextInputText() shouldBe HELLO
    }

    @Test
    fun `TC-84cc1f19-bc56-4814-a68f-4515f6341e96 수정을 처리하는 동안 진행 상태를 표시하고 다른 동작은 그대로 실행할 수 있다`() {
        val fake = setScreen()
        composeRule.selectFormat(formatLabel = FORMAT_LABEL, formatName = URL_LABEL)
        composeRule.onQrFieldInput(URL_LABEL).performTextInput(EXAMPLE_URL)
        composeRule.onTitleInput().performTextInput(APPENDED_TEXT)
        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(isUpdateInProgress = true) }
        composeRule.waitForIdle()

        composeRule.onAllNodes(progressIndicator(), useUnmergedTree = true).assertCountEquals(1)
        composeRule.onMoreMenuItem(DELETE).performClick()
        composeRule.onNodeWithContentDescription(SCAN).assertIsEnabled()
        composeRule.onMoreMenuItem(UNDO).assertIsEnabled()
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.waitForIdle()
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.onTitleInput().performTextInput("3")
        composeRule.waitForIdle()

        verify(exactly = 1) { fake.viewModel.delete() }
        composeRule.titleInputText().endsWith("23") shouldBe true
    }

    @Test
    fun `TC-69797177-9c6a-4a07-9ba0-c2b3456f28cb 수정에 실패하면 안내 없이 입력을 유지하고 다시 시도할 수 있다`() {
        val storedTitle = Arb.nonBlankString().next()
        val editedTitle = editedText()
        setScreen(detail = QrDetail(title = storedTitle, description = "", value = HELLO)).let { fake ->
            composeRule.onTitleInput().performTextReplacement(editedTitle)
            composeRule.waitForIdle()

            composeRule.onNode(updateButton()).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText(UPDATE_SUCCEEDED).assertDoesNotExist()
            composeRule.titleInputText() shouldBe editedTitle
            composeRule.onNode(screenTitle(storedTitle), useUnmergedTree = true).assertExists()
            composeRule.onNode(updateButton()).performClick()
            composeRule.waitForIdle()
            verify(exactly = 2) { fake.viewModel.update(detail = QrDetail(title = editedTitle, description = "", value = HELLO)) }
        }
    }

    @Test
    fun `TC-71f45fb1-578c-4bd8-a9ed-beff96864cb0 제목을 비운 채 수정하면 기존 제목이 유지되고 수정 동작이 계속 제공된다`() {
        val storedTitle = Arb.nonBlankString().next()
        val storedDescription = Arb.nonBlankString().next()
        val editedDescription = editedText()
        val detail = QrDetail(title = storedTitle, description = storedDescription, value = HELLO)
        val fake = setScreen(detail = detail)
        every { fake.viewModel.update(detail = any()) } answers {
            fake.uiState.value = fake.content().copy(detail = firstArg<QrDetail>().copy(title = storedTitle))
            fake.effect.trySend(QrDetailEffect.UpdateSucceeded)
        }

        listOf("", "  ").forEach { title ->
            fake.reload(detail = detail)
            composeRule.onTitleInput().performTextReplacement(title)
            composeRule.onDescriptionInput().performTextReplacement(editedDescription)
            composeRule.waitForIdle()

            composeRule.onNode(updateButton()).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText(UPDATE_SUCCEEDED).assertExists()
            composeRule.onNode(screenTitle(storedTitle), useUnmergedTree = true).assertExists()
            composeRule.titleInputText() shouldBe title
            composeRule.onNode(updateButton()).assertExists()
        }
    }

    @Test
    fun `TC-153eb53d-f3c0-40fc-90e8-dad2749d8e37 QR 값이 비어 있으면 QR 탭에서 선택한 포맷의 첫 입력을 알린다`() {
        val storedTitle = Arb.nonBlankString().next()
        val editedTitle = editedText()
        val fake = setScreen(detail = QrDetail(title = storedTitle, description = "", value = EXAMPLE_URL))
        every { fake.viewModel.update(detail = any()) } answers { fake.effect.trySend(QrDetailEffect.ValueEmpty) }
        composeRule.onQrFieldInput(URL_LABEL).performTextClearance()
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.waitForIdle()

        composeRule.onNode(updateButton()).performClick()
        composeRule.waitForIdle()

        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.onNodeWithText(URL_EMPTY).assertExists()
        composeRule.onQrFieldInput(URL_LABEL).assertIsFocused()
        composeRule.onNode(screenTitle(storedTitle), useUnmergedTree = true).assertExists()
        composeRule.titleInputText() shouldBe editedTitle
    }

    @Test
    fun `TC-2eb55a7d-47e9-48e0-9fea-eaf35d921e80 스캐너를 열 수 없으면 화면에 머무르고 안내한다`() {
        val editedTitle = editedText()
        val detail = Arb.qrDetail().next()
        setScreen(detail = detail, registry = respondingRegistry(isGranted = true), isScannerAvailable = false)
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SCANNER_UNAVAILABLE).assertExists()
        composeRule.titleInputText() shouldBe editedTitle
        composeRule.qrCodeValue() shouldBe detail.value
    }

    @Test
    fun `TC-fa8796bf-d0dd-40d9-8916-5b2738e43cd4 QR 하나에 담을 수 없는 값이 기록된 QR을 값을 줄이지 않고 수정하면 QR 탭에서 첫 입력에 초점을 두고 너무 길다고 알린다`() {
        val storedTitle = Arb.nonBlankString().next()
        val storedValue = "1".repeat(7090)
        val fake = setScreen(detail = QrDetail(title = storedTitle, description = "", value = storedValue))
        every { fake.viewModel.update(detail = any()) } answers { fake.effect.trySend(QrDetailEffect.ValueTooLong) }
        composeRule.onNode(updateButton()).assertDoesNotExist()
        composeRule.onTitleInput().performTextReplacement("학교")
        composeRule.waitForIdle()

        composeRule.onNode(updateButton()).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { fake.viewModel.update(detail = QrDetail(title = "학교", description = "", value = storedValue)) }
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.onNodeWithText(VALUE_TOO_LONG).assertExists()
        composeRule.onQrFieldInput(TEXT_CONTENT_LABEL).assertIsFocused()
        composeRule.onNode(screenTitle(storedTitle), useUnmergedTree = true).assertExists()
        composeRule.titleInputText() shouldBe "학교"
        composeRule.qrTextInputText() shouldBe storedValue
    }

    @Test
    fun `TC-29a2824b-5741-43c9-a8e4-9474ac18c78b 카메라 권한 요청을 허용하면 QR 스캐너를 연다`() {
        val editedTitle = editedText()
        var openScannerCount = 0
        setScreen(registry = respondingRegistry(isGranted = true), openScanner = { openScannerCount += 1 })
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()

        openScannerCount shouldBe 1
        composeRule.onNodeWithText(PERMISSION_DENIED).assertDoesNotExist()
        composeRule.titleInputText() shouldBe editedTitle
    }

    @Test
    fun `TC-29a2824b-5741-43c9-a8e4-9474ac18c78b 카메라 권한이 이미 허용되어 있으면 QR 스캐너를 연다`() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
        var openScannerCount = 0
        val editedTitle = editedText()
        setScreen(registry = respondingRegistry(isGranted = true), openScanner = { openScannerCount += 1 })
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()

        openScannerCount shouldBe 1
        composeRule.titleInputText() shouldBe editedTitle
    }

    @Test
    fun `TC-29a2824b-5741-43c9-a8e4-9474ac18c78b 카메라 권한이 허용되지 않으면 스캐너를 열지 않고 안내를 표시한다`() {
        val editedTitle = editedText()
        var openScannerCount = 0
        setScreen(registry = respondingRegistry(isGranted = false), openScanner = { openScannerCount += 1 })
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()

        openScannerCount shouldBe 0
        composeRule.onNodeWithText(PERMISSION_DENIED).assertExists()
        composeRule.titleInputText() shouldBe editedTitle
    }

    @Test
    fun `TC-3dfc9b71-b8a2-462d-a87b-22aa53d6755f QR 스캐너가 읽은 값을 넘기면 QR 값을 바꾸고 수정 동작을 제공한다`() {
        val storedTitle = Arb.nonBlankString().next()
        val resultEventBus = ResultEventBus()
        val fake = setScreen(detail = QrDetail(title = storedTitle, description = "", value = HELLO), resultEventBus = resultEventBus)

        composeRule.runOnIdle { resultEventBus.sendResult(result = QrScannedResult(value = EXAMPLE_URL)) }
        composeRule.waitForIdle()

        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.selectedFormat() shouldBe URL_LABEL
        composeRule.qrCodeValue() shouldBe EXAMPLE_URL
        composeRule.onMoreMenuItem(UNDO).assertIsEnabled()
        composeRule.onNode(updateButton()).assertExists()
        verify(exactly = 0) { fake.viewModel.update(detail = any()) }
    }

    @Test
    fun `TC-b7d6ac5a-9a5f-40a2-8c32-dff664e6c913 되돌리기는 저장된 QR을 바꾸지 않고 입력만 되돌린다`() {
        val storedTitle = Arb.nonBlankString().next()
        val fake = setScreen(detail = QrDetail(title = storedTitle, description = "", value = HELLO))
        composeRule.selectFormat(formatLabel = FORMAT_LABEL, formatName = WIFI_FORMAT)
        composeRule.onQrFieldInput(NETWORK_NAME_LABEL).performTextInput("home")
        composeRule.waitForIdle()
        composeRule.onNode(updateButton()).assertExists()

        composeRule.onMoreMenuItem(UNDO).performClick()
        composeRule.waitForIdle()

        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.selectedFormat() shouldBe TEXT_FORMAT
        composeRule.qrCodeValue() shouldBe HELLO
        composeRule.onAllNodes(updateButton()).assertCountEquals(0)
        verify(exactly = 0) { fake.viewModel.update(detail = any()) }
    }

    @Test
    fun `TC-0aadb52b-f4a6-4bc0-8a09-5c9199f61191 삭제에 성공하면 확인을 묻지 않고 QrHome 화면으로 돌아간다`() {
        var navigateUpCount = 0
        val detail = Arb.qrDetail().next()
        val fake = setScreen(detail = detail, navigateUp = { navigateUpCount += 1 })
        every { fake.viewModel.delete() } answers { fake.effect.trySend(QrDetailEffect.DeleteSucceeded) }

        listOf(INFO_TAB_INDEX, QR_TAB_INDEX).forEachIndexed { index, tab ->
            fake.reload(detail = detail)
            composeRule.onTitleInput().performTextInput(APPENDED_TEXT)
            composeRule.selectTab(tab)
            composeRule.waitForIdle()

            composeRule.onMoreMenuItem(DELETE).performClick()
            composeRule.waitForIdle()

            composeRule.onAllNodes(isDialog()).assertCountEquals(0)
            verify(exactly = index + 1) { fake.viewModel.delete() }
            navigateUpCount shouldBe index + 1
        }
    }

    @Test
    fun `TC-b92856e6-8878-4d39-a0f2-b7bc32b3e0d3 삭제를 처리하는 동안 진행 상태를 표시하고 입력과 수정을 그대로 실행할 수 있다`() {
        val fake = setScreen()
        composeRule.onTitleInput().performTextInput(APPENDED_TEXT)
        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(isDeleteInProgress = true) }
        composeRule.waitForIdle()

        composeRule.onAllNodes(progressIndicator(), useUnmergedTree = true).assertCountEquals(1)
        composeRule.onTitleInput().performTextInput("3")
        composeRule.onNode(updateButton()).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { fake.viewModel.update(detail = any()) }
    }

    @Test
    fun `TC-ef395c1e-6d9f-4591-b79e-17b19e041cec 저장된 제목이 다른 경로에서 바뀌면 화면 제목만 갱신한다`() {
        val storedTitle = Arb.nonBlankString().next()
        val editedTitle = editedText()
        val otherTitle = otherText()
        val fake = setScreen(detail = QrDetail(title = storedTitle, description = "", value = HELLO))
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.onQrTextInput().performTextReplacement("hi")
        composeRule.waitForIdle()

        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(detail = QrDetail(title = otherTitle, description = "", value = "bye")) }
        composeRule.waitForIdle()

        composeRule.onNode(screenTitle(otherTitle), useUnmergedTree = true).assertExists()
        composeRule.qrTextInputText() shouldBe "hi"
        composeRule.qrCodeValue() shouldBe "hi"
        composeRule.titleInputText() shouldBe editedTitle
    }

    @Test
    fun `TC-ff23013a-f4c3-484d-b4e7-e8207ea7ae8d 뒤로가면 수정하지 않은 채 돌아간다`() {
        var navigateUpCount = 0
        val detail = Arb.qrDetail().next()
        val fake = setScreen(detail = detail, navigateUp = { navigateUpCount += 1 })

        listOf(INFO_TAB_INDEX, QR_TAB_INDEX).forEachIndexed { index, tab ->
            fake.reload(detail = detail)
            composeRule.onTitleInput().performTextInput(APPENDED_TEXT)
            composeRule.selectTab(tab)
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription(NAVIGATE_UP).performClick()
            composeRule.waitForIdle()

            navigateUpCount shouldBe index + 1
        }
        verify(exactly = 0) { fake.viewModel.update(detail = any()) }
    }

    @Test
    fun `TC-9b80a2be-53f8-402e-8554-c1594353bf7e 수정 성공 피드백은 화면이 재생성되면 다시 표시하지 않는다`() {
        val fake = FakeViewModel()
        every { fake.viewModel.update(detail = any()) } answers { fake.effect.trySend(QrDetailEffect.UpdateSucceeded) }
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(viewModel = fake.viewModel) }
        composeRule.onTitleInput().performTextInput(APPENDED_TEXT)
        composeRule.onNode(updateButton()).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(UPDATE_SUCCEEDED).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UPDATE_SUCCEEDED).assertDoesNotExist()
    }

    @Test
    fun `TC-12659fd6-1dcd-439c-8ace-8975bbabbff9 화면이 재생성되어도 입력, 포맷, 탭과 되돌리기 기록을 유지한다`() {
        assertInputRetained()
    }

    @Test
    fun `TC-12659fd6-1dcd-439c-8ace-8975bbabbff9 시스템이 앱을 되살리며 화면을 다시 보여 줘도 입력, 포맷, 탭과 되돌리기 기록을 복원한다`() {
        assertInputRetained()
    }

    @Test
    fun `TC-3d388656-9d46-429c-9229-d050d997a570 앱이 백그라운드에 다녀와도 입력, 포맷, 탭과 되돌리기 기록을 유지한다`() {
        val editedTitle = editedText()
        val fake = FakeViewModel(detail = QrDetail(title = Arb.nonBlankString().next(), description = "", value = HELLO))
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                ScreenContent(viewModel = fake.viewModel)
            }
        }
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.selectFormat(formatLabel = FORMAT_LABEL, formatName = WIFI_FORMAT)
        composeRule.onQrFieldInput(NETWORK_NAME_LABEL).performTextInput("home")
        composeRule.waitForIdle()

        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()

        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.selectedFormat() shouldBe WIFI_FORMAT
        composeRule.onQrFieldInput(NETWORK_NAME_LABEL).editableText() shouldBe "home"
        composeRule.onNode(updateButton()).assertExists()
        composeRule.titleInputText() shouldBe editedTitle
        composeRule.onMoreMenuItem(UNDO).performClick()
        composeRule.waitForIdle()
        composeRule.selectedFormat() shouldBe TEXT_FORMAT
        composeRule.qrTextInputText() shouldBe HELLO
    }

    // 앱을 다시 실행하면 저장해 둔 화면 상태도, 화면 상태를 들고 있던 객체도 없으므로 새 키와 새 인스턴스로 같은 QR의 화면을 다시 구성한다.
    @Test
    fun `TC-c4da1b3a-7069-4be3-a2e4-8f62fa9ae5ea 앱을 다시 실행해 진입하면 수정 중이던 내용을 복원하지 않는다`() {
        val stored = QrDetail(title = Arb.nonBlankString().next(), description = "", value = HELLO)
        val firstLaunch = FakeViewModel(detail = stored)
        var launchCount by mutableIntStateOf(0)
        composeRule.setContent {
            key(launchCount) {
                val fake = remember { if (launchCount == 0) firstLaunch else FakeViewModel(detail = stored).apply { uiState.value = firstLaunch.content() } }

                ScreenContent(viewModel = fake.viewModel)
            }
        }
        composeRule.onTitleInput().performTextReplacement(editedText())
        // 포맷을 바꾸면 QR 값이 통째로 바뀌어 되돌리기 기록이 남는다.
        composeRule.selectFormat(formatLabel = FORMAT_LABEL, formatName = URL_LABEL)
        composeRule.onQrFieldInput(URL_LABEL).performTextInput(EXAMPLE_URL)
        composeRule.waitForIdle()
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.qrCodeValue() shouldBe EXAMPLE_URL
        composeRule.onMoreMenuItem(UNDO).assertIsEnabled()

        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()

        composeRule.isTabSelected(INFO_TAB_INDEX) shouldBe true
        composeRule.onMoreMenuItem(UNDO).assertIsNotEnabled()
        composeRule.qrCodeValue() shouldBe HELLO
        composeRule.titleInputText() shouldBe stored.title
    }

    /**
     * 지도 제공자의 실제 표시 요소는 만들 수 없으므로, 화면이 지도 기능에 지정하는 지점과 지도 위치로 확인한다.
     */
    @Test
    fun `TC-bb6fb994-2c45-4036-8b09-adbcccb134ef 저장된 위치 QR을 열고 QR 탭으로 바꾸면 반영을 기다린 뒤 지도에 그 좌표의 지점을 표시한다`() {
        var map: DiaryMapContentOverrideScope? = null
        val mapContent =
            object : DiaryMapContentOverride {
                @Composable
                override fun DiaryMapContentOverrideScope.MapContent() {
                    map = this
                }
            }
        val fake = FakeViewModel(detail = Arb.qrDetail(value = "geo:37.5665,126.978").next())
        fake.uiState.value = fake.content().copy(defaultProvider = MapProvider.NAVER)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { CompositionLocalProvider(LocalDiaryMapContentOverride provides mapContent) { ScreenContent(viewModel = fake.viewModel) } }
        composeRule.selectTab(QR_TAB_INDEX)

        composeRule.mainClock.advanceTimeBy(REFLECT_DELAY_MILLIS * 2)

        val expected = DiaryMapCoordinate(latitude = 37.5665, longitude = 126.978)
        composeRule.runOnIdle {
            checkNotNull(map).state.spot shouldBe expected
            checkNotNull(map).state.coordinate shouldBe expected
        }
    }

    @Test
    fun `TC-91db2a1b-5095-412a-bc7d-9c1c4387e2ea 저장된 일정 QR이 다른 경로에서 바뀌어도 선택한 일정 포맷과 입력 중이던 일정 기간을 덮어쓰지 않는다`() {
        val stored =
            listOf(
                "BEGIN:VEVENT",
                "SUMMARY:a",
                "DTSTART;VALUE=DATE:20260101",
                "DTEND;VALUE=DATE:20260102",
                "END:VEVENT",
            ).joinToString(separator = "\n")
        val fake = setScreen(detail = Arb.qrDetail(value = stored).next())
        composeRule.selectTab(QR_TAB_INDEX)
        composeRule.onQrFieldInput(EVENT_TITLE_LABEL).performTextReplacement("b")
        composeRule.waitForIdle()
        val edited = composeRule.qrCodeValue()

        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(detail = fake.content().detail.copy(value = stored.replace("20260101", "20270101"))) }
        composeRule.waitForIdle()

        composeRule.qrCodeValue() shouldBe edited
        composeRule.selectedFormat() shouldBe EVENT_FORMAT
        composeRule.onQrFieldInput(EVENT_TITLE_LABEL).editableText() shouldBe "b"
    }

    @Test
    @Config(qualifiers = SCROLLABLE_QUALIFIERS)
    fun `TC-be92bd78-cd2a-4d91-bed7-f7fd54d1a2b5 수정을 처리하는 동안 보고 있던 화면 위치를 유지한다`() {
        val fake = setScreen()
        val scrolledTop = scrollToBottomInput()

        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(isUpdateInProgress = true) }
        composeRule.waitForIdle()
        qrImageTop() shouldBe scrolledTop

        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(isUpdateInProgress = false) }
        composeRule.waitForIdle()
        qrImageTop() shouldBe scrolledTop
    }

    @Test
    @Config(qualifiers = SCROLLABLE_QUALIFIERS)
    fun `TC-be92bd78-cd2a-4d91-bed7-f7fd54d1a2b5 삭제를 처리하는 동안과 삭제가 실패해 화면에 머무를 때 보고 있던 화면 위치를 유지한다`() {
        val fake = setScreen()
        val scrolledTop = scrollToBottomInput()

        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(isDeleteInProgress = true) }
        composeRule.waitForIdle()
        qrImageTop() shouldBe scrolledTop

        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(isDeleteInProgress = false) }
        composeRule.waitForIdle()
        qrImageTop() shouldBe scrolledTop
    }

    @Test
    @Config(qualifiers = SCROLLABLE_QUALIFIERS)
    fun `TC-dc7b484d-5acf-4b7d-be92-e64eaab075d5 저장된 내용이 갱신되어도 보고 있던 화면 위치를 유지한다`() {
        val fake = setScreen()
        val scrolledTop = scrollToBottomInput()

        composeRule.runOnIdle { fake.uiState.value = fake.content().copy(detail = fake.content().detail.copy(title = otherText())) }
        composeRule.waitForIdle()

        qrImageTop() shouldBe scrolledTop
    }

    @Test
    fun `TC-86e2c3ba-303c-4d3a-9b76-30cf6b2830ce 화면이 재생성되면 표시 중이던 권한 안내를 다시 표시하지 않는다`() {
        val fake = FakeViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(viewModel = fake.viewModel, registry = remember { respondingRegistry(isGranted = false) }) }
        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(PERMISSION_DENIED).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(PERMISSION_DENIED).assertDoesNotExist()
    }

    @Test
    fun `TC-b303ad62-7ee4-428e-9618-b54fec12537b 화면이 재생성되면 표시 중이던 QR 스캔을 열 수 없다는 안내를 다시 표시하지 않는다`() {
        val fake = FakeViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            ScreenContent(viewModel = fake.viewModel, registry = remember { respondingRegistry(isGranted = true) }, isScannerAvailable = false)
        }
        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(SCANNER_UNAVAILABLE).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SCANNER_UNAVAILABLE).assertDoesNotExist()
    }

    @Test
    fun `TC-80e65f64-7c2a-4787-85a9-4455b469c611 권한 요청에 응답하기 전에 화면이 재생성되어도 허용 응답을 반영한다`() {
        assertResponseAppliedAfterRecreation(isGranted = true)
    }

    @Test
    fun `TC-80e65f64-7c2a-4787-85a9-4455b469c611 권한 요청에 응답하기 전에 화면이 재생성되어도 거부 응답을 반영한다`() {
        assertResponseAppliedAfterRecreation(isGranted = false)
    }

    @Test
    fun `TC-46fa5788-c078-449b-bef3-b5f3064e6ed9 TC-e950c031-08dd-41ed-8f03-98bfbf6658c9 QrDetail에서 권한이 없으면 QR 스캔 시작을 선택할 때마다 카메라 권한 요청을 시작한다`() {
        val input = slot<Any>()
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), capture(input), any()) } answers {
            registry.dispatchResult(firstArg<Int>(), mapOf(Manifest.permission.CAMERA to false))
        }
        setScreen(registry = registry)

        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()
        verify(exactly = 1) { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) }
        (input.captured as Array<*>).toList() shouldContainExactly listOf(Manifest.permission.CAMERA)

        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()
        verify(exactly = 2) { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) }
    }

    @Test
    fun `TC-4d7879d4-4b73-465f-ac2f-8ca0905c0017 QrDetail에서 카메라 권한이 이미 허용되어 있으면 요청이 시작되지 않는다`() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
        val registry = respondingRegistry(isGranted = true)
        setScreen(registry = registry)

        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()

        verify(exactly = 0) { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) }
    }

    @Test
    fun `TC-e6b4c026-fd1b-415d-845c-31ce485cd49c QrDetail 화면이 표시되는 것만으로는 요청하지 않는다`() {
        val registry = respondingRegistry(isGranted = false)
        setScreen(registry = registry)

        verify(exactly = 0) { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) }
    }

    private fun assertInputRetained() {
        val storedTitle = Arb.nonBlankString().next()
        val editedTitle = editedText()
        val fake = FakeViewModel(detail = QrDetail(title = storedTitle, description = "", value = HELLO))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(viewModel = fake.viewModel) }
        composeRule.onTitleInput().performTextReplacement(editedTitle)
        composeRule.selectFormat(formatLabel = FORMAT_LABEL, formatName = WIFI_FORMAT)
        composeRule.onQrFieldInput(NETWORK_NAME_LABEL).performTextInput("home")
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.onQrFieldInput(NETWORK_NAME_LABEL).editableText() shouldBe "home"
        composeRule.onNode(updateButton()).assertExists()
        composeRule.titleInputText() shouldBe editedTitle
        composeRule.onMoreMenuItem(UNDO).performClick()
        composeRule.waitForIdle()
        composeRule.qrTextInputText() shouldBe HELLO
    }

    private fun SemanticsNodeInteractionsProvider.buttonNameList(): List<String> =
        onAllNodes(hasClickAction() and !hasSetTextAction())
            .fetchSemanticsNodes()
            .map { node ->
                node.config
                    .getOrNull(SemanticsProperties.ContentDescription)
                    ?.joinToString()
                    .orEmpty()
            }

    private fun assertResponseAppliedAfterRecreation(isGranted: Boolean) {
        val requestCode = slot<Int>()
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(capture(requestCode), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } just runs
        var openScannerCount = 0
        val fake = FakeViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { ScreenContent(viewModel = fake.viewModel, registry = registry, openScanner = { openScannerCount += 1 }) }
        composeRule.onNodeWithContentDescription(SCAN).performClick()
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            if (isGranted) shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
            registry.dispatchResult(requestCode.captured, mapOf(Manifest.permission.CAMERA to isGranted))
        }
        composeRule.waitForIdle()

        verify(exactly = 1) { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) }
        if (isGranted) {
            openScannerCount shouldBe 1
            composeRule.onNodeWithText(PERMISSION_DENIED).assertDoesNotExist()
        } else {
            openScannerCount shouldBe 0
            composeRule.onNodeWithText(PERMISSION_DENIED).assertExists()
        }
    }

    private fun qrImageTop(): Float =
        composeRule
            .onNode(SemanticsMatcher.keyIsDefined(QrCodeValueKey), useUnmergedTree = true)
            .fetchSemanticsNode()
            .positionInRoot.y

    // 본문을 끝까지 스크롤하고 실제로 화면 위치가 옮겨졌는지 확인한 뒤 옮겨진 위치를 돌려준다.
    private fun scrollToBottomInput(): Float {
        val top = qrImageTop()
        composeRule.onDescriptionInput().performScrollTo()
        composeRule.waitForIdle()

        return qrImageTop().also { scrolledTop -> scrolledTop shouldBeLessThan top }
    }

    private fun SemanticsNodeInteractionsProvider.selectedFormat(): String = onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList)).editableText()

    private fun setScreen(
        detail: QrDetail = Arb.qrDetail().next(),
        registry: ActivityResultRegistry = respondingRegistry(isGranted = false),
        navigateUp: () -> Unit = {},
        openScanner: () -> Unit = {},
        resultEventBus: ResultEventBus = ResultEventBus(),
        isScannerAvailable: Boolean = true,
    ): FakeViewModel {
        val fake = FakeViewModel(detail = detail)
        composeRule.setContent {
            ScreenContent(
                viewModel = fake.viewModel,
                registry = registry,
                navigateUp = navigateUp,
                openScanner = openScanner,
                resultEventBus = resultEventBus,
                isScannerAvailable = isScannerAvailable,
            )
        }
        composeRule.waitForIdle()

        return fake
    }

    // 다른 QR을 조회한 것처럼 식별자를 바꿔 입력을 저장된 내용으로 다시 채운다.
    private fun FakeViewModel.reload(detail: QrDetail) {
        composeRule.runOnIdle { uiState.value = QrDetailUiState.Content(id = Arb.kotlinUuid().next(), detail = detail) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun ScreenContent(
        viewModel: QrDetailViewModel,
        registry: ActivityResultRegistry = remember { respondingRegistry(isGranted = false) },
        navigateUp: () -> Unit = {},
        openScanner: () -> Unit = {},
        resultEventBus: ResultEventBus = remember { ResultEventBus() },
        isScannerAvailable: Boolean = true,
    ) {
        val registryOwner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = registry
            }

        DiaryTheme {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                QrDetailScreen(
                    navigateUp = navigateUp,
                    scanner = remember { qrScanner(isAvailable = isScannerAvailable, onStart = openScanner) },
                    permissionManager = rememberPermissionManager(),
                    qrActionLauncherFactory = remember { AndroidQrActionLauncherFactory() },
                    contentSharerFactory = remember { testContentSharerFactory() },
                    qrCodePngEncoder = remember { testQrCodePngEncoder() },
                    resultEventBus = resultEventBus,
                    componentVisibleProvider = { QrDetailScaffoldComponentVisible() },
                    qrViewModel = viewModel,
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    tagViewModel = detailTagScreenTestViewModel(),
                )
            }
        }
    }

    private fun respondingRegistry(isGranted: Boolean): ActivityResultRegistry {
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } answers {
            if (isGranted) shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
            registry.dispatchResult(firstArg<Int>(), mapOf(Manifest.permission.CAMERA to isGranted))
        }

        return registry
    }

    private class FakeViewModel(
        detail: QrDetail = Arb.qrDetail().next(),
    ) {
        val uiState = MutableStateFlow<QrDetailUiState>(QrDetailUiState.Content(id = Arb.kotlinUuid().next(), detail = detail))
        val effect = Channel<QrDetailEffect>(capacity = Channel.BUFFERED)
        val viewModel: QrDetailViewModel =
            mockk<QrDetailViewModel>(relaxed = true).apply {
                every { uiState } returns this@FakeViewModel.uiState
                every { effect } returns this@FakeViewModel.effect.receiveAsFlow()
                stubScanWaiting()
            }

        fun content(): QrDetailUiState.Content = uiState.value as QrDetailUiState.Content
    }

    private data class FillCase(
        val value: String,
        val format: String,
        val fieldList: List<Pair<String, String>>,
    )

    private companion object {
        const val HELLO = "hello"
        const val EXAMPLE_URL = "https://example.com"
        const val NETWORK_NAME_LABEL = "네트워크 이름"
        const val WIFI_FORMAT = "Wi-Fi"
        const val URL_LABEL = "URL"
        const val TEXT_FORMAT = "텍스트"
        const val EVENT_TITLE_LABEL = "일정 제목"
        const val EVENT_FORMAT = "일정"
        const val APPENDED_TEXT = "2"
        const val REFLECT_DELAY_MILLIS = 200L

        const val NAVIGATE_UP = "뒤로가기"
        const val SHARE = "공유"
        const val UNDO = "되돌리기"
        const val SCAN = "QR 스캔"
        const val DELETE = "QR 삭제"
        const val UPDATE = "QR 수정"
        const val INFO_TAB = "정보"
        const val QR_TAB = "QR"
        const val LOADING = "QR 불러오는 중"
        const val FORMAT_LABEL = "포맷"
        const val UPDATE_SUCCEEDED = "QR이 수정되었습니다."
        const val URL_EMPTY = "URL을 입력해 주세요."
        const val VALUE_TOO_LONG = "QR 하나에 담기에는 QR 내용이 너무 깁니다. 줄여 주세요."
        const val TEXT_CONTENT_LABEL = "내용"
        const val CONTACT_ADDRESS_LABEL = "주소"
        const val TOO_LONG_NUMERIC_LENGTH = 7100
        const val TOO_LONG_KOREAN_LENGTH = 1000
        const val TOO_LONG_SSID_LENGTH = 3000
        const val HIDDEN_NETWORK_LABEL = "숨겨진 네트워크"

        // 제목 입력과 설명 입력이 각자 갖는 지우기 버튼과 설명 입력의 입력·미리보기 전환이다.
        const val TAG_INPUT_LABEL = "태그 선택"
        val INFO_INPUT_CONTROL_LIST: List<String> = listOf("지우기", "지우기", "입력", "미리보기")
        const val SCROLLABLE_QUALIFIERS = "ko-w480dp-h480dp"
        const val PERMISSION_DENIED = "카메라 권한을 허용해야 QR을 스캔할 수 있습니다."
        const val SCANNER_UNAVAILABLE = "이 기기에서는 QR 스캔을 열 수 없습니다."

        fun editedText(): String = "edited-" + Arb.nonBlankString().next()

        fun otherText(): String = "other-" + Arb.nonBlankString().next()

        fun updateButton(): SemanticsMatcher = hasClickAction() and hasContentDescription(UPDATE)

        fun screenTitle(title: String): SemanticsMatcher = hasText(title) and !hasSetTextAction()

        fun progressIndicator(): SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
    }
}

private data class DeletionCase(
    val value: String,
    val label: String,
    val before: String,
    val after: String,
)
