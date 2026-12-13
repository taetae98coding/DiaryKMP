package io.github.taetae98coding.diary.feature.tag.ui.detail.scope

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TagDetailScopeViewModelKeyTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-36d55fe8-3156-4a4b-a7e4-57a6b6dbedfe 시스템이 앱을 정리했다가 다시 만들면 같은 대상의 표시 범위 ViewModel 키를 되살린다`() {
        val restorationTester = StateRestorationTester(composeRule)
        val id = Arb.kotlinUuid().next()
        var key = ""
        restorationTester.setContent { key = rememberTagDetailScopeViewModelKey(id = id) }
        composeRule.waitForIdle()
        val before = key

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        key shouldBe before
    }

    @Test
    fun `TC-fcb2afc5-6566-45ef-98d7-b18802e09d7e 다른 태그로 바꿨다가 돌아오면 표시 범위 ViewModel 키를 새로 만든다`() {
        val firstId = Arb.kotlinUuid().next()
        val idState = mutableStateOf(firstId)
        var key = ""
        composeRule.setContent { key = rememberTagDetailScopeViewModelKey(id = idState.value) }
        composeRule.waitForIdle()
        val firstKey = key

        composeRule.runOnIdle { idState.value = Arb.kotlinUuid().next() }
        composeRule.waitForIdle()
        val secondKey = key
        composeRule.runOnIdle { idState.value = firstId }
        composeRule.waitForIdle()

        secondKey shouldNotBe firstKey
        key shouldNotBe firstKey
        key shouldNotBe secondKey
    }
}
