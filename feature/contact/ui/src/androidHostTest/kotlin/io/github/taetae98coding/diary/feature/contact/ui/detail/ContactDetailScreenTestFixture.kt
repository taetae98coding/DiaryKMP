package io.github.taetae98coding.diary.feature.contact.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import io.github.taetae98coding.diary.compose.core.share.ContentSharer
import io.github.taetae98coding.diary.compose.core.share.ContentSharerFactory
import io.github.taetae98coding.diary.compose.memo.list.MemoListEffect
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.testing.viewmodel.TestViewModelFactory
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.contact.ContactDetail
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import io.github.taetae98coding.diary.core.model.memo.MemoDetail
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.feature.contact.ui.Res
import io.github.taetae98coding.diary.feature.contact.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.contact.ui.contact_detail_memo_empty_description
import io.github.taetae98coding.diary.feature.contact.ui.contact_detail_memo_empty_title
import io.github.taetae98coding.diary.feature.contact.ui.detail.memo.ContactDetailMemoViewModel
import io.github.taetae98coding.diary.feature.contact.ui.detail.tab.ContactDetailTab
import io.github.taetae98coding.diary.feature.contact.ui.detail.tab.ContactDetailTabState
import io.github.taetae98coding.diary.feature.contact.ui.detail.tab.rememberContactDetailTabState
import io.github.taetae98coding.diary.feature.contact.ui.detailTagScreenTestViewModel
import io.github.taetae98coding.diary.feature.contact.ui.form.ContactFormState
import io.github.taetae98coding.diary.feature.contact.ui.form.rememberContactDetailFormState
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.memo.EntityDetailMemoTab
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityDetailTagViewModel
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import kotlin.uuid.Uuid

internal const val DEFAULT_DETAIL_TAB_DESCRIPTION = "Contact detail"
internal const val DEFAULT_MEMO_TAB_DESCRIPTION = "Memo"
internal const val KOREAN_DETAIL_TAB_DESCRIPTION = "연락처 디테일"
internal const val KOREAN_MEMO_TAB_DESCRIPTION = "메모"
internal const val DEFAULT_MEMO_ADD_DESCRIPTION = "Add memo"
internal const val KOREAN_MEMO_ADD_DESCRIPTION = "메모 추가"
internal const val DEFAULT_UPDATE_DESCRIPTION = "Update contact"
internal val FIRST_CONTACT_ID: Uuid = Uuid.parse("00000000-0000-0000-0000-000000000001")

private const val EFFECT_BUFFER_CAPACITY = 8

// 메모 탭은 화면 안에서 ViewModel을 꺼내므로, 탭이 얻는 값은 대역 ViewModel이 붙잡는 이 흐름들로 테스트마다 바꾼다.
internal val memoPagingDataFlow = MutableStateFlow(PagingData.empty<MemoListItem>())
internal val memoListUiStateFlow = MutableStateFlow(SyncRefreshUiState())
internal val memoEffectFlow = MutableSharedFlow<MemoListEffect>(extraBufferCapacity = EFFECT_BUFFER_CAPACITY)

internal var memoViewModelRef: ContactDetailMemoViewModel? = null
    private set

internal var memoSyncViewModelRef: SyncRefreshViewModel? = null
    private set

private fun contactDetailTabViewModelFactory(): MetroViewModelFactory =
    TestViewModelFactory(
        viewModelProviders =
            mapOf(
                SyncRefreshViewModel::class to {
                    mockk<SyncRefreshViewModel>(relaxed = true)
                        .apply { every { uiState } returns memoListUiStateFlow }
                        .also { memoSyncViewModelRef = it }
                },
            ),
        manualAssistedFactoryProviders =
            mapOf(
                ContactDetailMemoViewModel.Factory::class to {
                    ContactDetailMemoViewModel.Factory { _, _ ->
                        mockk<ContactDetailMemoViewModel>(relaxed = true)
                            .apply {
                                every { memoPagingData } returns memoPagingDataFlow
                                every { sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.DEFAULT))
                                every { effect } returns memoEffectFlow
                            }.also { memoViewModelRef = it }
                    }
                },
            ),
    )

internal fun prepareContactDetailTabViewModels(
    memoPagingData: PagingData<MemoListItem> = PagingData.empty(),
    memoListUiState: SyncRefreshUiState = SyncRefreshUiState(),
) {
    memoPagingDataFlow.value = memoPagingData
    memoListUiStateFlow.value = memoListUiState
    memoViewModelRef = null
    memoSyncViewModelRef = null
}

@Composable
internal fun ContactDetailScreenTestHost(
    resultEventBus: ResultEventBus = ResultEventBus(),
    content: @Composable () -> Unit,
) {
    val viewModelStoreOwner =
        remember {
            object : ViewModelStoreOwner {
                override val viewModelStore: ViewModelStore = ViewModelStore()
            }
        }

    CompositionLocalProvider(
        LocalViewModelStoreOwner provides viewModelStoreOwner,
        LocalResultEventBus provides resultEventBus,
        LocalMetroViewModelFactory provides remember { contactDetailTabViewModelFactory() },
    ) {
        DiaryTheme(content = content)
    }
}

internal fun screenTestViewModel(
    uiState: StateFlow<ContactDetailUiState> = MutableStateFlow(ContactDetailUiState.Loading),
    effect: Flow<ContactDetailEffect> = emptyFlow(),
): ContactDetailViewModel {
    val viewModel = mockk<ContactDetailViewModel>()
    every { viewModel.uiState } returns uiState
    every { viewModel.effect } returns effect
    justRun { viewModel.update(detail = any<ContactDetail>()) }
    justRun { viewModel.toggleFavorite() }
    justRun { viewModel.delete() }
    return viewModel
}

internal fun ComposeContentTestRule.setContactDetailScreen(
    viewModel: ContactDetailViewModel,
    id: Uuid = FIRST_CONTACT_ID,
    memoPagingData: PagingData<MemoListItem> = PagingData.empty(),
    memoListUiState: SyncRefreshUiState = SyncRefreshUiState(),
    componentVisible: ContactDetailScaffoldComponentVisible = ContactDetailScaffoldComponentVisible(),
    navigateUp: () -> Unit = {},
    navigateToMemoAdd: () -> Unit = {},
    navigateToMemoDetail: (Uuid) -> Unit = {},
    navigateToMemoFinishedList: () -> Unit = {},
    navigateToTagAdd: () -> Unit = {},
    navigateToTagDetail: (Uuid) -> Unit = {},
    tagViewModel: EntityDetailTagViewModel = detailTagScreenTestViewModel(),
    resultEventBus: ResultEventBus = ResultEventBus(),
    contentSharerFactory: ContentSharerFactory = testContentSharerFactory(),
) {
    prepareContactDetailTabViewModels(memoPagingData = memoPagingData, memoListUiState = memoListUiState)

    setContent {
        ContactDetailScreenTestHost(resultEventBus = resultEventBus) {
            ContactDetailScreen(
                contentSharerFactory = contentSharerFactory,
                navigateUp = navigateUp,
                navigateToMemoAdd = navigateToMemoAdd,
                navigateToMemoDetail = navigateToMemoDetail,
                navigateToMemoFinishedList = navigateToMemoFinishedList,
                id = id,
                componentVisibleProvider = { componentVisible },
                contactViewModel = viewModel,
                navigateToTagAdd = navigateToTagAdd,
                navigateToTagDetail = navigateToTagDetail,
                tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                tagViewModel = tagViewModel,
            )
        }
    }
    waitForIdle()
}

// 공유를 다루지 않는 테스트는 아무 일도 하지 않는 공유 도구를 둔다.
internal fun testContentSharerFactory(contentSharer: ContentSharer = mockk(relaxed = true)): ContentSharerFactory =
    object : ContentSharerFactory {
        @Composable
        override fun rememberContentSharer(): ContentSharer = contentSharer
    }

internal fun ComposeContentTestRule.selectContactDetailTab(contentDescription: String) {
    onNodeWithContentDescription(contentDescription).performClick()
    waitForIdle()
}

/**
 * Scaffold는 떠 있는 버튼과 탭 내용을 슬롯으로 받으므로, Screen이 하는 조립을 그대로 두어 탭과 버튼의 표현을 함께 검증한다.
 */
@Composable
internal fun ContactDetailTestScaffold(
    onEvent: (ContactDetailScaffoldEvent) -> Unit,
    modifier: Modifier = Modifier,
    state: ContactFormState = rememberContactDetailFormState(),
    tabState: ContactDetailTabState = rememberContactDetailTabState(),
    uiStateProvider: () -> ContactDetailUiState = { ContactDetailUiState.Loading },
    componentVisibleProvider: () -> ContactDetailScaffoldComponentVisible = { ContactDetailScaffoldComponentVisible() },
    memoPagingItems: LazyPagingItems<MemoListItem> = remember { flowOf(PagingData.empty<MemoListItem>()) }.collectAsLazyPagingItems(),
    onMemoAdd: () -> Unit = {},
) {
    val isUpdateEnabled by rememberIsUpdateEnabled(state = state, uiStateProvider = uiStateProvider)

    ContactDetailScaffold(
        onEvent = onEvent,
        onTagPickerEvent = {},
        modifier = modifier,
        state = state,
        tabState = tabState,
        uiStateProvider = uiStateProvider,
        componentVisibleProvider = componentVisibleProvider,
        tabFloatingActionButton = { tab ->
            ContactDetailTabFloatingActionButton(
                tab = tab,
                onUpdate = { onEvent(ContactDetailScaffoldEvent.ClickUpdate) },
                onMemoAdd = onMemoAdd,
                isUpdateVisible = isUpdateEnabled,
                isUpdateInProgressProvider = { (uiStateProvider() as? ContactDetailUiState.Content)?.isUpdateInProgress == true },
            )
        },
    ) { tab ->
        when (tab) {
            ContactDetailTab.DETAIL ->
                ContactDetailScaffoldContent(
                    onFormEvent = {},
                    modifier = Modifier.fillMaxSize(),
                    state = state,
                    uiStateProvider = uiStateProvider,
                )

            ContactDetailTab.MEMO ->
                EntityDetailMemoTab(
                    emptyTitle = stringResource(Res.string.contact_detail_memo_empty_title),
                    emptyDescription = stringResource(Res.string.contact_detail_memo_empty_description),
                    onEvent = {},
                    onMemoListEvent = {},
                    modifier = Modifier.fillMaxSize(),
                    memoPagingItems = memoPagingItems,
                )
        }
    }
}

internal fun contactMemo(
    title: String,
    dateTime: MemoDateTime? = null,
): Memo =
    Arb
        .memo()
        .next()
        .copy(
            detail = Arb.memoDetail().next().copy(title = title, dateTime = dateTime),
            updatedAt = Arb.secondPrecisionInstant().next(),
            createdAt = Arb.secondPrecisionInstant().next(),
        )

internal fun contactMemoPagingData(
    itemList: List<MemoListItem>,
    refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = true),
    append: LoadState = LoadState.NotLoading(endOfPaginationReached = true),
): PagingData<MemoListItem> =
    PagingData.from(
        data = itemList,
        sourceLoadStates =
            LoadStates(
                refresh = refresh,
                prepend = LoadState.NotLoading(endOfPaginationReached = true),
                append = append,
            ),
    )

internal fun allDayMemoDateTime(date: LocalDate): MemoDateTime.AllDay = MemoDateTime.AllDay(dateRange = date..date)
