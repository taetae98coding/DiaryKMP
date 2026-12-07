@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.compose.core.scene

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.taetae98coding.diary.compose.core.scaffold.DiaryScaffoldDefaults
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// 목록 화면은 입력이 없어 키보드를 피하지 않는 Scaffold를, 상세 화면은 키보드를 피하는 Scaffold를 쓰는 실제 구성을 그대로 둔다.
// 본문의 아래쪽 끝이 목록이 스크롤해 보여 줄 수 있는 마지막 자리다.
@RunWith(RobolectricTestRunner::class)
class ListDetailImePaddingNavEntryDecoratorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = LIST_DETAIL_QUALIFIERS)
    fun `목록과 상세를 함께 표시할 때 키보드가 나타나면 목록 본문이 키보드 위에서 끝난다`() {
        setNavDisplay(imeBottom = IME_HEIGHT)

        contentBounds(LIST_CONTENT).bottom shouldBe (rootBounds().bottom - IME_HEIGHT.toPx() plusOrMinus PIXEL_TOLERANCE)
    }

    @Test
    @Config(qualifiers = LIST_DETAIL_QUALIFIERS)
    fun `목록과 상세를 함께 표시할 때 키보드를 이미 피하는 상세 본문은 키보드 높이만큼만 줄어든다`() {
        setNavDisplay(imeBottom = IME_HEIGHT)

        contentBounds(DETAIL_CONTENT).bottom shouldBe (rootBounds().bottom - IME_HEIGHT.toPx() plusOrMinus PIXEL_TOLERANCE)
    }

    @Test
    @Config(qualifiers = LIST_DETAIL_QUALIFIERS)
    fun `목록과 상세를 함께 표시할 때 키보드가 없으면 목록 본문은 시스템 탐색 영역만 피한다`() {
        setNavDisplay(imeBottom = 0.dp)

        contentBounds(LIST_CONTENT).bottom shouldBe (rootBounds().bottom - NAVIGATION_BAR_HEIGHT.toPx() plusOrMinus PIXEL_TOLERANCE)
    }

    @Test
    @Config(qualifiers = SINGLE_PANE_QUALIFIERS)
    fun `한 영역만 표시할 때는 키보드가 나타나도 목록 본문을 줄이지 않는다`() {
        setNavDisplay(imeBottom = IME_HEIGHT, backStack = listOf(ListKey))

        contentBounds(LIST_CONTENT).bottom shouldBe (rootBounds().bottom - NAVIGATION_BAR_HEIGHT.toPx() plusOrMinus PIXEL_TOLERANCE)
    }

    private fun setNavDisplay(
        imeBottom: Dp,
        backStack: List<Any> = listOf(ListKey, DetailKey),
    ) {
        val navBackStack = mutableStateListOf<Any>().apply { addAll(backStack) }
        lateinit var view: View

        composeRule.setContent {
            view = LocalView.current

            DiaryTheme {
                NavDisplay(
                    backStack = navBackStack,
                    sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberListDetailImePaddingNavEntryDecorator(),
                        ),
                    entryProvider =
                        entryProvider {
                            entry<ListKey>(metadata = ListDetailSceneStrategy.listPane(sceneKey = ListKey)) {
                                PaneContent(tag = LIST_CONTENT, contentWindowInsets = ScaffoldDefaults.contentWindowInsets)
                            }
                            entry<DetailKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = ListKey)) {
                                PaneContent(tag = DETAIL_CONTENT, contentWindowInsets = DiaryScaffoldDefaults.contentWindowInsets)
                            }
                        },
                )
            }
        }
        composeRule.runOnIdle {
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, NAVIGATION_BAR_HEIGHT.toPx().toInt()))
                    .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, imeBottom.toPx().toInt()))
                    .setVisible(WindowInsetsCompat.Type.ime(), imeBottom > 0.dp)
                    .build()

            ViewCompat.dispatchApplyWindowInsets(view.rootView, insets)
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun PaneContent(
        tag: String,
        contentWindowInsets: WindowInsets,
    ) {
        Scaffold(contentWindowInsets = contentWindowInsets) { paddingValues ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .testTag(tag),
            )
        }
    }

    private fun Dp.toPx(): Float = with(composeRule.density) { roundToPx().toFloat() }

    private fun rootBounds(): Rect = composeRule.onRoot().fetchSemanticsNode().boundsInRoot

    private fun contentBounds(tag: String): Rect = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private data object ListKey

    private data object DetailKey

    private companion object {
        const val LIST_DETAIL_QUALIFIERS = "w1280dp-h800dp"
        const val SINGLE_PANE_QUALIFIERS = "w400dp-h800dp"
        const val LIST_CONTENT = "ListContent"
        const val DETAIL_CONTENT = "DetailContent"
        const val PIXEL_TOLERANCE = 1F

        val IME_HEIGHT = 300.dp
        val NAVIGATION_BAR_HEIGHT = 48.dp
    }
}
