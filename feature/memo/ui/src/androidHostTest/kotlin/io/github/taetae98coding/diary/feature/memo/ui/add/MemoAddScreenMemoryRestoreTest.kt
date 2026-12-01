package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.core.input.DiaryDateTimeInputValue
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.feature.core.tag.PrimaryTagSelectionUiState
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.ui.TEST_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.memo.ui.contact.testContact
import io.github.taetae98coding.diary.feature.memo.ui.gemini.screenTestGeminiViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.screenTestPlacePickerMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.testPlace
import io.github.taetae98coding.diary.feature.memo.ui.restoredCopy
import io.github.taetae98coding.diary.feature.memo.ui.tag.hasPrimaryTagState
import io.github.taetae98coding.diary.feature.memo.ui.web.testWeb
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoAddScreenMemoryRestoreTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var restorationTesterHolder: StateRestorationTester

    private var launchCount by mutableIntStateOf(0)

    // 복원된 화면이 새 상태 객체를 만들기 직전에 바꾸므로 snapshot state가 아닌 일반 변수로 둔다.
    private var savedStateHandle = SavedStateHandle()

    @Test
    fun `TC-9db0aae0-58ad-4471-8109-4658008d6b1a TagDetail 메모 탭에서 진입해 바꾼 대표 태그는 시스템이 앱을 정리한 뒤 복원해도 그대로다`() {
        val targetTag = Arb.tag(title = TARGET_TAG_TITLE, isFinished = false).next()
        val otherTag = Arb.tag(title = OTHER_TAG_TITLE, isFinished = false).next()
        val viewModelsList =
            setRestorableMemoAddScreen { savedStateHandle ->
                screenTestRealViewModel(initialPrimaryTagId = targetTag.id, tagList = listOf(targetTag, otherTag), savedStateHandle = savedStateHandle)
            }
        composeRule.runOnIdle { viewModelsList.last().tagViewModel.selectPrimaryTag(tagId = otherTag.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()

        restore(viewModelsList)

        composeRule.onNodeWithText(TARGET_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
        viewModelsList
            .last()
            .tagViewModel
            .currentSelection() shouldBe PrimaryTagSelectionUiState(tagIdSet = setOf(targetTag.id, otherTag.id), primaryTagId = otherTag.id)
    }

    @Test
    fun `TC-9db0aae0-58ad-4471-8109-4658008d6b1a 고른 장소는 시스템이 앱을 정리한 뒤 복원해도 그대로다`() {
        val place = testPlace(title = PLACE_TITLE)
        val viewModelsList = setRestorableMemoAddScreen { savedStateHandle -> screenTestRealViewModel(placeList = listOf(place), savedStateHandle = savedStateHandle) }
        composeRule.runOnIdle { viewModelsList.last().placeViewModel.selectPlace(placeId = place.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(PLACE_TITLE).assertExists()

        restore(viewModelsList)

        composeRule.onNodeWithText(PLACE_TITLE).assertExists()
        viewModelsList
            .last()
            .placeViewModel
            .currentSelection()
            .placeIdSet shouldBe setOf(place.id)
    }

    @Test
    fun `TC-9db0aae0-58ad-4471-8109-4658008d6b1a 고른 웹 항목은 시스템이 앱을 정리한 뒤 복원해도 그대로다`() {
        val web = testWeb(title = WEB_TITLE)
        val viewModelsList = setRestorableMemoAddScreen { savedStateHandle -> screenTestRealViewModel(webList = listOf(web), savedStateHandle = savedStateHandle) }
        composeRule.runOnIdle { viewModelsList.last().webViewModel.selectWeb(webId = web.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(WEB_TITLE).assertExists()

        restore(viewModelsList)

        composeRule.onNodeWithText(WEB_TITLE).assertExists()
        viewModelsList
            .last()
            .webViewModel
            .currentSelection()
            .webIdSet shouldBe setOf(web.id)
    }

    @Test
    fun `TC-9db0aae0-58ad-4471-8109-4658008d6b1a 고른 연락처는 시스템이 앱을 정리한 뒤 복원해도 그대로다`() {
        val contact = testContact(name = CONTACT_NAME)
        val viewModelsList = setRestorableMemoAddScreen { savedStateHandle -> screenTestRealViewModel(contactList = listOf(contact), savedStateHandle = savedStateHandle) }
        composeRule.runOnIdle { viewModelsList.last().contactViewModel.selectContact(contactId = contact.contact.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(CONTACT_NAME).assertExists()

        restore(viewModelsList)

        composeRule.onNodeWithText(CONTACT_NAME).assertExists()
        viewModelsList
            .last()
            .contactViewModel
            .currentSelection()
            .contactIdSet shouldBe setOf(contact.contact.id)
    }

    @Test
    fun `TC-5e4cd809-9061-411a-ba45-dcc116a4e91e 앱을 다시 실행한 뒤 MemoHome에서 새로 진입하면 이전 선택이 없는 상태로 시작한다`() {
        assertSelectionClearedAfterRelaunch(navKey = MemoAddNavKey())
    }

    @Test
    fun `TC-5e4cd809-9061-411a-ba45-dcc116a4e91e 앱을 다시 실행한 뒤 캘린더 홈이나 황금연휴 화면에서 기간을 선택해 새로 진입하면 이전 선택이 없는 상태로 시작한다`() {
        assertSelectionClearedAfterRelaunch(
            navKey =
                MemoAddNavKey(
                    initialDateRange =
                        MemoAddNavKey.InitialDateRange(
                            start = LocalDate(year = 2026, month = Month.JULY, day = 14),
                            endInclusive = LocalDate(year = 2026, month = Month.JULY, day = 17),
                        ),
                ),
        )
    }

    @Test
    fun `TC-5e4cd809-9061-411a-ba45-dcc116a4e91e 앱을 다시 실행한 뒤 캘린더 시간표 화면에서 기간을 선택해 새로 진입하면 이전 선택이 없는 상태로 시작한다`() {
        val date = LocalDate(year = 2026, month = Month.JULY, day = 14)
        assertSelectionClearedAfterRelaunch(
            navKey =
                MemoAddNavKey(
                    initialDateTimeRange =
                        MemoAddNavKey.InitialDateTimeRange(
                            start = LocalDateTime(date = date, time = LocalTime(hour = 9, minute = 0)),
                            endInclusive = LocalDateTime(date = date, time = LocalTime(hour = 10, minute = 0)),
                        ),
                ),
        )
    }

    @Test
    fun `TC-00ba6723-b40c-46de-85bc-d879183158b1 앱을 다시 실행한 뒤 TagDetail 메모 탭에서 새로 진입하면 대상 태그만 대표 태그로 선택된다`() {
        val targetTag = Arb.tag(title = TARGET_TAG_TITLE, isFinished = false).next()
        val otherTag = Arb.tag(title = OTHER_TAG_TITLE, isFinished = false).next()
        val viewModelsList =
            setRelaunchableMemoAddScreen {
                screenTestRealViewModel(initialPrimaryTagId = targetTag.id, tagList = listOf(targetTag, otherTag))
            }
        composeRule.runOnIdle { viewModelsList.last().tagViewModel.selectPrimaryTag(tagId = otherTag.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(TARGET_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertExists()

        relaunch(viewModelsList)

        composeRule.onNodeWithText(TARGET_TAG_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_TAG_TITLE).assertDoesNotExist()
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)
        viewModelsList
            .last()
            .tagViewModel
            .currentSelection()
            .tagIdSet shouldBe setOf(targetTag.id)
        viewModelsList
            .last()
            .tagViewModel
            .currentSelection()
            .primaryTagId shouldBe targetTag.id
    }

    @Test
    fun `TC-4c0eec42-5097-496d-8425-2cc27213ebfa 앱을 다시 실행한 뒤 ContactDetail 메모 탭에서 새로 진입하면 대상 연락처만 선택된다`() {
        val targetContact = testContact(name = CONTACT_NAME)
        val otherContact = testContact(name = OTHER_CONTACT_NAME)
        val viewModelsList =
            setRelaunchableMemoAddScreen {
                screenTestRealViewModel(initialContactId = targetContact.contact.id, contactList = listOf(targetContact, otherContact))
            }
        composeRule.runOnIdle { viewModelsList.last().contactViewModel.selectContact(contactId = otherContact.contact.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(CONTACT_NAME).assertExists()
        composeRule.onNodeWithText(OTHER_CONTACT_NAME).assertExists()

        relaunch(viewModelsList)

        composeRule.onNodeWithText(CONTACT_NAME).assertExists()
        composeRule.onNodeWithText(OTHER_CONTACT_NAME).assertDoesNotExist()
        viewModelsList
            .last()
            .contactViewModel
            .currentSelection()
            .contactIdSet shouldBe setOf(targetContact.contact.id)
    }

    @Test
    fun `TC-4c0eec42-5097-496d-8425-2cc27213ebfa 앱을 다시 실행한 뒤 PlaceDetail 메모 탭에서 새로 진입하면 대상 장소만 선택된다`() {
        val targetPlace = testPlace(title = PLACE_TITLE)
        val otherPlace = testPlace(title = OTHER_PLACE_TITLE)
        val viewModelsList =
            setRelaunchableMemoAddScreen {
                screenTestRealViewModel(initialPlaceId = targetPlace.id, placeList = listOf(targetPlace, otherPlace))
            }
        composeRule.runOnIdle { viewModelsList.last().placeViewModel.selectPlace(placeId = otherPlace.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(PLACE_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_PLACE_TITLE).assertExists()

        relaunch(viewModelsList)

        composeRule.onNodeWithText(PLACE_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_PLACE_TITLE).assertDoesNotExist()
        viewModelsList
            .last()
            .placeViewModel
            .currentSelection()
            .placeIdSet shouldBe setOf(targetPlace.id)
    }

    @Test
    fun `TC-4c0eec42-5097-496d-8425-2cc27213ebfa 앱을 다시 실행한 뒤 WebDetail 메모 탭에서 새로 진입하면 대상 웹 항목만 선택된다`() {
        val targetWeb = testWeb(title = WEB_TITLE)
        val otherWeb = testWeb(title = OTHER_WEB_TITLE)
        val viewModelsList =
            setRelaunchableMemoAddScreen {
                screenTestRealViewModel(initialWebId = targetWeb.id, webList = listOf(targetWeb, otherWeb))
            }
        composeRule.runOnIdle { viewModelsList.last().webViewModel.selectWeb(webId = otherWeb.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(WEB_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_WEB_TITLE).assertExists()

        relaunch(viewModelsList)

        composeRule.onNodeWithText(WEB_TITLE).assertExists()
        composeRule.onNodeWithText(OTHER_WEB_TITLE).assertDoesNotExist()
        viewModelsList
            .last()
            .webViewModel
            .currentSelection()
            .webIdSet shouldBe setOf(targetWeb.id)
    }

    @Test
    fun `TC-1545faf2-e1e7-4d56-9b62-d34a85df6ec2 앱을 다시 실행한 뒤 새로 진입하면 이전 작성 내용 없이 새로운 입력 상태로 시작한다`() {
        val viewModelsList = setRelaunchableMemoAddScreen { screenTestRealViewModel() }
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(TYPED_TITLE)
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput(TYPED_DESCRIPTION)
        composeRule.onNode(hasRole(Role.Switch)).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(TYPED_TITLE).assertExists()
        composeRule.onNode(hasRole(Role.Switch)).assertIsOn()
        val colorBeforeRelaunch = composeRule.colorHexText()

        relaunch(viewModelsList)

        composeRule.onNodeWithText(TYPED_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(TYPED_DESCRIPTION).assertDoesNotExist()
        composeRule.onNode(hasRole(Role.Switch)).assertIsOff()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsFocused()
        // 무작위 컬러가 우연히 같을 확률은 약 1,600만 분의 1이라 새 컬러 제시를 값의 변화로 판정한다.
        composeRule.colorHexText() shouldNotBe colorBeforeRelaunch
    }

    private fun assertSelectionClearedAfterRelaunch(navKey: MemoAddNavKey) {
        val firstTag = Arb.tag(title = TARGET_TAG_TITLE, isFinished = false).next()
        val secondTag = Arb.tag(title = OTHER_TAG_TITLE, isFinished = false).next()
        val web = testWeb(title = WEB_TITLE)
        val contact = testContact(name = CONTACT_NAME)
        val place = testPlace(title = PLACE_TITLE)
        val viewModelsList =
            setRelaunchableMemoAddScreen(initialDateTime = navKey.initialDateTime()) {
                screenTestRealViewModel(
                    tagList = listOf(firstTag, secondTag),
                    webList = listOf(web),
                    contactList = listOf(contact),
                    placeList = listOf(place),
                )
            }
        composeRule.runOnIdle {
            viewModelsList.last().tagViewModel.selectTag(tagId = firstTag.id)
            viewModelsList.last().tagViewModel.selectPrimaryTag(tagId = secondTag.id)
            viewModelsList.last().webViewModel.selectWeb(webId = web.id)
            viewModelsList.last().contactViewModel.selectContact(contactId = contact.contact.id)
            viewModelsList.last().placeViewModel.selectPlace(placeId = place.id)
        }
        composeRule.waitForIdle()
        listOf(TARGET_TAG_TITLE, OTHER_TAG_TITLE, WEB_TITLE, CONTACT_NAME, PLACE_TITLE).forEach { text ->
            composeRule.onNodeWithText(text).assertExists()
        }
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(1)

        relaunch(viewModelsList)

        listOf(TARGET_TAG_TITLE, OTHER_TAG_TITLE, WEB_TITLE, CONTACT_NAME, PLACE_TITLE).forEach { text ->
            composeRule.onNodeWithText(text).assertDoesNotExist()
        }
        composeRule.onAllNodes(hasPrimaryTagState()).assertCountEquals(0)
        val relaunchedViewModels = viewModelsList.last()
        relaunchedViewModels.tagViewModel.currentSelection().tagIdSet shouldBe emptySet()
        relaunchedViewModels.tagViewModel.currentSelection().primaryTagId shouldBe null
        relaunchedViewModels.webViewModel.currentSelection().webIdSet shouldBe emptySet()
        relaunchedViewModels.contactViewModel.currentSelection().contactIdSet shouldBe emptySet()
        relaunchedViewModels.placeViewModel.currentSelection().placeIdSet shouldBe emptySet()
    }

    // 메모리 정리 뒤에는 선택을 들고 있던 상태 객체도 새로 만들어지고, 저장해 둔 값만 담은 SavedStateHandle을 받는다.
    private fun setRestorableMemoAddScreen(createViewModels: (SavedStateHandle) -> MemoAddScreenViewModels): List<MemoAddScreenViewModels> {
        val viewModelsList = mutableListOf<MemoAddScreenViewModels>()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTesterHolder = restorationTester
        restorationTester.setContent {
            val viewModels = remember { createViewModels(savedStateHandle).also(viewModelsList::add) }

            MemoAddScreenTestTheme {
                MemoryRestoreTestMemoAddScreen(viewModels = viewModels)
            }
        }
        composeRule.waitForIdle()

        return viewModelsList
    }

    private fun restore(viewModelsList: List<MemoAddScreenViewModels>) {
        savedStateHandle = savedStateHandle.restoredCopy()
        restorationTesterHolder.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        viewModelsList.size shouldBe 2
    }

    // 앱을 다시 실행하면 저장해 둔 화면 상태가 없고 선택을 들고 있던 상태 객체도 새로 만들어지므로,
    // 새 키로 저장 상태 없이 같은 진입 경로의 새 인스턴스와 함께 화면을 다시 구성한다.
    private fun setRelaunchableMemoAddScreen(
        initialDateTime: DiaryDateTimeInputValue? = null,
        createViewModels: () -> MemoAddScreenViewModels,
    ): List<MemoAddScreenViewModels> {
        val viewModelsList = mutableListOf<MemoAddScreenViewModels>()
        composeRule.setContent {
            key(launchCount) {
                val viewModels = remember { createViewModels().also(viewModelsList::add) }

                MemoAddScreenTestTheme {
                    MemoryRestoreTestMemoAddScreen(viewModels = viewModels, initialDateTime = initialDateTime)
                }
            }
        }
        composeRule.waitForIdle()

        return viewModelsList
    }

    private fun relaunch(viewModelsList: List<MemoAddScreenViewModels>) {
        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()
        viewModelsList.size shouldBe 2
    }

    private companion object {
        private const val TYPED_TITLE = "MemoryRestoreTypedTitle"
        private const val TYPED_DESCRIPTION = "MemoryRestoreTypedDescription"
        private const val TARGET_TAG_TITLE = "MemoryRestoreTargetTag"
        private const val OTHER_TAG_TITLE = "MemoryRestoreOtherTag"
        private const val PLACE_TITLE = "MemoryRestorePlace"
        private const val WEB_TITLE = "MemoryRestoreWeb"
        private const val CONTACT_NAME = "MemoryRestoreContact"
        private const val OTHER_PLACE_TITLE = "MemoryRestoreOtherPlace"
        private const val OTHER_WEB_TITLE = "MemoryRestoreOtherWeb"
        private const val OTHER_CONTACT_NAME = "MemoryRestoreOtherContact"

        private fun hasRole(role: Role): SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
    }
}

@Composable
private fun MemoryRestoreTestMemoAddScreen(
    viewModels: MemoAddScreenViewModels,
    initialDateTime: DiaryDateTimeInputValue? = null,
) {
    MemoAddScreen(
        addRequestKey = TEST_ADD_REQUEST_KEY,
        addViewModel = viewModels.viewModel,
        tagViewModel = viewModels.tagViewModel,
        webViewModel = viewModels.webViewModel,
        contactViewModel = viewModels.contactViewModel,
        placeViewModel = viewModels.placeViewModel,
        placeMapViewModel = remember { screenTestPlaceMapViewModel() },
        placePickerMapViewModel = remember { screenTestPlacePickerMapViewModel() },
        geminiViewModel = remember { screenTestGeminiViewModel() },
        navigateUp = {},
        navigateToTagAdd = {},
        navigateToTagDetail = {},
        navigateToWebAdd = {},
        navigateToWebDetail = {},
        navigateToContactAdd = {},
        navigateToContactDetail = {},
        navigateToPlaceAdd = {},
        navigateToPlaceDetail = {},
        navigateToGeminiSetting = {},
        initialTitle = "",
        initialDescription = "",
        initialDateTime = initialDateTime,
        componentVisibleProvider = { MemoAddScaffoldComponentVisible() },
        isStandalone = true,
    )
}
