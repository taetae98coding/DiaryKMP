package io.github.taetae98coding.diary.feature.core.tag

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.paging.isConfirmedEmpty
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TagPickerPagingStateLoadStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `TC-e24a5301-61a9-42f4-98d0-5d503eb9cc4a TC-2a50e362-551c-4bfc-a9f1-b648e2c3d532 첫 조회가 실패하면 대상 없음으로 확정하지 않는다`() {
        val state = TagPickerPagingState { MutableStateFlow(Result.failure(IllegalStateException("first load failed"))) }
        val selectablePagingData = state.selectableTagPagingData.cachedIn(scope)
        lateinit var items: LazyPagingItems<Tag>

        composeRule.setContent { items = selectablePagingData.collectAsLazyPagingItems() }
        composeRule.waitForIdle()

        items.itemCount shouldBe 0
        items.isConfirmedEmpty() shouldBe false
    }

    @Test
    fun `TC-e24a5301-61a9-42f4-98d0-5d503eb9cc4a TC-2a50e362-551c-4bfc-a9f1-b648e2c3d532 첫 조회가 실패한 흐름을 다시 수집해도 대상 없음으로 확정하지 않는다`() {
        val state = TagPickerPagingState { MutableStateFlow(Result.failure(IllegalStateException("first load failed"))) }
        val selectablePagingData = state.selectableTagPagingData.cachedIn(scope)
        var generation by mutableIntStateOf(0)
        lateinit var items: LazyPagingItems<Tag>
        composeRule.setContent { key(generation) { items = selectablePagingData.collectAsLazyPagingItems() } }
        composeRule.waitForIdle()

        composeRule.runOnIdle { generation += 1 }
        composeRule.waitForIdle()

        items.itemCount shouldBe 0
        items.isConfirmedEmpty() shouldBe false
    }

    @Test
    fun `선택할 태그가 없는 것으로 조회되면 대상 없음으로 확정한다`() {
        val state = TagPickerPagingState { MutableStateFlow(Result.success(settledEmptyPagingData())) }
        val selectablePagingData = state.selectableTagPagingData.cachedIn(scope)
        lateinit var items: LazyPagingItems<Tag>

        composeRule.setContent { items = selectablePagingData.collectAsLazyPagingItems() }
        composeRule.waitForIdle()

        items.itemCount shouldBe 0
        items.isConfirmedEmpty() shouldBe true
    }
}

private fun settledEmptyPagingData(): PagingData<Tag> =
    PagingData.empty(
        sourceLoadStates =
            LoadStates(
                refresh = LoadState.NotLoading(endOfPaginationReached = true),
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = LoadState.NotLoading(endOfPaginationReached = true),
            ),
    )
