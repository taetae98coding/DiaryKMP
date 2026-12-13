package io.github.taetae98coding.diary.feature.qr.ui.add

import android.Manifest
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextRange
import androidx.navigation3.runtime.result.ResultEventBus
import io.github.taetae98coding.diary.compose.permission.rememberPermissionManager
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.github.taetae98coding.diary.feature.qr.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.qr.ui.addTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.qr.ui.scan.QrScannedResult
import io.github.taetae98coding.diary.feature.qr.ui.scan.qrScanner
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.CapturingSlot
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import io.mockk.slot
import io.mockk.spyk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class QrAddScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-109f4d48-f4cb-4757-b46d-a3db90ec8765 뒤로가기를 선택하면 QrHome 화면으로 돌아간다`() {
        var navigateUpCount = 0
        setQrAddScreen(
            registry = respondingRegistry(isGranted = false),
            navigateUp = { navigateUpCount += 1 },
        )

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 1
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-1f4e8b58-5a2d-4acc-84b5-405bc05b2584 카메라 권한이 이미 허용되어 있으면 QR 스캐너를 연다`() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
        val registry = respondingRegistry(isGranted = true)
        var openScannerCount = 0
        setQrAddScreen(
            registry = registry,
            openScanner = { openScannerCount += 1 },
        )

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 0)
        openScannerCount shouldBe 1
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-1f4e8b58-5a2d-4acc-84b5-405bc05b2584 카메라 권한 요청을 허용하면 QR 스캐너를 연다`() {
        val registry = respondingRegistry(isGranted = true)
        var openScannerCount = 0
        setQrAddScreen(
            registry = registry,
            openScanner = { openScannerCount += 1 },
        )

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 1)
        openScannerCount shouldBe 1
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-17c6fa27-e39b-491c-b584-ed87d716dadf 카메라 권한이 허용되지 않으면 화면에 머무르고 권한 안내를 표시한다`() {
        var openScannerCount = 0
        setQrAddScreen(
            registry = respondingRegistry(isGranted = false),
            openScanner = { openScannerCount += 1 },
        )
        val detail = Arb.qrDetail(description = "description-${Arb.string().next()}").next()
        composeRule.onTitleInput().performTextInput(detail.title)
        composeRule.onDescriptionInput().performTextInput(detail.description)
        composeRule.onQrTextInput().performTextInput(detail.value)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        openScannerCount shouldBe 0
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertExists()
        composeRule.isTabSelected(QR_TAB_INDEX) shouldBe true
        composeRule.onNode(hasText(KOREAN_FORMAT_LABEL) and hasClickAction()).editableText() shouldBe KOREAN_TEXT_FORMAT_NAME
        composeRule.titleInputText() shouldBe detail.title
        composeRule.descriptionInputText() shouldBe detail.description
        composeRule.qrTextInputText() shouldBe detail.value
    }

    @Test
    @Config(qualifiers = "ko")
    fun `권한 안내가 보이는 동안 추가 결과가 나오면 즉시 새 피드백으로 바꾼다`() {
        composeRule.setContent {
            QrAddScreenContent(
                registry = respondingRegistry(isGranted = false),
                viewModel = remember { effectViewModel(effect = QrAddEffect.AddSucceeded) },
            )
        }
        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertExists()

        composeRule.onNodeWithContentDescription(KOREAN_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(KOREAN_ADD_SUCCEEDED_MESSAGE).assertExists()
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertDoesNotExist()
    }

    @Test
    fun `TC-e1081d6e-3f9a-4da8-8f77-a928430ef54a 권한 요청에 응답하기 전에는 다시 선택해도 새 요청을 시작하지 않는다`() {
        val requestCode = slot<Int>()
        val registry = pendingRegistry(requestCode = requestCode)
        var openScannerCount = 0
        setQrAddScreen(
            registry = registry,
            openScanner = { openScannerCount += 1 },
        )

        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.runOnIdle { registry.respond(requestCode = requestCode.captured, isGranted = true) }
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 1)
        openScannerCount shouldBe 1
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-fa682ad7-a53c-4a27-95fa-ff7516508916 권한 요청에 응답한 뒤에는 다시 선택할 수 있다`() {
        val registry = respondingRegistry(isGranted = false)
        setQrAddScreen(registry = registry)

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertExists()
        composeRule.mainClock.advanceTimeBy(SNACKBAR_DISMISS_WAIT_MILLIS)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 2)
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertExists()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-ce75e92f-b7fa-4aba-b895-665a3360817e 화면이 재생성되면 표시 중이던 권한 안내를 다시 표시하지 않는다`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            QrAddScreenContent(registry = respondingRegistry(isGranted = false))
        }

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-fdd7150a-db10-48d2-88cb-73557e638512 화면이 재생성되면 표시 중이던 QR 스캔을 열 수 없다는 안내를 다시 표시하지 않는다`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            QrAddScreenContent(registry = respondingRegistry(isGranted = true), isScannerAvailable = false)
        }

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(KOREAN_SCANNER_UNAVAILABLE_MESSAGE).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(KOREAN_SCANNER_UNAVAILABLE_MESSAGE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-40660b80-8572-44d5-a597-1be94e438bb0 권한 요청을 기다리는 동안 화면이 재생성되어도 허용 응답을 반영한다`() {
        assertResponseAppliedAfterRecreation(isGranted = true)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-40660b80-8572-44d5-a597-1be94e438bb0 권한 요청을 기다리는 동안 화면이 재생성되어도 거부 응답을 반영한다`() {
        assertResponseAppliedAfterRecreation(isGranted = false)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-2eb55a7d-47e9-48e0-9fea-eaf35d921e80 스캐너를 열 수 없으면 화면에 머무르고 안내한다`() {
        setQrAddScreen(registry = respondingRegistry(isGranted = true), isScannerAvailable = false)
        val detail = Arb.qrDetail(description = "description-${Arb.string().next()}").next()
        composeRule.onTitleInput().performTextInput(detail.title)
        composeRule.onQrTextInput().performTextInput(detail.value)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(KOREAN_SCANNER_UNAVAILABLE_MESSAGE).assertExists()
        composeRule.titleInputText() shouldBe detail.title
        composeRule.onQrTextInput().editableText() shouldBe detail.value
    }

    @Test
    fun `TC-46fa5788-c078-449b-bef3-b5f3064e6ed9 카메라 권한이 허용되어 있지 않으면 QR 스캔 시작 시 시스템 카메라 권한 요청이 시작된다`() {
        val input = slot<Any>()
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), capture(input), any()) } answers {
            registry.respond(requestCode = firstArg(), isGranted = false)
        }
        setQrAddScreen(registry = registry)

        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 1)
        (input.captured as Array<*>).toList() shouldContainExactly listOf(Manifest.permission.CAMERA)
    }

    @Test
    fun `TC-4d7879d4-4b73-465f-ac2f-8ca0905c0017 카메라 권한이 이미 허용되어 있으면 요청이 시작되지 않는다`() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
        val registry = respondingRegistry(isGranted = true)
        setQrAddScreen(registry = registry)

        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 0)
    }

    @Test
    fun `TC-e950c031-08dd-41ed-8f03-98bfbf6658c9 QR 스캔 시작을 선택할 때마다 요청 조건을 다시 확인한다`() {
        val registry = respondingRegistry(isGranted = false)
        setQrAddScreen(registry = registry)

        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 2)
    }

    @Test
    fun `TC-e6b4c026-fd1b-415d-845c-31ce485cd49c QrAdd 화면이 표시되는 것만으로는 요청하지 않는다`() {
        val registry = respondingRegistry(isGranted = false)
        setQrAddScreen(registry = registry)
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 0)
    }

    @Test
    fun `스캔 결과로 값을 바꾸면 입력 커서를 값의 끝에 둔다`() {
        val value = Arb.qrDetail().next().value
        val resultEventBus = ResultEventBus()
        setQrAddScreen(
            registry = respondingRegistry(isGranted = true),
            resultEventBus = resultEventBus,
        )

        composeRule.runOnIdle { resultEventBus.sendResult(result = QrScannedResult(value = value)) }
        composeRule.waitForIdle()

        composeRule
            .onQrTextInput()
            .fetchSemanticsNode()
            .config[SemanticsProperties.TextSelectionRange] shouldBe TextRange(value.length)
    }

    // ViewModel은 화면 재생성보다 오래 남으므로 화면 밖에서 한 번 만든다.
    private fun assertResponseAppliedAfterRecreation(isGranted: Boolean) {
        val requestCode = slot<Int>()
        val registry = pendingRegistry(requestCode = requestCode)
        val viewModel = screenTestViewModel()
        var openScannerCount = 0
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            QrAddScreenContent(
                registry = registry,
                openScanner = { openScannerCount += 1 },
                viewModel = viewModel,
            )
        }

        composeRule.onNodeWithContentDescription(KOREAN_SCAN_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.runOnIdle { registry.respond(requestCode = requestCode.captured, isGranted = isGranted) }
        composeRule.waitForIdle()

        registry.verifyLaunchCount(count = 1)
        if (isGranted) {
            openScannerCount shouldBe 1
            composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertDoesNotExist()
        } else {
            openScannerCount shouldBe 0
            composeRule.onNodeWithText(KOREAN_PERMISSION_DENIED_MESSAGE).assertExists()
        }
    }

    private fun setQrAddScreen(
        registry: ActivityResultRegistry,
        navigateUp: () -> Unit = {},
        openScanner: () -> Unit = {},
        resultEventBus: ResultEventBus = ResultEventBus(),
        isScannerAvailable: Boolean = true,
    ) {
        composeRule.setContent {
            QrAddScreenContent(
                registry = registry,
                navigateUp = navigateUp,
                openScanner = openScanner,
                resultEventBus = resultEventBus,
                isScannerAvailable = isScannerAvailable,
            )
        }
    }

    @Composable
    private fun QrAddScreenContent(
        registry: ActivityResultRegistry,
        navigateUp: () -> Unit = {},
        openScanner: () -> Unit = {},
        resultEventBus: ResultEventBus = remember { ResultEventBus() },
        viewModel: QrAddViewModel = remember { screenTestViewModel() },
        isScannerAvailable: Boolean = true,
    ) {
        val registryOwner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = registry
            }

        DiaryTheme {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                QrAddScreen(
                    isEntryFocusRequested = true,
                    navigateUp = navigateUp,
                    scanner = remember { qrScanner(isAvailable = isScannerAvailable, onStart = openScanner) },
                    permissionManager = rememberPermissionManager(),
                    resultEventBus = resultEventBus,
                    componentVisibleProvider = { QrAddScaffoldComponentVisible() },
                    addViewModel = viewModel,
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    tagViewModel = addTagScreenTestViewModel(),
                )
            }
        }
    }

    private fun respondingRegistry(isGranted: Boolean): ActivityResultRegistry {
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } answers {
            registry.respond(requestCode = firstArg(), isGranted = isGranted)
        }

        return registry
    }

    private fun pendingRegistry(requestCode: CapturingSlot<Int>): ActivityResultRegistry {
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(capture(requestCode), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } just runs

        return registry
    }

    private fun ActivityResultRegistry.verifyLaunchCount(count: Int) {
        verify(exactly = count) { onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) }
    }

    // 실제 시스템은 허용 응답과 함께 권한 상태도 바꾸므로 조회 결과가 응답을 따라가게 한다.
    private fun ActivityResultRegistry.respond(
        requestCode: Int,
        isGranted: Boolean,
    ) {
        if (isGranted) {
            shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
        }

        dispatchResult(requestCode, mapOf(Manifest.permission.CAMERA to isGranted))
    }

    public companion object {
        private const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        private const val DEFAULT_SCAN_DESCRIPTION = "Scan QR code"
        private const val KOREAN_SCAN_DESCRIPTION = "QR 스캔"
        private const val KOREAN_ADD_DESCRIPTION = "QR 추가"
        private const val KOREAN_FORMAT_LABEL = "포맷"
        private const val KOREAN_TEXT_FORMAT_NAME = "텍스트"
        private const val KOREAN_ADD_SUCCEEDED_MESSAGE = "QR이 추가되었습니다."
        private const val SNACKBAR_DISMISS_WAIT_MILLIS = 10_000L
        private const val KOREAN_SCANNER_UNAVAILABLE_MESSAGE = "이 기기에서는 QR 스캔을 열 수 없습니다."
        private const val KOREAN_PERMISSION_DENIED_MESSAGE = "카메라 권한을 허용해야 QR을 스캔할 수 있습니다."
    }
}
