package io.github.taetae98coding.diary.feature.playlist.ui.add

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.feature.playlist.ui.MusicTagTestTheme
import io.github.taetae98coding.diary.feature.playlist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.playlist.ui.addTagScreenTestViewModel
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MusicAddScreenFocusTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-c2f5c3f6-09d2-4937-b5ed-54f5d1553973 화면에 처음 진입하면 제목 입력에 초점이 있다`() {
        setMusicAddScreen(viewModel = screenTestViewModel())

        composeRule.waitForIdle()

        composeRule.titleInput().assertIsFocused()
    }

    @Test
    fun `TC-9f05a301-c3ea-4e8f-9ed8-7d576156a1e5 추가에 성공하면 제목 입력으로 초점을 옮긴다`() {
        setMusicAddScreen(viewModel = effectViewModel(effect = MusicAddEffect.AddSucceeded))
        composeRule.titleInput().performTextInput(Arb.string().next())
        composeRule.linkInput().performClick()
        composeRule.waitForIdle()
        composeRule.linkInput().assertIsFocused()

        composeRule.clickAdd()

        composeRule.titleInput().assertIsFocused()
    }

    @Test
    fun `TC-61ac0ff3-333e-4024-9c18-54cd0419cec6 제목이 공백이면 제목 입력으로 초점을 옮긴다`() {
        setMusicAddScreen(viewModel = effectViewModel(effect = MusicAddEffect.TitleBlank))
        composeRule.artistInput().performTextInput(Arb.string().next())

        composeRule.clickAdd()

        composeRule.titleInput().assertIsFocused()
    }

    @Test
    fun `TC-61ac0ff3-333e-4024-9c18-54cd0419cec6 링크가 YouTube 주소가 아니면 링크 입력으로 초점을 옮긴다`() {
        setMusicAddScreen(viewModel = effectViewModel(effect = MusicAddEffect.LinkNotYoutube))
        composeRule.titleInput().performTextInput(Arb.string().next())

        composeRule.clickAdd()

        composeRule.linkInput().assertIsFocused()
    }

    @Test
    fun `TC-0b094f6b-7d0a-4647-93bb-40303a7f2b1f 링크가 공백이면 불러오기 뒤 링크 입력으로 초점을 옮긴다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(MusicAddEffect.LinkBlank))
        composeRule.artistInput().performTextInput(Arb.string().next())

        composeRule.clickFetch()

        composeRule.linkInput().assertIsFocused()
    }

    @Test
    fun `TC-0b094f6b-7d0a-4647-93bb-40303a7f2b1f 링크가 YouTube 주소가 아니면 불러오기 뒤 링크 입력으로 초점을 옮긴다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(MusicAddEffect.LinkNotYoutube))
        composeRule.artistInput().performTextInput(Arb.string().next())

        composeRule.clickFetch()

        composeRule.linkInput().assertIsFocused()
    }

    @Test
    fun `TC-3fffbb1c-5cdc-4d00-a74e-44841d0b230c 불러오기에 성공해도 입력 초점을 옮기지 않는다`() {
        assertFetchKeepsFocus(effect = fetchedEffect())
    }

    @Test
    fun `TC-3fffbb1c-5cdc-4d00-a74e-44841d0b230c 영상 정보를 가져오지 못해도 입력 초점을 옮기지 않는다`() {
        assertFetchKeepsFocus(effect = MusicAddEffect.LinkFetchFailed)
    }

    private fun assertFetchKeepsFocus(effect: MusicAddEffect) {
        setMusicAddScreen(viewModel = fetchEffectViewModel(effect))
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.artistInput().performClick()
        composeRule.waitForIdle()
        composeRule.artistInput().assertIsFocused()

        composeRule.clickFetch()

        composeRule.artistInput().assertIsFocused()
    }

    private fun setMusicAddScreen(viewModel: MusicAddViewModel) {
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
        composeRule.waitForIdle()
    }
}
