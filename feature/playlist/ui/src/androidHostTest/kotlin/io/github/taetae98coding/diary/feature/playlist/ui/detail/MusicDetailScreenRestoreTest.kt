package io.github.taetae98coding.diary.feature.playlist.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import io.github.taetae98coding.diary.compose.core.share.ContentSharerFactory
import io.github.taetae98coding.diary.compose.core.share.ShareResult
import io.github.taetae98coding.diary.feature.playlist.ui.MusicTagTestTheme
import io.github.taetae98coding.diary.feature.playlist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.playlist.ui.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class MusicDetailScreenRestoreTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-8b31163f-8e8f-4f13-b325-565372ec3649 시스템이 앱을 되살리면 수정 중이던 내용을 저장 내용으로 덮어쓰지 않는다`() {
        val musicId = Arb.kotlinUuid().next()
        val restoredUiState = MutableStateFlow<MusicDetailUiState>(MusicDetailUiState.Loading)
        var viewModel = detailViewModel(uiState = MutableStateFlow(MusicDetailUiState.Content(id = musicId, detail = testMusicDetail())))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { MusicDetailScreenContent(viewModel = viewModel) }
        composeRule.waitForIdle()
        composeRule.titleInput().performTextReplacement(EDITING_TITLE)
        composeRule.artistInput().performTextReplacement(EDITING_ARTIST)
        composeRule.linkInput().performTextReplacement(CHANGED_LINK)
        composeRule.waitForIdle()

        viewModel = detailViewModel(uiState = restoredUiState)
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.runOnIdle { restoredUiState.value = MusicDetailUiState.Content(id = musicId, detail = testMusicDetail()) }
        composeRule.waitForIdle()

        composeRule.titleInput().assert(hasText(EDITING_TITLE))
        composeRule.artistInput().assert(hasText(EDITING_ARTIST))
        composeRule.linkInput().assert(hasText(CHANGED_LINK))
        composeRule.nodeCount(DEFAULT_THUMBNAIL_PREVIEW_DESCRIPTION) shouldBe 1
    }

    @Test
    fun `TC-e39d71d4-24b6-4808-98b9-ca75dd97280f 화면이 재생성되면 표시 중이던 수정 성공 피드백을 다시 표시하지 않는다`() {
        val effect = Channel<MusicDetailEffect>(capacity = Channel.BUFFERED)
        val viewModel = detailViewModel(uiState = contentUiState(), effect = effect.receiveAsFlow())
        every { viewModel.update(detail = any()) } answers { effect.trySend(MusicDetailEffect.UpdateSucceeded).getOrThrow() }

        assertFeedbackNotRestored(viewModel = viewModel, message = DEFAULT_UPDATE_SUCCEEDED_MESSAGE) {
            composeRule.titleInput().performTextReplacement(EDITING_TITLE)
            composeRule.waitForIdle()
            composeRule.clickUpdate()
        }
    }

    @Test
    fun `TC-e39d71d4-24b6-4808-98b9-ca75dd97280f 화면이 재생성되면 표시 중이던 불러오기 실패 피드백을 다시 표시하지 않는다`() {
        val effect = Channel<MusicDetailEffect>(capacity = Channel.BUFFERED)
        val viewModel = detailViewModel(uiState = contentUiState(), effect = effect.receiveAsFlow())
        every { viewModel.fetchLink(link = any()) } answers { effect.trySend(MusicDetailEffect.LinkFetchFailed).getOrThrow() }

        assertFeedbackNotRestored(viewModel = viewModel, message = DEFAULT_LINK_FETCH_FAILED_MESSAGE) {
            composeRule.clickFetch()
        }
    }

    @Test
    fun `TC-e39d71d4-24b6-4808-98b9-ca75dd97280f 화면이 재생성되면 표시 중이던 외부로 열기 실패 안내를 다시 표시하지 않는다`() {
        val uriHandler =
            mockk<UriHandler> {
                every { openUri(any()) } throws IllegalStateException("no browser")
            }

        assertFeedbackNotRestored(viewModel = detailViewModel(uiState = contentUiState()), message = DEFAULT_OPEN_FAILED_MESSAGE, uriHandler = uriHandler) {
            composeRule.onNodeWithContentDescription(DEFAULT_OPEN_IN_NEW_DESCRIPTION).performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `TC-e39d71d4-24b6-4808-98b9-ca75dd97280f 화면이 재생성되면 표시 중이던 공유 실패 안내를 다시 표시하지 않는다`() {
        val sharerFactory = testContentSharerFactory(sharer = testContentSharer(result = ShareResult.FAILED))

        assertFeedbackNotRestored(viewModel = detailViewModel(uiState = contentUiState()), message = DEFAULT_SHARE_FAILED_MESSAGE, contentSharerFactory = sharerFactory) {
            composeRule.onNodeWithContentDescription(DEFAULT_SHARE_DESCRIPTION).performClick()
            composeRule.waitForIdle()
        }
    }

    private fun assertFeedbackNotRestored(
        viewModel: MusicDetailViewModel,
        message: String,
        uriHandler: UriHandler = mockk(relaxed = true),
        contentSharerFactory: ContentSharerFactory = testContentSharerFactory(),
        showFeedback: () -> Unit,
    ) {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            MusicDetailScreenContent(viewModel = viewModel, uriHandler = uriHandler, contentSharerFactory = contentSharerFactory)
        }
        composeRule.waitForIdle()
        showFeedback()
        composeRule.onNodeWithText(message).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(message).assertDoesNotExist()
    }

    @Composable
    private fun MusicDetailScreenContent(
        viewModel: MusicDetailViewModel,
        uriHandler: UriHandler = mockk(relaxed = true),
        contentSharerFactory: ContentSharerFactory = testContentSharerFactory(),
    ) {
        MusicTagTestTheme {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                MusicDetailScreen(
                    navigateUp = {},
                    navigateToTagAdd = {},
                    navigateToTagDetail = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    componentVisibleProvider = { MusicDetailScaffoldComponentVisible() },
                    musicViewModel = viewModel,
                    tagViewModel = detailTagScreenTestViewModel(),
                    contentSharerFactory = contentSharerFactory,
                )
            }
        }
    }

    private companion object {
        const val CHANGED_LINK = "https://www.youtube.com/watch?v=ArmDp-zijuc"
        const val EDITING_ARTIST = "MusicDetailEditingArtist"
        const val DEFAULT_UPDATE_SUCCEEDED_MESSAGE = "Music updated."
        const val DEFAULT_LINK_FETCH_FAILED_MESSAGE = "Could not fetch music info from the link."
        const val DEFAULT_OPEN_FAILED_MESSAGE = "Couldn't open the link."
        const val DEFAULT_SHARE_FAILED_MESSAGE = "Couldn't share."

        fun contentUiState(): MutableStateFlow<MusicDetailUiState> = MutableStateFlow(MusicDetailUiState.Content(id = Arb.kotlinUuid().next(), detail = testMusicDetail()))
    }
}
