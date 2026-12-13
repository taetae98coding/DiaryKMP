package io.github.taetae98coding.diary.feature.playlist.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.core.model.playlist.YoutubeVideo
import io.github.taetae98coding.diary.domain.playlist.usecase.AddMusicUseCase
import io.github.taetae98coding.diary.domain.playlist.usecase.FetchYoutubeVideoUseCase
import io.github.taetae98coding.diary.feature.playlist.ui.MusicTagTestTheme
import io.github.taetae98coding.diary.feature.playlist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.playlist.ui.addTagScreenTestViewModel
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MusicAddScreenExecutionBoundaryTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-a2a878f8-c713-4b62-a81d-20280e93cad6 화면이 재생성되어도 제목 입력으로 초점을 다시 옮기지 않는다`() {
        val viewModel = screenTestViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()
        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store) { MusicAddScreenContent(viewModel = viewModel) }
        }
        moveFocusFromTitleToArtist()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.titleInput().assertIsNotFocused()
    }

    @Test
    fun `TC-4fb52337-0073-4114-8879-6f369a816e23 시스템이 앱을 정리했다가 되살리면 제목 입력에 다시 초점을 둔다`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            MusicAddScreenContent(viewModel = remember { screenTestViewModel() })
        }
        moveFocusFromTitleToArtist()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.titleInput().assertIsFocused()
    }

    @Test
    fun `TC-8a73b2a7-5e58-4726-8e9a-87195737f084 곡 추가를 처리하는 동안 화면이 재생성되어도 추가가 이어서 진행된다`() {
        val gate = CompletableDeferred<Unit>()
        val addMusicUseCase = mockk<AddMusicUseCase>()
        coEvery { addMusicUseCase(any()) } coAnswers {
            gate.await()
            Result.success(Arb.kotlinUuid().next())
        }
        val viewModel = MusicAddViewModel(addMusicUseCase = addMusicUseCase, fetchYoutubeVideoUseCase = mockk(relaxed = true))
        val restorationTester = setRecreatableContent(viewModel = viewModel)
        composeRule.fillAllInput()
        composeRule.clickAdd()
        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertExists()
        gate.complete(Unit)
        composeRule.waitForIdle()

        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(""))
        composeRule.artistInput().assert(hasText(""))
        composeRule.linkInput().assert(hasText(""))
        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED_MESSAGE).assertExists()
        coVerify(exactly = 1) { addMusicUseCase(any()) }
    }

    @Test
    fun `TC-8a73b2a7-5e58-4726-8e9a-87195737f084 영상 정보를 불러오는 동안 화면이 재생성되어도 불러오기가 이어서 진행된다`() {
        val gate = CompletableDeferred<Unit>()
        val fetchYoutubeVideoUseCase = mockk<FetchYoutubeVideoUseCase>()
        coEvery { fetchYoutubeVideoUseCase(any()) } coAnswers {
            gate.await()
            Result.success(YoutubeVideo(title = FETCHED_TITLE, channelName = FETCHED_ARTIST))
        }
        val viewModel = MusicAddViewModel(addMusicUseCase = mockk(relaxed = true), fetchYoutubeVideoUseCase = fetchYoutubeVideoUseCase)
        val restorationTester = setRecreatableContent(viewModel = viewModel)
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.clickFetch()
        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertExists()
        gate.complete(Unit)
        composeRule.waitForIdle()

        composeRule.onNode(progressIndicator(), useUnmergedTree = true).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(FETCHED_TITLE))
        composeRule.artistInput().assert(hasText(FETCHED_ARTIST))
        composeRule.linkInput().assert(hasText(TYPED_LINK))
        coVerify(exactly = 1) { fetchYoutubeVideoUseCase(any()) }
    }

    @Test
    fun `TC-bd0e3963-e1a6-4034-af31-b9541a800fa7 화면이 재생성되면 표시 중이던 성공 피드백을 다시 표시하지 않는다`() {
        assertFeedbackNotRestored(viewModel = effectViewModel(effect = MusicAddEffect.AddSucceeded), message = DEFAULT_ADD_SUCCEEDED_MESSAGE) {
            composeRule.titleInput().performTextInput(TYPED_TITLE)
            composeRule.clickAdd()
        }
    }

    @Test
    fun `TC-bd0e3963-e1a6-4034-af31-b9541a800fa7 화면이 재생성되면 표시 중이던 제목 미입력 피드백을 다시 표시하지 않는다`() {
        assertFeedbackNotRestored(viewModel = effectViewModel(effect = MusicAddEffect.TitleBlank), message = DEFAULT_TITLE_BLANK_MESSAGE) {
            composeRule.clickAdd()
        }
    }

    @Test
    fun `TC-bd0e3963-e1a6-4034-af31-b9541a800fa7 화면이 재생성되면 표시 중이던 불러오기 실패 피드백을 다시 표시하지 않는다`() {
        assertFeedbackNotRestored(viewModel = fetchEffectViewModel(MusicAddEffect.LinkFetchFailed), message = DEFAULT_LINK_FETCH_FAILED_MESSAGE) {
            composeRule.linkInput().performTextInput(TYPED_LINK)
            composeRule.clickFetch()
        }
    }

    private fun assertFeedbackNotRestored(
        viewModel: MusicAddViewModel,
        message: String,
        showFeedback: () -> Unit,
    ) {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { MusicAddScreenContent(viewModel = viewModel) }
        composeRule.waitForIdle()
        showFeedback()
        composeRule.onNodeWithText(message).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(message).assertDoesNotExist()
    }

    private fun setRecreatableContent(viewModel: MusicAddViewModel): StateRestorationTester {
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()
        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store) { MusicAddScreenContent(viewModel = viewModel) }
        }
        composeRule.waitForIdle()

        return restorationTester
    }

    private fun moveFocusFromTitleToArtist() {
        composeRule.waitForIdle()
        composeRule.titleInput().assertIsFocused()
        composeRule.artistInput().performClick()
        composeRule.waitForIdle()
        composeRule.artistInput().assertIsFocused()
    }

    @Composable
    private fun MusicAddScreenContent(viewModel: MusicAddViewModel) {
        MusicTagTestTheme {
            MusicAddScreen(
                isEntryFocusRequested = true,
                navigateUp = {},
                componentVisibleProvider = { MusicAddScaffoldComponentVisible() },
                addViewModel = viewModel,
                navigateToTagAdd = {},
                navigateToTagDetail = {},
                tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                tagViewModel = addTagScreenTestViewModel(),
            )
        }
    }

    private fun progressIndicator(): SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    private companion object {
        const val DEFAULT_ADD_SUCCEEDED_MESSAGE = "Music added."
        const val DEFAULT_TITLE_BLANK_MESSAGE = "Please enter a title."
        const val DEFAULT_LINK_FETCH_FAILED_MESSAGE = "Could not fetch music info from the link."
    }
}
