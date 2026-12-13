package io.github.taetae98coding.diary.feature.qr.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.result.ResultEventBus
import io.github.taetae98coding.diary.compose.permission.rememberPermissionManager
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.qr.QrDetail
import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.github.taetae98coding.diary.domain.qr.exception.QrTitleBlankException
import io.github.taetae98coding.diary.domain.qr.exception.QrValueEmptyException
import io.github.taetae98coding.diary.domain.qr.usecase.AddQrUseCase
import io.github.taetae98coding.diary.feature.qr.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.qr.ui.addTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.qr.ui.scan.qrScanner
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class QrAddScreenAddTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-cdf3faae-47e3-4927-a8b2-a9442ffe1aef 처음 들어오면 제목과 설명이 비어 있고 제목 입력에 초점이 있다`() {
        setQrAddScreen(viewModel = screenTestViewModel())

        composeRule.isTabSelected(INFO_TAB_INDEX) shouldBe true
        composeRule.titleInputText() shouldBe ""
        composeRule.descriptionInputText() shouldBe ""
        composeRule.onTitleInput().assertIsFocused()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-9da64d2c-eed0-4581-a0f8-fe353d09136e 제목, 설명, 값이 모두 있으면 추가에 성공하고 성공 피드백을 제공한다`() {
        assertAddSucceededMessage(description = "description-${Arb.string().next()}")
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-9da64d2c-eed0-4581-a0f8-fe353d09136e 설명이 비어 있어도 추가에 성공하고 성공 피드백을 제공한다`() {
        assertAddSucceededMessage(description = "")
    }

    @Test
    fun `TC-9da64d2c-eed0-4581-a0f8-fe353d09136e 기본 환경에서 추가 성공 피드백을 제공한다`() {
        setQrAddScreen(viewModel = effectViewModel(effect = QrAddEffect.AddSucceeded))

        clickAdd()

        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED_MESSAGE).assertExists()
    }

    @Test
    fun `TC-018763b3-6a0e-4132-b201-64d8ed5b8b6d 저장에 실패하면 안내 없이 작성 내용을 유지하고 진행 상태만 해제한다`() {
        val useCase = mockk<AddQrUseCase>()
        val detail = Arb.qrDetail().next()
        coEvery { useCase(parameter = any()) } returns Result.failure(IllegalStateException(Arb.string().next()))
        setQrAddScreen(viewModel = qrAddViewModel(addQrUseCase = useCase))
        fillInput(title = detail.title, description = detail.description, value = detail.value)

        clickAdd()

        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_TITLE_BLANK_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_VALUE_EMPTY_MESSAGE).assertDoesNotExist()
        composeRule.titleInputText() shouldBe detail.title
        composeRule.descriptionInputText() shouldBe detail.description
        composeRule.qrTextInputText() shouldBe detail.value
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true).assertDoesNotExist()

        clickAdd()

        coVerify(exactly = 2) { useCase(parameter = AddQrUseCase.Parameter(detail = detail, tagIdSet = emptySet())) }
    }

    @Test
    fun `TC-5f937b99-9ad9-40b8-9ef5-7bec5e9cfadf 제목이 공백이면 작성 내용은 유지된다`() {
        assertInputRetained(title = " ", description = Arb.qrDetail().next().description, value = Arb.qrDetail().next().value, exception = QrTitleBlankException())
    }

    @Test
    fun `TC-5f937b99-9ad9-40b8-9ef5-7bec5e9cfadf 값이 비어 있으면 작성 내용은 유지된다`() {
        assertInputRetained(title = Arb.qrDetail().next().title, description = Arb.qrDetail().next().description, value = "", exception = QrValueEmptyException())
    }

    @Test
    fun `추가를 실행하면 입력한 제목, 설명과 값을 그대로 전달한다`() {
        val viewModel = screenTestViewModel()
        setQrAddScreen(viewModel = viewModel)
        val detail =
            QrDetail(
                title = "  ${Arb.qrDetail().next().title}  ",
                description = " ${Arb.qrDetail().next().description}\n",
                value = " ${Arb.qrDetail().next().value}\n${Arb.qrDetail().next().value} ",
            )
        fillInput(title = detail.title, description = detail.description, value = detail.value)

        clickAdd()

        verify(exactly = 1) { viewModel.add(detail = detail, tagIdSet = emptySet()) }
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-cdefd908-e5c4-4fd9-9633-93186422b2df 화면이 재생성되면 표시 중이던 추가 성공 피드백을 다시 표시하지 않는다`() {
        assertFeedbackNotShownAfterRestore(result = Result.success(Arb.kotlinUuid().next()), message = KOREAN_ADD_SUCCEEDED_MESSAGE)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-cdefd908-e5c4-4fd9-9633-93186422b2df 화면이 재생성되면 표시 중이던 제목 입력 안내를 다시 표시하지 않는다`() {
        assertFeedbackNotShownAfterRestore(result = Result.failure(QrTitleBlankException()), message = KOREAN_TITLE_BLANK_MESSAGE)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-cdefd908-e5c4-4fd9-9633-93186422b2df 화면이 재생성되면 표시 중이던 QR 값 입력 안내를 다시 표시하지 않는다`() {
        assertFeedbackNotShownAfterRestore(result = Result.failure(QrValueEmptyException()), message = KOREAN_VALUE_EMPTY_MESSAGE)
    }

    private fun assertFeedbackNotShownAfterRestore(
        result: Result<Uuid>,
        message: String,
    ) {
        val useCase = mockk<AddQrUseCase>()
        coEvery { useCase(parameter = any()) } returns result
        val viewModel = qrAddViewModel(addQrUseCase = useCase)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { QrAddScreenContent(viewModel = viewModel) }
        composeRule.onNodeWithContentDescription(KOREAN_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(message).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(message).assertDoesNotExist()
    }

    private fun assertAddSucceededMessage(description: String) {
        val useCase = mockk<AddQrUseCase>()
        val detail = Arb.qrDetail(description = description).next()
        coEvery { useCase(parameter = any()) } returns Result.success(Arb.kotlinUuid().next())
        setQrAddScreen(viewModel = qrAddViewModel(addQrUseCase = useCase))
        fillInput(title = detail.title, description = detail.description, value = detail.value)

        composeRule.onNodeWithContentDescription(KOREAN_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(KOREAN_ADD_SUCCEEDED_MESSAGE).assertExists()
        coVerify(exactly = 1) { useCase(parameter = AddQrUseCase.Parameter(detail = detail, tagIdSet = emptySet())) }
    }

    private fun assertInputRetained(
        title: String,
        description: String,
        value: String,
        exception: Throwable,
    ) {
        val useCase = mockk<AddQrUseCase>()
        coEvery { useCase(parameter = any()) } returns Result.failure(exception)
        setQrAddScreen(viewModel = qrAddViewModel(addQrUseCase = useCase))
        fillInput(title = title, description = description, value = value)

        clickAdd()

        composeRule.titleInputText() shouldBe title
        composeRule.descriptionInputText() shouldBe description
        composeRule.qrTextInputText() shouldBe value
        composeRule.qrCodeValue() shouldBe value
    }

    private fun fillInput(
        title: String,
        description: String,
        value: String,
    ) {
        if (title.isNotEmpty()) composeRule.onTitleInput().performTextInput(title)
        if (description.isNotEmpty()) composeRule.onDescriptionInput().performTextInput(description)
        if (value.isNotEmpty()) composeRule.onQrTextInput().performTextInput(value)
        composeRule.waitForIdle()
    }

    private fun clickAdd() {
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()
    }

    private fun setQrAddScreen(viewModel: QrAddViewModel) {
        composeRule.setContent { QrAddScreenContent(viewModel = viewModel) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun QrAddScreenContent(viewModel: QrAddViewModel) {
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

    private companion object {
        const val DEFAULT_TITLE = "Add QR code"
        const val DEFAULT_ADD_DESCRIPTION = "Add QR code"
        const val KOREAN_ADD_DESCRIPTION = "QR 추가"
        const val DEFAULT_ADD_SUCCEEDED_MESSAGE = "QR code added."
        const val KOREAN_ADD_SUCCEEDED_MESSAGE = "QR이 추가되었습니다."
        const val DEFAULT_TITLE_BLANK_MESSAGE = "Please enter a title."
        const val KOREAN_TITLE_BLANK_MESSAGE = "제목을 입력해 주세요."
        const val DEFAULT_VALUE_EMPTY_MESSAGE = "Please enter the text."
        const val KOREAN_VALUE_EMPTY_MESSAGE = "내용을 입력해 주세요."
    }
}
