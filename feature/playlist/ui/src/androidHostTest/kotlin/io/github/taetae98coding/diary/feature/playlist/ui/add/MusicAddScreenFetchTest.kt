package io.github.taetae98coding.diary.feature.playlist.ui.add

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import io.github.taetae98coding.diary.feature.playlist.ui.MusicTagTestTheme
import io.github.taetae98coding.diary.feature.playlist.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.playlist.ui.addTagScreenTestViewModel
import io.kotest.matchers.shouldBe
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w480dp-h1200dp")
class MusicAddScreenFetchTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-7bbcd9c5-c43a-4135-ba5c-8caea2c6171d 불러오기에 성공하면 제목과 가수를 채우고 링크와 썸네일은 그대로 둔다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(fetchedEffect()))
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.waitForIdle()

        composeRule.thumbnailPreviewCount() shouldBe 1

        composeRule.clickFetch()

        composeRule.linkInput().assert(hasText(TYPED_LINK))
        composeRule.titleInput().assert(hasText(FETCHED_TITLE))
        composeRule.artistInput().assert(hasText(FETCHED_ARTIST))
        composeRule.thumbnailPreviewCount() shouldBe 1
    }

    @Test
    fun `TC-5fbb9304-2bfd-4802-886c-94d9edbc25ba 불러오기에 성공하면 이미 채워진 제목도 덮어쓴다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(fetchedEffect()))
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.titleInput().performTextInput(TYPED_TITLE)
        composeRule.waitForIdle()

        composeRule.clickFetch()

        composeRule.titleInput().assert(hasText(FETCHED_TITLE))
        composeRule.artistInput().assert(hasText(FETCHED_ARTIST))
    }

    @Test
    fun `TC-5fbb9304-2bfd-4802-886c-94d9edbc25ba 불러오기에 성공하면 이미 채워진 가수도 덮어쓴다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(fetchedEffect()))
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.artistInput().performTextInput(TYPED_ARTIST)
        composeRule.waitForIdle()

        composeRule.clickFetch()

        composeRule.titleInput().assert(hasText(FETCHED_TITLE))
        composeRule.artistInput().assert(hasText(FETCHED_ARTIST))
    }

    @Test
    fun `TC-5fbb9304-2bfd-4802-886c-94d9edbc25ba 제목과 가수가 모두 채워져 있어도 불러온 값으로 바꾼다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(fetchedEffect()))
        composeRule.fillAllInput()

        composeRule.clickFetch()

        composeRule.titleInput().assert(hasText(FETCHED_TITLE))
        composeRule.artistInput().assert(hasText(FETCHED_ARTIST))
    }

    @Test
    fun `TC-5fbb9304-2bfd-4802-886c-94d9edbc25ba 공백 문자뿐인 제목과 가수는 불러온 값으로 채운다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(fetchedEffect()))
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.titleInput().performTextInput("   ")
        composeRule.artistInput().performTextInput("   ")
        composeRule.waitForIdle()

        composeRule.clickFetch()

        composeRule.titleInput().assert(hasText(FETCHED_TITLE))
        composeRule.artistInput().assert(hasText(FETCHED_ARTIST))
    }

    @Test
    fun `TC-a88ca5a8-d64a-4012-b9d2-9c7620e1ae1c 불러온 영상 제목과 채널 이름을 앞뒤 공백까지 그대로 채운다`() {
        val title = "  $FETCHED_TITLE  "
        val artist = "  $FETCHED_ARTIST  "
        setMusicAddScreen(viewModel = fetchEffectViewModel(fetchedEffect(title = title, artist = artist)))
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.waitForIdle()

        composeRule.clickFetch()

        composeRule.titleInput().assert(hasText(title))
        composeRule.artistInput().assert(hasText(artist))
    }

    @Test
    fun `TC-2f3d4436-86e6-49ae-9eeb-497d06a6f11d 불러오는 동안 링크를 다른 영상으로 바꾸면 도착한 결과를 채우지 않는다`() {
        assertLinkChangedDuringFetch(changedLink = OTHER_TYPED_LINK)
    }

    @Test
    fun `TC-2f3d4436-86e6-49ae-9eeb-497d06a6f11d 불러오는 동안 링크를 지우면 도착한 결과를 채우지 않는다`() {
        assertLinkChangedDuringFetch(changedLink = "")
    }

    @Test
    fun `TC-2f3d4436-86e6-49ae-9eeb-497d06a6f11d 불러오는 동안 링크를 바꿨다가 되돌리면 도착한 결과를 채운다`() {
        val effect = MutableStateFlow<MusicAddEffect?>(null)
        setMusicAddScreen(viewModel = screenTestViewModel(effect = effect.filterNotNull()))
        composeRule.fillAllInput()

        composeRule.clickFetch()
        composeRule.linkInput().performTextReplacement(OTHER_TYPED_LINK)
        composeRule.linkInput().performTextReplacement(TYPED_LINK)
        composeRule.waitForIdle()
        composeRule.runOnIdle { effect.value = fetchedEffect() }
        composeRule.waitForIdle()

        composeRule.titleInput().assert(hasText(FETCHED_TITLE))
        composeRule.artistInput().assert(hasText(FETCHED_ARTIST))
    }

    private fun assertLinkChangedDuringFetch(changedLink: String) {
        val effect = MutableStateFlow<MusicAddEffect?>(null)
        setMusicAddScreen(viewModel = screenTestViewModel(effect = effect.filterNotNull()))
        composeRule.fillAllInput()

        composeRule.clickFetch()
        composeRule.linkInput().performTextReplacement(changedLink)
        composeRule.waitForIdle()
        val textListBeforeResult = composeRule.visibleTextList()
        composeRule.runOnIdle { effect.value = fetchedEffect() }
        composeRule.waitForIdle()

        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.artistInput().assert(hasText(TYPED_ARTIST))
        composeRule.linkInput().assert(hasText(changedLink))
        composeRule.onAllNodes(hasText(FETCHED_TITLE, substring = true)).fetchSemanticsNodes().size shouldBe 0
        composeRule.visibleTextList() shouldBe textListBeforeResult
    }

    private fun ComposeContentTestRule.visibleTextList(): List<String> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node -> node.config[SemanticsProperties.Text] }
            .map { text -> text.text }

    @Test
    fun `TC-a22cb114-c6d7-4a9f-80fa-07313a15522a 썸네일만 바꾸거나 지우는 조작을 두지 않는다`() {
        setMusicAddScreen(viewModel = screenTestViewModel())
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.waitForIdle()

        composeRule.thumbnailPreview().assertHasNoClickAction()
    }

    @Test
    fun `TC-16709a4a-2bf6-4296-83c6-d143b4b60fa7 영상 정보를 가져오지 못해도 작성 내용은 유지된다`() {
        setMusicAddScreen(viewModel = fetchEffectViewModel(MusicAddEffect.LinkFetchFailed))
        composeRule.fillAllInput()

        composeRule.clickFetch()

        composeRule.inputCount() shouldBe INPUT_COUNT
        composeRule.titleInput().assert(hasText(TYPED_TITLE))
        composeRule.artistInput().assert(hasText(TYPED_ARTIST))
        composeRule.linkInput().assert(hasText(TYPED_LINK))
        composeRule.thumbnailPreviewCount() shouldBe 1
    }

    @Test
    fun `TC-15ef6bb6-c4f7-415e-a768-eed98175cf5b 화면에 진입하거나 링크를 입력하는 것만으로는 조회하지 않는다`() {
        val viewModel = screenTestViewModel()
        setMusicAddScreen(viewModel = viewModel)

        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.waitForIdle()

        verify(exactly = 0) { viewModel.fetchLink(any()) }
    }

    @Test
    fun `TC-a4483895-1bff-43b1-98af-3787cc0ca408 불러오기를 선택하면 입력한 링크로 조회를 요청한다`() {
        val viewModel = screenTestViewModel()
        setMusicAddScreen(viewModel = viewModel)
        composeRule.linkInput().performTextInput(TYPED_LINK)
        composeRule.waitForIdle()

        composeRule.clickFetch()

        verify(exactly = 1) { viewModel.fetchLink(TYPED_LINK) }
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
