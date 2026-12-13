package io.github.taetae98coding.diary.feature.tag.ui.detail.tab

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import io.github.taetae98coding.diary.compose.memo.list.MemoListState
import io.github.taetae98coding.diary.compose.memo.list.UpdateMemoListTodayEffect
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailPager
import io.github.taetae98coding.diary.library.fixture.kotlinxLocalDate
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
class TagDetailTabLifecycleOwnerTest {
    @get:Rule
    val composeRule = createComposeRule()

    // 페이저가 메모 탭을 다시 그리지 않는 경우에도 같아야 하므로, 오늘을 정하는 Effect를 페이저 밖에 둬 탭을 오가도 남게 한다.
    @Test
    fun `TC-305cba23-f0c4-4023-861c-a334c7f79893 메모 탭을 다시 고를 때마다 메모 탭의 오늘을 다시 정한다`() {
        val clock = mockk<Clock>()
        val previousToday = Arb.kotlinxLocalDate().next()
        var deviceToday = previousToday
        every { clock.now() } answers { LocalDateTime(date = deviceToday, time = NOON).toInstant(TimeZone.currentSystemDefault()) }
        val memoListState = MemoListState(clock = clock)
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        lateinit var tabState: TagDetailTabState
        lateinit var coroutineScope: CoroutineScope
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                tabState = rememberTagDetailTabState(initialTab = TagDetailTab.MEMO)
                coroutineScope = rememberCoroutineScope()
                TagDetailPager(modifier = Modifier.fillMaxSize(), state = tabState) {}
                val memoLifecycleOwner = rememberTagDetailTabLifecycleOwner(tab = TagDetailTab.MEMO, tabState = tabState)
                CompositionLocalProvider(LocalLifecycleOwner provides memoLifecycleOwner) {
                    UpdateMemoListTodayEffect(state = memoListState)
                }
            }
        }
        composeRule.waitForIdle()
        memoListState.today shouldBe previousToday

        listOf(TagDetailTab.DETAIL, TagDetailTab.ROUTINE).forEachIndexed { index, otherTab ->
            val today: LocalDate? = memoListState.today
            deviceToday = previousToday.plus(index + 1, DateTimeUnit.DAY)

            select(coroutineScope = coroutineScope, tabState = tabState, tab = otherTab)
            memoListState.today shouldBe today
            select(coroutineScope = coroutineScope, tabState = tabState, tab = TagDetailTab.MEMO)
            memoListState.today shouldBe deviceToday
        }
    }

    private fun select(
        coroutineScope: CoroutineScope,
        tabState: TagDetailTabState,
        tab: TagDetailTab,
    ) {
        composeRule.runOnIdle { coroutineScope.launch { tabState.select(tab) } }
        composeRule.waitForIdle()
        composeRule.runOnIdle { tabState.tab shouldBe tab }
    }

    private companion object {
        val NOON = LocalTime(hour = 12, minute = 0)
    }
}
