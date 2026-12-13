package io.github.taetae98coding.diary.feature.playlist.ui.add

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.taetae98coding.diary.core.model.playlist.MusicDetail
import io.github.taetae98coding.diary.domain.playlist.usecase.AddMusicUseCase
import io.github.taetae98coding.diary.feature.playlist.ui.MusicTagTestTheme
import io.github.taetae98coding.diary.feature.playlist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.playlist.ui.addTagScreenTestViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MusicAddScreenFailureTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-5b5aa3a7-7e8a-4654-b8cd-51779e37bbc2 저장에 실패하면 안내 없이 작성 내용을 유지하고 같은 내용으로 다시 추가할 수 있다`() {
        val useCase = mockk<AddMusicUseCase>()
        coEvery { useCase(any()) } returns Result.failure(IllegalStateException("저장 실패"))
        val viewModel = MusicAddViewModel(addMusicUseCase = useCase, fetchYoutubeVideoUseCase = mockk(relaxed = true))
        composeRule.setContent {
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
        composeRule.fillAllInput()

        composeRule.clickAdd()

        composeRule.onNodeWithText(DEFAULT_ADD_SUCCEEDED_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_TITLE_BLANK_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_LINK_BLANK_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_LINK_NOT_YOUTUBE_MESSAGE).assertDoesNotExist()
        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.artistInput().assert(hasText(TYPED_ARTIST))
        composeRule.linkInput().assert(hasText(TYPED_LINK))

        composeRule.clickAdd()

        coVerify(exactly = 2) { useCase(AddMusicUseCase.Parameter(detail = MusicDetail(title = TYPED_TITLE, artist = TYPED_ARTIST, link = TYPED_LINK), tagIdSet = emptySet())) }
    }

    private companion object {
        const val DEFAULT_ADD_SUCCEEDED_MESSAGE = "Music added."
        const val DEFAULT_TITLE_BLANK_MESSAGE = "Please enter a title."
        const val DEFAULT_LINK_BLANK_MESSAGE = "Please enter a link."
        const val DEFAULT_LINK_NOT_YOUTUBE_MESSAGE = "Please enter a YouTube video link."
    }
}
