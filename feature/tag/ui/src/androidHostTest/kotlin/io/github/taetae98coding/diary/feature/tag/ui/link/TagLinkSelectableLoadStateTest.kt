package io.github.taetae98coding.diary.feature.tag.ui.link

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.paging.isConfirmedEmpty
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagLinkSelectableTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.tag.ui.add.TagAddLinkViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.form.TagDetailLinkViewModel
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TagLinkSelectableLoadStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-c9f7e125-bb4c-46e3-9dab-906e275e0945 TagAdd에서 첫 조회가 실패하면 대상 없음으로 확정하지 않는다`() {
        val useCase = mockk<PageTagUseCase>()
        every { useCase(parameter = any()) } returns failedFlow()
        val viewModel = TagAddLinkViewModel(savedStateHandle = SavedStateHandle(), pageTagUseCase = useCase, getSelectedTagUseCase = mockk(relaxed = true))

        val items = collect(viewModel.selectableTagPagingData)

        items.itemCount shouldBe 0
        items.isConfirmedEmpty() shouldBe false
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun `TC-c9f7e125-bb4c-46e3-9dab-906e275e0945 TagDetail에서 첫 조회가 실패하면 대상 없음으로 확정하지 않는다`() {
        val useCase = mockk<PageTagLinkSelectableTagUseCase>()
        every { useCase(parameter = any()) } returns failedFlow()
        val viewModel =
            TagDetailLinkViewModel(
                id = Arb.kotlinUuid().next(),
                pageTagLinkSelectableTagUseCase = useCase,
                getLinkedTagUseCase = mockk(relaxed = true),
                addTagLinkUseCase = mockk(relaxed = true),
                removeTagLinkUseCase = mockk(relaxed = true),
            )

        val items = collect(viewModel.selectableTagPagingData)

        items.itemCount shouldBe 0
        items.isConfirmedEmpty() shouldBe false
        viewModel.viewModelScope.cancel()
    }

    private fun collect(pagingData: Flow<PagingData<Tag>>): LazyPagingItems<Tag> {
        lateinit var items: LazyPagingItems<Tag>

        composeRule.setContent { items = pagingData.collectAsLazyPagingItems() }
        composeRule.waitForIdle()

        return items
    }
}

private fun failedFlow(): Flow<Result<PagingData<Tag>>> = flowOf(Result.failure(IllegalStateException("first load failed")))
