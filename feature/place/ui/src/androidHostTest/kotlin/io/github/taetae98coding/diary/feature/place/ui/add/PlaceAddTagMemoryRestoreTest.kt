package io.github.taetae98coding.diary.feature.place.ui.add

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import io.github.taetae98coding.diary.compose.map.DiaryMapCoordinate
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProvider
import io.github.taetae98coding.diary.compose.place.toDiaryMapCoordinate
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.location.coordinate
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.place.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.place.ui.form.PlaceFormState
import io.github.taetae98coding.diary.feature.place.ui.form.rememberPlaceAddFormState
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1200dp")
class PlaceAddTagMemoryRestoreTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var restorationTesterHolder: StateRestorationTester

    @Test
    fun `TC-864fac96-d1d4-48bb-9bd0-fc845ab4ec8f TagDetail 장소 탭에서 진입했으면 메모리 정리 뒤 복원할 때 대상 태그와 더 고른 태그가 남는다`() {
        val targetTag = placeTestTag(title = TARGET_TAG_TITLE)
        val otherTag = placeTestTag(title = OTHER_TAG_TITLE)
        val viewModelList = setRestorablePlaceAddScreen(initialTagId = targetTag.id, tagList = listOf(targetTag, otherTag))
        composeRule.runOnIdle { viewModelList.last().add(tagId = otherTag.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()

        restore(viewModelList)

        composeRule.onNodeWithText(TARGET_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()
        viewModelList
            .last()
            .selectionUiState.value.tagIdSet shouldBe setOf(targetTag.id, otherTag.id)
    }

    @Test
    fun `TC-864fac96-d1d4-48bb-9bd0-fc845ab4ec8f 그 밖의 경로로 진입했으면 메모리 정리 뒤 복원할 때 고른 태그가 남는다`() {
        val tag = placeTestTag(title = OTHER_TAG_TITLE)
        val viewModelList = setRestorablePlaceAddScreen(initialTagId = null, tagList = listOf(tag))
        composeRule.runOnIdle { viewModelList.last().add(tagId = tag.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()

        restore(viewModelList)

        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()
        viewModelList
            .last()
            .selectionUiState.value.tagIdSet shouldBe setOf(tag.id)
    }

    @Test
    fun `TC-864fac96-d1d4-48bb-9bd0-fc845ab4ec8f 메모리 정리 뒤 복원하면 입력 내용과 컬러, 기본 지도를 다시 확인한 뒤의 지도 제공자와 위치가 복원된다`() {
        val coordinate = Arb.coordinate().next().toDiaryMapCoordinate()
        val restorationTester = StateRestorationTester(composeRule)
        val defaultProviderHistory = mutableListOf<MapProvider?>()
        lateinit var state: PlaceFormState
        restorationTester.setContent {
            // 화면을 만들 때마다 기본 지도는 확인하기 전까지 비어 있다가 확인된 값으로 바뀐다.
            var defaultProvider by remember { mutableStateOf<MapProvider?>(null) }
            LaunchedEffect(Unit) { defaultProvider = MapProvider.NAVER }
            defaultProviderHistory += defaultProvider
            state = rememberPlaceAddFormState(defaultProvider = defaultProvider)
        }
        var savedColor = Color.Unspecified
        composeRule.runOnIdle {
            state.titleState.setText(TYPED_TITLE)
            state.descriptionState.setText(TYPED_DESCRIPTION)
            state.addressState.setTextAndPlaceCursorAtEnd(TYPED_ADDRESS)
            state.setCoordinate(coordinate)
            // 컬러는 화면을 새로 만들 때마다 무작위로 정해지므로, 복원 뒤에도 같으면 복원된 것이다.
            savedColor = state.colorState.color
            state.mapState.select(DiaryMapProvider.GOOGLE)
            state.mapState.moveTo(coordinate)
        }
        val savedLatitude = composeRule.runOnIdle { state.latitudeState.text.toString() }
        val savedLongitude = composeRule.runOnIdle { state.longitudeState.text.toString() }

        defaultProviderHistory.clear()
        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            defaultProviderHistory shouldBe listOf(null, MapProvider.NAVER)
            state.mapState.provider shouldBe DiaryMapProvider.GOOGLE
            state.mapState.coordinate shouldBe coordinate
            state.titleState.text.toString() shouldBe TYPED_TITLE
            state.descriptionState.text.toString() shouldBe TYPED_DESCRIPTION
            state.addressState.text.toString() shouldBe TYPED_ADDRESS
            state.latitudeState.text.toString() shouldBe savedLatitude
            state.longitudeState.text.toString() shouldBe savedLongitude
            state.colorState.color shouldBe savedColor
        }
    }

    // 메모리 정리 뒤에는 태그 선택을 들고 있던 객체도 새로 만들어지므로, 앞선 객체의 저장 상태로 같은 진입 경로의 새 인스턴스를 만든다.
    private fun setRestorablePlaceAddScreen(
        initialTagId: Uuid?,
        tagList: List<Tag>,
    ): List<EntityAddTagViewModel> {
        val viewModelList = mutableListOf<EntityAddTagViewModel>()
        val savedStateHandleList = mutableListOf<SavedStateHandle>()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTesterHolder = restorationTester
        restorationTester.setContent {
            val tagViewModel = remember { tagViewModel(initialTagId = initialTagId, tagList = tagList, savedStateHandle = restoredSavedStateHandle(savedStateHandleList)).also(viewModelList::add) }

            PlaceAddScreenTestTheme {
                PlaceAddScreen(
                    addedResultRequestKey = null,
                    navigateToTagAdd = {},
                    tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                    navigateUp = {},
                    initialCoordinate = null,
                    addViewModel = remember { screenTestViewModel() },
                    searchViewModel = remember { searchScreenTestViewModel() },
                    navigateToTagDetail = {},
                    tagViewModel = tagViewModel,
                )
            }
        }
        composeRule.waitForIdle()

        return viewModelList
    }

    private fun restore(viewModelList: List<EntityAddTagViewModel>) {
        restorationTesterHolder.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        viewModelList.size shouldBe 2
    }

    // 선택한 태그 조회는 선택할 수 있는 태그 가운데 요청한 식별자의 태그를 돌려준다.
    private fun tagViewModel(
        initialTagId: Uuid?,
        tagList: List<Tag>,
        savedStateHandle: SavedStateHandle,
    ): EntityAddTagViewModel {
        val pageTagUseCase = mockk<PageTagUseCase>()
        every { pageTagUseCase(parameter = any()) } returns flowOf(Result.success(PagingData.from(tagList)))
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } answers {
            val tagIdSet = firstArg<Set<Uuid>>()
            flowOf(Result.success(tagList.filter { tag -> tag.id in tagIdSet }))
        }

        return EntityAddTagViewModel(
            savedStateHandle = savedStateHandle,
            initialTagId = initialTagId,
            pageTagUseCase = pageTagUseCase,
            getSelectedTagUseCase = getSelectedTagUseCase,
        )
    }

    // 시스템이 저장해 둔 값으로 새 저장 상태를 만들어, 복원된 객체가 앞선 객체의 값을 이어받게 한다.
    private fun restoredSavedStateHandle(savedStateHandleList: MutableList<SavedStateHandle>): SavedStateHandle {
        val savedStateHandle = savedStateHandleList.lastOrNull()?.let { previous -> SavedStateHandle(initialState = previous.keys().associateWith { key -> previous.get<Any?>(key) }) } ?: SavedStateHandle()
        savedStateHandleList += savedStateHandle

        return savedStateHandle
    }

    private companion object {
        private const val TARGET_TAG_TITLE = "PlaceAddRestoreTargetTag"
        private const val OTHER_TAG_TITLE = "PlaceAddRestoreOtherTag"
        private const val TYPED_TITLE = "복원할 장소"
        private const val TYPED_DESCRIPTION = "복원할 설명"
        private const val TYPED_ADDRESS = "복원할 주소"
    }
}
