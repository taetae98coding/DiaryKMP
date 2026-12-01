package io.github.taetae98coding.diary.feature.memo.ui.gemini

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import io.github.taetae98coding.diary.core.model.memo.MemoDraft
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.feature.memo.ui.TEST_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScreen
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScreenTestTheme
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddScreenViewModels
import io.github.taetae98coding.diary.feature.memo.ui.add.screenTestRealViewModel
import io.github.taetae98coding.diary.feature.memo.ui.add.screenTestViewModel
import io.github.taetae98coding.diary.feature.memo.ui.closeDialogByBack
import io.github.taetae98coding.diary.feature.memo.ui.contact.testContact
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlacePickerMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.testPlace
import io.github.taetae98coding.diary.feature.memo.ui.web.testWeb
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.localDateRange
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoGeminiScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-26885e8c-431a-4b1a-a6b5-1dd7f4dbd92e 반영은 태그, 대표 태그, 웹, 장소, 연락처 선택을 바꾸지 않는다`() {
        val tag = Arb.tag(title = "태그 ${Arb.nonBlankString().next()}", isFinished = false).next()
        val web = testWeb(title = "웹 ${Arb.nonBlankString().next()}")
        val contact = testContact(name = "연락처 ${Arb.nonBlankString().next()}")
        val place = testPlace(title = "장소 ${Arb.nonBlankString().next()}")
        val viewModels =
            screenTestRealViewModel(
                initialPrimaryTagId = tag.id,
                initialWebId = web.id,
                initialContactId = contact.contact.id,
                initialPlaceId = place.id,
                tagList = listOf(tag),
                webList = listOf(web),
                contactList = listOf(contact),
                placeList = listOf(place),
            )
        val geminiUiState = MutableStateFlow(MemoGeminiUiState())
        val geminiViewModel = screenTestGeminiViewModel(uiState = geminiUiState)
        setMemoAddScreen(viewModels = viewModels, geminiViewModel = geminiViewModel)
        composeRule.waitForIdle()
        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.RESULT, draft = createDraft())
        composeRule.waitForIdle()
        val tagSelection = composeRule.runOnIdle { viewModels.tagViewModel.currentSelection() }

        listOf(TITLE_LABEL, DESCRIPTION_LABEL, DATE_TIME_LABEL).forEach { label ->
            composeRule.onNodeWithContentDescription("Apply $label").performClick()
            composeRule.waitForIdle()
        }

        composeRule.runOnIdle {
            viewModels.tagViewModel.currentSelection() shouldBe tagSelection
            viewModels.tagViewModel.currentSelection().primaryTagId shouldBe tag.id
            viewModels.webViewModel.currentSelection().webIdSet shouldBe setOf(web.id)
            viewModels.contactViewModel.currentSelection().contactIdSet shouldBe setOf(contact.contact.id)
            viewModels.placeViewModel.currentSelection().placeIdSet shouldBe setOf(place.id)
        }
        verify(exactly = 3) { geminiViewModel.markApplied(any()) }
    }

    @Test
    fun `TC-9894e927-3088-46f9-a93c-a08442275b4e 도우미가 열려 있는 동안 뒤로가기를 하면 화면을 떠나지 않고 도우미만 닫힌다`() {
        var navigateUpCount = 0
        val geminiUiState = MutableStateFlow(MemoGeminiUiState())
        val geminiViewModel = screenTestGeminiViewModel(uiState = geminiUiState)
        setMemoAddScreen(
            viewModels = screenTestViewModel(),
            geminiViewModel = geminiViewModel,
            navigateUp = { navigateUpCount += 1 },
        )
        composeRule.waitForIdle()
        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.PROMPT)
        composeRule.waitForIdle()

        composeRule.onNode(hasText(PROMPT_LABEL) and hasAnyAncestor(isDialog())).assertExists()

        composeRule.closeDialogByBack()

        verify(exactly = 1) { geminiViewModel.close() }
        navigateUpCount shouldBe 0
    }

    @Test
    fun `TC-b3f1024f-8715-4737-8392-c8d2c2b4dedb 도우미가 열려 있는 동안 단축키는 메모를 추가하지 않는다`() {
        val viewModels = screenTestViewModel()
        val geminiUiState = MutableStateFlow(MemoGeminiUiState())
        val geminiViewModel = screenTestGeminiViewModel(uiState = geminiUiState)
        setMemoAddScreen(viewModels = viewModels, geminiViewModel = geminiViewModel)
        writePrompt(geminiUiState = geminiUiState, memoText = memoText(), prompt = promptText())

        composeRule.onNode(promptInput).performKeyInput {
            keyDown(Key.MetaLeft)
            keyDown(Key.Enter)
            keyUp(Key.Enter)
            keyUp(Key.MetaLeft)
        }
        composeRule.waitForIdle()

        verify(exactly = 0) { viewModels.viewModel.add(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `TC-9bd9cf15-aeb8-4f21-ad73-2e0b0bd4614c 취소하면 적었던 프롬프트가 남고 결과와 메모 입력은 바뀌지 않는다`() {
        val memoText = memoText()
        val memoDescription = memoText()
        val prompt = promptText()
        val geminiUiState = MutableStateFlow(MemoGeminiUiState())
        setMemoAddScreen(viewModels = screenTestViewModel(), geminiViewModel = screenTestGeminiViewModel(uiState = geminiUiState))
        composeRule.waitForIdle()
        composeRule.onAllNodes(memoInput)[1].performTextInput(memoDescription)
        composeRule.onNode(memoDateTimeSwitch).performScrollTo().performClick()
        writePrompt(geminiUiState = geminiUiState, memoText = memoText, prompt = prompt)

        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.GENERATING)
        composeRule.waitForIdle()
        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.PROMPT)
        composeRule.waitForIdle()

        composeRule.onNode(promptInput).assert(hasText(prompt))
        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertDoesNotExist()
        composeRule.onAllNodes(memoInput)[0].assert(hasText(memoText))
        composeRule.onAllNodes(memoInput)[1].assert(hasText(memoDescription))
        composeRule.onNode(memoDateTimeSwitch).assertIsOn()
    }

    @Test
    fun `TC-37fa34eb-5306-4a2d-af56-d0e3f60b7c7c 생성에 실패하면 이유를 알리고 적었던 프롬프트와 메모 입력을 유지한다`() {
        val memoText = memoText()
        val prompt = promptText()
        val geminiUiState = MutableStateFlow(MemoGeminiUiState())
        setMemoAddScreen(viewModels = screenTestViewModel(), geminiViewModel = screenTestGeminiViewModel(uiState = geminiUiState))
        writePrompt(geminiUiState = geminiUiState, memoText = memoText, prompt = prompt)

        mapOf(
            MemoGeminiFailure.INVALID_API_KEY to INVALID_API_KEY_MESSAGE,
            MemoGeminiFailure.UNKNOWN to FAILED_MESSAGE,
        ).forEach { (failure, message) ->
            geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.GENERATING)
            composeRule.waitForIdle()
            geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.PROMPT, failure = failure)
            composeRule.waitForIdle()

            composeRule.onNode(hasText(message) and hasAnyAncestor(isDialog())).assertExists()
            composeRule.onNode(promptInput).assert(hasText(prompt))
            composeRule.onAllNodes(memoInput)[0].assert(hasText(memoText))
        }
    }

    @Test
    fun `TC-0725149c-6215-42e7-b736-99bcc3c1b1fb 닫았다가 다시 열면 프롬프트가 비어 있고 결과가 표시되지 않는다`() {
        val prompt = promptText()
        val geminiUiState = MutableStateFlow(MemoGeminiUiState())
        setMemoAddScreen(viewModels = screenTestViewModel(), geminiViewModel = screenTestGeminiViewModel(uiState = geminiUiState))
        writePrompt(geminiUiState = geminiUiState, memoText = memoText(), prompt = prompt)
        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.RESULT, draft = createDraft())
        composeRule.waitForIdle()

        geminiUiState.value = MemoGeminiUiState()
        composeRule.waitForIdle()
        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.PROMPT)
        composeRule.waitForIdle()

        composeRule.onNode(promptInput).assert(hasText(prompt).not())
        composeRule.onNodeWithText(prompt).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-90e1c2d1-7fc4-43a0-b09c-2623bb1975a6 생성 중에 닫으면 도우미가 닫히고 메모 입력은 바뀌지 않는다`() {
        val memoText = memoText()
        val geminiUiState = MutableStateFlow(MemoGeminiUiState())
        val geminiViewModel = screenTestGeminiViewModel(uiState = geminiUiState)
        setMemoAddScreen(viewModels = screenTestViewModel(), geminiViewModel = geminiViewModel)
        writePrompt(geminiUiState = geminiUiState, memoText = memoText, prompt = promptText())
        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.GENERATING)
        composeRule.waitForIdle()

        composeRule.closeDialogByBack()
        verify(exactly = 1) { geminiViewModel.close() }
        geminiUiState.value = MemoGeminiUiState()
        composeRule.waitForIdle()

        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.onAllNodes(memoInput)[0].assert(hasText(memoText))
    }

    @Test
    fun `TC-b53d62a3-aa38-411e-b659-6ca9c4b0f3e6 화면을 떠났다가 다시 들어오면 도우미가 닫힌 상태로 시작하고 다시 열면 프롬프트가 비어 있다`() {
        var isShown by mutableStateOf(true)

        // 전환 이력에서 빠진 화면은 저장 상태와 화면 상태를 들고 있던 객체가 함께 사라지므로, 다시 들어온 화면은 저장 상태 없이 새 인스턴스로 구성된다.
        assertAssistantClosedOnFreshScreen(
            setContent = { content -> composeRule.setContent { if (isShown) content() } },
            passBoundary = {
                composeRule.runOnIdle { isShown = false }
                composeRule.waitForIdle()
                composeRule.runOnIdle { isShown = true }
            },
        )
    }

    @Test
    fun `TC-b53d62a3-aa38-411e-b659-6ca9c4b0f3e6 앱을 다시 실행하면 도우미가 닫힌 상태로 시작하고 다시 열면 프롬프트가 비어 있다`() {
        var launchCount by mutableIntStateOf(0)

        // 앱을 다시 실행하면 저장해 둔 화면 상태도, 화면 상태를 들고 있던 객체도 없으므로 새 키와 새 인스턴스로 같은 화면을 다시 구성한다.
        assertAssistantClosedOnFreshScreen(
            setContent = { content -> composeRule.setContent { key(launchCount) { content() } } },
            passBoundary = { composeRule.runOnIdle { launchCount += 1 } },
        )
    }

    @Test
    fun `TC-815224fc-adf7-48c1-9b76-baca7c725b3f 프롬프트를 적던 중 시스템이 앱을 정리했다가 되살리면 도우미가 열리고 적던 프롬프트가 보인다`() {
        assertPromptRestoredAfterProcessRestore(stateBeforeRestore = MemoGeminiUiState(step = MemoGeminiStep.PROMPT))
    }

    @Test
    fun `TC-815224fc-adf7-48c1-9b76-baca7c725b3f 생성 중에 시스템이 앱을 정리했다가 되살리면 프롬프트 단계로 열리고 늦게 온 결과가 나타나지 않는다`() {
        assertPromptRestoredAfterProcessRestore(stateBeforeRestore = MemoGeminiUiState(step = MemoGeminiStep.GENERATING))
    }

    @Test
    fun `TC-815224fc-adf7-48c1-9b76-baca7c725b3f 결과를 확인하던 중 시스템이 앱을 정리했다가 되살리면 프롬프트 단계로 열리고 결과는 보이지 않는다`() {
        assertPromptRestoredAfterProcessRestore(stateBeforeRestore = MemoGeminiUiState(step = MemoGeminiStep.RESULT, draft = createDraft()))
    }

    @Test
    fun `TC-183e93b6-9153-48ad-b109-91ac15144cef 생성 중에 화면을 떠났다가 다시 들어오면 도우미가 닫혀 있고 늦게 온 결과가 나타나지 않는다`() {
        var isShown by mutableStateOf(true)

        assertGenerationStoppedOnFreshScreen(
            setContent = { content -> composeRule.setContent { if (isShown) content() } },
            passBoundary = {
                composeRule.runOnIdle { isShown = false }
                composeRule.waitForIdle()
                composeRule.runOnIdle { isShown = true }
            },
        )
    }

    @Test
    fun `TC-183e93b6-9153-48ad-b109-91ac15144cef 생성 중에 앱을 다시 실행하면 도우미가 닫혀 있고 늦게 온 결과가 나타나지 않는다`() {
        var launchCount by mutableIntStateOf(0)

        assertGenerationStoppedOnFreshScreen(
            setContent = { content -> composeRule.setContent { key(launchCount) { content() } } },
            passBoundary = { composeRule.runOnIdle { launchCount += 1 } },
        )
    }

    // 되살아난 도우미 상태 객체는 열림만 복원해 프롬프트 단계에서 시작하므로, 복원 직전에 그 상태의 새 인스턴스로 바꾼다.
    private fun assertPromptRestoredAfterProcessRestore(stateBeforeRestore: MemoGeminiUiState) {
        val prompt = promptText()
        val firstUiState = MutableStateFlow(MemoGeminiUiState())
        val restoredUiState = MutableStateFlow(MemoGeminiUiState(step = MemoGeminiStep.PROMPT))
        var geminiUiState = firstUiState
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            val viewModels = remember { screenTestViewModel() }
            val geminiViewModel = remember { screenTestGeminiViewModel(uiState = geminiUiState) }

            TestMemoAddScreen(viewModels = viewModels, geminiViewModel = geminiViewModel)
        }
        writePrompt(geminiUiState = firstUiState, memoText = memoText(), prompt = prompt)
        firstUiState.value = stateBeforeRestore
        composeRule.waitForIdle()

        geminiUiState = restoredUiState
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNode(isDialog()).assertExists()
        composeRule.onNode(promptInput).assert(hasText(prompt))
        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertDoesNotExist()

        firstUiState.value = MemoGeminiUiState(step = MemoGeminiStep.RESULT, draft = createDraft())
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertDoesNotExist()
    }

    // 경계를 지나기 전의 도우미 상태 객체에 응답이 늦게 도착해도, 다시 보인 화면은 새 인스턴스의 상태만 보여야 한다.
    private fun assertGenerationStoppedOnFreshScreen(
        setContent: (content: @Composable () -> Unit) -> Unit,
        passBoundary: () -> Unit,
    ) {
        val firstUiState = MutableStateFlow(MemoGeminiUiState())
        val freshUiState = MutableStateFlow(MemoGeminiUiState())
        var compositionCount = 0
        setContent {
            val geminiUiState = remember { if (compositionCount++ == 0) firstUiState else freshUiState }
            val viewModels = remember { screenTestViewModel() }
            val geminiViewModel = remember { screenTestGeminiViewModel(uiState = geminiUiState) }

            TestMemoAddScreen(viewModels = viewModels, geminiViewModel = geminiViewModel)
        }
        writePrompt(geminiUiState = firstUiState, memoText = memoText(), prompt = promptText())
        firstUiState.value = MemoGeminiUiState(step = MemoGeminiStep.GENERATING)
        composeRule.waitForIdle()
        composeRule.onNode(isDialog()).assertExists()

        passBoundary()
        composeRule.waitForIdle()

        composeRule.onNode(isDialog()).assertDoesNotExist()

        firstUiState.value = MemoGeminiUiState(step = MemoGeminiStep.RESULT, draft = createDraft())
        composeRule.waitForIdle()

        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertDoesNotExist()
    }

    private fun assertAssistantClosedOnFreshScreen(
        setContent: (content: @Composable () -> Unit) -> Unit,
        passBoundary: () -> Unit,
    ) {
        val prompt = promptText()
        val firstUiState = MutableStateFlow(MemoGeminiUiState())
        val freshUiState = MutableStateFlow(MemoGeminiUiState())
        var compositionCount = 0
        setContent {
            val geminiUiState = remember { if (compositionCount++ == 0) firstUiState else freshUiState }
            val viewModels = remember { screenTestViewModel() }
            val geminiViewModel = remember { screenTestGeminiViewModel(uiState = geminiUiState) }

            TestMemoAddScreen(viewModels = viewModels, geminiViewModel = geminiViewModel)
        }
        writePrompt(geminiUiState = firstUiState, memoText = memoText(), prompt = prompt)
        firstUiState.value = MemoGeminiUiState(step = MemoGeminiStep.RESULT, draft = createDraft())
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertExists()

        passBoundary()
        composeRule.waitForIdle()

        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertDoesNotExist()

        freshUiState.value = MemoGeminiUiState(step = MemoGeminiStep.PROMPT)
        composeRule.waitForIdle()

        composeRule.onNode(promptInput).assert(hasText(""))
        composeRule.onNodeWithText(prompt).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(APPLY_TITLE_DESCRIPTION).assertDoesNotExist()
    }

    private fun writePrompt(
        geminiUiState: MutableStateFlow<MemoGeminiUiState>,
        memoText: String,
        prompt: String,
    ) {
        composeRule.waitForIdle()
        composeRule.onAllNodes(memoInput)[0].performTextInput(memoText)
        geminiUiState.value = MemoGeminiUiState(step = MemoGeminiStep.PROMPT)
        composeRule.waitForIdle()
        composeRule.onNode(promptInput).performTextInput(prompt)
        composeRule.waitForIdle()
    }

    private fun setMemoAddScreen(
        viewModels: MemoAddScreenViewModels,
        geminiViewModel: MemoGeminiViewModel,
        navigateUp: () -> Unit = {},
    ) {
        composeRule.setContent {
            TestMemoAddScreen(viewModels = viewModels, geminiViewModel = geminiViewModel, navigateUp = navigateUp)
        }
    }

    @Composable
    private fun TestMemoAddScreen(
        viewModels: MemoAddScreenViewModels,
        geminiViewModel: MemoGeminiViewModel,
        navigateUp: () -> Unit = {},
    ) {
        MemoAddScreenTestTheme {
            MemoAddScreen(
                addRequestKey = TEST_ADD_REQUEST_KEY,
                addViewModel = viewModels.viewModel,
                tagViewModel = viewModels.tagViewModel,
                webViewModel = viewModels.webViewModel,
                contactViewModel = viewModels.contactViewModel,
                placeViewModel = viewModels.placeViewModel,
                placeMapViewModel = screenTestPlaceMapViewModel(),
                placePickerMapViewModel = screenTestPlacePickerMapViewModel(),
                geminiViewModel = geminiViewModel,
                navigateUp = navigateUp,
                navigateToTagAdd = {},
                navigateToTagDetail = {},
                navigateToWebAdd = {},
                navigateToWebDetail = {},
                navigateToContactAdd = {},
                navigateToContactDetail = {},
                navigateToPlaceAdd = {},
                navigateToPlaceDetail = {},
                navigateToGeminiSetting = {},
                initialTitle = "",
                initialDescription = "",
                initialDateTime = null,
                componentVisibleProvider = { MemoAddScaffoldComponentVisible() },
                isStandalone = true,
            )
        }
    }

    private fun createDraft(): MemoDraft =
        MemoDraft(
            title = "제목 ${Arb.nonBlankString().next()}",
            description = "설명 ${Arb.nonBlankString().next()}",
            dateTime = MemoDateTime.AllDay(dateRange = Arb.localDateRange().next()),
        )

    private companion object {
        private const val PROMPT_LABEL = "Prompt"
        private const val TITLE_LABEL = "Title"
        private const val APPLY_TITLE_DESCRIPTION = "Apply $TITLE_LABEL"
        private const val DESCRIPTION_LABEL = "Description"
        private const val DATE_TIME_LABEL = "Date & time"
        private const val INVALID_API_KEY_MESSAGE = "Check your API key"
        private const val FAILED_MESSAGE = "Couldn't generate"

        private val promptInput = hasSetTextAction() and hasAnyAncestor(isDialog())
        private val memoInput = hasSetTextAction() and !hasAnyAncestor(isDialog())
        private val memoDateTimeSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch) and !hasAnyAncestor(isDialog())

        private fun memoText(): String = "메모 ${Arb.kotlinUuid().next()}"

        private fun promptText(): String = "프롬프트 ${Arb.kotlinUuid().next()}"
    }
}
