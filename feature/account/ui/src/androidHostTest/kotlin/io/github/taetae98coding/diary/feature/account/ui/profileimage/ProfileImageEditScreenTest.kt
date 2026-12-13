@file:OptIn(DelicateCoilApi::class)

package io.github.taetae98coding.diary.feature.account.ui.profileimage

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import coil3.test.FakeImageLoaderEngine
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.file.FileUri
import io.github.taetae98coding.diary.core.model.image.ImageCropRegion
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.core.testing.file.fileUri
import io.github.taetae98coding.diary.feature.account.api.ProfileImageEditNavKey
import io.github.taetae98coding.diary.feature.account.api.ProfileNavKey
import io.github.taetae98coding.diary.feature.account.ui.photo.ActivityResultRegistryHarness
import io.github.taetae98coding.diary.feature.account.ui.photo.AndroidPhotoPickerFactory
import io.github.taetae98coding.diary.feature.account.ui.photo.PhotoPickResult
import io.github.taetae98coding.diary.feature.account.ui.photo.PhotoPicker
import io.github.taetae98coding.diary.feature.account.ui.photo.PhotoPickerFactory
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ProfileImageEditScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    // 다시 읽었는지 확인하는 사진은 읽을 때마다 센다. 다시 고를 사진은 처음 읽을 때만 읽지 못한다.
    private val readCountMap = mutableMapOf<FileUri, Int>()

    @Before
    fun setUp() {
        setImageLoader(isEveryPhotoUnreadable = false)
    }

    private fun setImageLoader(
        isEveryPhotoUnreadable: Boolean,
        countedUri: FileUri? = null,
        rereadUri: FileUri? = null,
    ) {
        val builder = FakeImageLoaderEngine.Builder()
        if (isEveryPhotoUnreadable) {
            builder.intercept({ true }) { chain ->
                ErrorResult(image = null, request = chain.request, throwable = IllegalStateException(UNREADABLE_PHOTO_MESSAGE))
            }
        }
        val engine =
            builder
                .intercept(LANDSCAPE_URI, ColorImage(color = IMAGE_COLOR, width = LANDSCAPE_WIDTH, height = LANDSCAPE_HEIGHT))
                .intercept(PORTRAIT_URI, ColorImage(color = IMAGE_COLOR, width = LANDSCAPE_HEIGHT, height = LANDSCAPE_WIDTH))
                .intercept(SQUARE_URI, ColorImage(color = IMAGE_COLOR, width = SQUARE_SIZE, height = SQUARE_SIZE))
                .intercept({ data -> data == UNREADABLE_URI }) { chain ->
                    ErrorResult(image = null, request = chain.request, throwable = IllegalStateException(UNREADABLE_PHOTO_MESSAGE))
                }.intercept({ data -> data == LOADING_URI }) { awaitCancellation() }
                .intercept({ data -> data == countedUri?.value || data == rereadUri?.value }) { chain ->
                    val uri = FileUri(chain.request.data as String)
                    val readCount = readCountMap.getOrElse(uri) { 0 } + 1
                    readCountMap[uri] = readCount
                    if (uri == rereadUri && readCount == 1) {
                        ErrorResult(image = null, request = chain.request, throwable = IllegalStateException(UNREADABLE_PHOTO_MESSAGE))
                    } else {
                        SuccessResult(image = ColorImage(color = IMAGE_COLOR, width = LANDSCAPE_WIDTH, height = LANDSCAPE_HEIGHT), request = chain.request)
                    }
                }.build()

        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(RuntimeEnvironment.getApplication())
                .components { add(engine) }
                .build(),
        )
    }

    @After
    fun tearDown() {
        SingletonImageLoader.reset()
    }

    @Test
    fun `TC-5422d4c0-5388-40ea-b1fc-316e0041c35d 진입하면 사진이 없는 상태로 시작하고 반영을 실행할 수 없다`() {
        setProfileImageEditScreen(viewModel = screenTestViewModel())

        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsEnabled()
    }

    @Test
    fun `TC-5d7e7160-a576-4400-98c4-2cdac8c64ea5 사진 선택을 실행하면 사진 선택 도구를 연다`() {
        val photoPickerFactory = screenTestPhotoPickerFactory()
        setProfileImageEditScreen(viewModel = screenTestViewModel(), photoPickerFactory = photoPickerFactory)

        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { photoPickerFactory.photoPicker.open() }
    }

    @Test
    fun `TC-ae7330e6-2b67-4116-9a78-6f58a737250f 사진을 고르면 그 사진이 표시되고 반영을 실행할 수 있다`() {
        setProfileImageEditScreen(viewModel = screenTestViewModel(), photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI))

        choosePhoto()
        awaitReady()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsEnabled()
    }

    @Test
    fun `TC-03d3f5c9-d908-4add-a632-5f0d026d5b94 고른 사진을 읽는 동안 불러오는 중을 표시하고 반영을 실행할 수 없다`() {
        setProfileImageEditScreen(viewModel = screenTestViewModel(), photoPickerFactory = screenTestPhotoPickerFactory(LOADING_URI))

        choosePhoto()

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-53175d82-19be-4e9b-9db5-f4f8e194bf4e 다른 사진을 고르면 새 사진의 처음 상태로 바뀐다`() {
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI, SQUARE_URI))
        choosePhoto()
        awaitReady()
        // 정사각형 사진은 영역이 항상 전체라 옮기기만 해서는 이전 영역이 남았는지 구분할 수 없으므로, 키워서 영역을 줄여 둔다.
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput {
            pinch(
                start0 = Offset(center.x - width * NARROW_PINCH_RATIO, center.y),
                end0 = Offset(center.x - width * WIDE_PINCH_RATIO, center.y),
                start1 = Offset(center.x + width * NARROW_PINCH_RATIO, center.y),
                end1 = Offset(center.x + width * WIDE_PINCH_RATIO, center.y),
            )
        }
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }

        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        val regions = capturedRegions(viewModel = viewModel, uri = FileUri(SQUARE_URI))
        regions.size shouldBe 1
        regions.single() shouldBe ImageCropRegion.FULL
    }

    @Test
    fun `TC-9fbb058a-e50b-4961-b56a-b042b875b440 같은 사진을 다시 고르면 그 사진을 다시 읽어 처음 상태의 영역으로 표시한다`() {
        val uri = Arb.fileUri().next()
        setImageLoader(isEveryPhotoUnreadable = false, countedUri = uri)
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(uri.value, uri.value))
        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }

        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        readCountMap[uri] shouldBe 2
        capturedRegions(viewModel = viewModel, uri = uri).single().shouldBeCloseTo(LANDSCAPE_INITIAL_REGION)
    }

    @Test
    fun `TC-9fbb058a-e50b-4961-b56a-b042b875b440 화면이 다시 만들어진 뒤 같은 사진을 다시 골라도 그 사진을 다시 읽는다`() {
        val uri = Arb.fileUri().next()
        setImageLoader(isEveryPhotoUnreadable = false, countedUri = uri)
        val photoPickerFactory = screenTestPhotoPickerFactory(uri.value, uri.value)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                ProfileImageEditScreen(navigateUp = {}, photoPickerFactory = photoPickerFactory, viewModel = screenTestViewModel())
            }
        }
        choosePhoto()
        awaitReady()
        restorationTester.emulateSavedInstanceStateRestore()
        awaitReady()
        val readCountBeforePick = readCountMap.getValue(uri)

        choosePhoto()
        awaitReady()

        readCountMap[uri] shouldBe readCountBeforePick + 1
    }

    @Test
    fun `TC-af35817c-e7b3-4162-ab0d-f13acb70ebf2 읽을 수 없던 사진을 다시 고르면 다시 읽는다`() {
        val uri = Arb.fileUri().next()
        setImageLoader(isEveryPhotoUnreadable = false, rereadUri = uri)
        setProfileImageEditScreen(viewModel = screenTestViewModel(), photoPickerFactory = screenTestPhotoPickerFactory(uri.value, uri.value))
        choosePhoto()
        awaitText(DEFAULT_UNREADABLE_MESSAGE)

        choosePhoto()
        awaitReady()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertDoesNotExist()
        readCountMap[uri] shouldBe 2
    }

    @Test
    fun `TC-a7e4a2ea-4257-4670-b3ee-d5e2ffb17ff5 사진을 골랐지만 넘겨받지 못하면 사진을 읽을 수 없다고 알린다`() {
        setProfileImageEditScreen(
            viewModel = screenTestViewModel(),
            photoPickerFactory = screenTestPhotoPickerFactory(resultList = listOf(PhotoPickResult.Unreadable)),
        )

        choosePhoto()

        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsEnabled()
    }

    @Test
    fun `TC-a7cf0f87-e9f6-463a-b5ac-992fb6149947 사진 선택을 취소하면 보고 있던 사진과 영역을 유지한다`() {
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI, null))
        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }

        choosePhoto()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        val region = capturedRegions(viewModel = viewModel, uri = FileUri(LANDSCAPE_URI)).single()
        region.right shouldBe (1F plusOrMinus TOLERANCE)
        region.width shouldBe (LANDSCAPE_INITIAL_WIDTH plusOrMinus TOLERANCE)
    }

    @Test
    fun `TC-f1a3226a-010c-46da-97fb-6ca0366d46d3 사진이 없을 때 사진 선택을 취소하면 사진이 없는 상태를 유지한다`() {
        setProfileImageEditScreen(viewModel = screenTestViewModel(), photoPickerFactory = screenTestPhotoPickerFactory(null))

        choosePhoto()

        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-bb861a92-b891-466e-ab45-0cd2e1c7599d 반영 중에는 진행 상태를 표시하고 다른 조작을 할 수 없다`() {
        val uiState = MutableStateFlow(ProfileImageEditUiState())
        val viewModel = screenTestViewModel(uiState = uiState)
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI))
        choosePhoto()
        awaitReady()

        composeRule.runOnIdle { uiState.value = ProfileImageEditUiState(isInProgress = true) }
        composeRule.waitForIdle()

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        repeat(PUSH_COUNT) {
            composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }
        }
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { pinch(start0 = center, end0 = centerLeft, start1 = center, end1 = centerRight) }
        composeRule.waitForIdle()

        verify(exactly = 0) { viewModel.changeProfileImage(uri = any(), cropRegion = any()) }

        composeRule.runOnIdle { uiState.value = ProfileImageEditUiState(isInProgress = false) }
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        capturedRegions(viewModel = viewModel, uri = FileUri(LANDSCAPE_URI)).single().shouldBeCloseTo(LANDSCAPE_INITIAL_REGION)
    }

    @Test
    fun `TC-27e9cf0d-bf8c-4d0e-bc17-b25b153978a6 반영에 성공하면 이전 화면으로 돌아간다`() {
        var navigateUpCount = 0
        val effect = MutableSharedFlow<ProfileImageEditEffect>(extraBufferCapacity = 1)
        val viewModel = screenTestViewModel(effect = effect)
        every { viewModel.changeProfileImage(uri = any(), cropRegion = any()) } answers { effect.tryEmit(ProfileImageEditEffect.ChangeSucceeded) }
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI), navigateUp = { navigateUpCount += 1 })
        choosePhoto()
        awaitReady()

        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 1
    }

    @Test
    fun `TC-119e2591-2076-492c-9401-9b535f74df81 반영에 실패하면 화면을 유지하고 실패를 알린다`() {
        var navigateUpCount = 0
        val effect = MutableSharedFlow<ProfileImageEditEffect>(extraBufferCapacity = 1)
        val viewModel = screenTestViewModel(effect = effect)
        every { viewModel.changeProfileImage(uri = any(), cropRegion = any()) } answers { effect.tryEmit(ProfileImageEditEffect.ChangeFailed) }
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI), navigateUp = { navigateUpCount += 1 })
        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }

        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 0
        composeRule.onNodeWithText(DEFAULT_FAILED_MESSAGE).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsEnabled()

        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        val regions = capturedRegions(viewModel = viewModel, uri = FileUri(LANDSCAPE_URI))
        regions.size shouldBe 2
        regions[1] shouldBe regions[0]
        regions[1].right shouldBe (1F plusOrMinus TOLERANCE)
    }

    @Test
    fun `TC-2162ce44-89e7-4652-9aee-83e0e60fd6d3 사진을 읽을 수 없으면 읽기 실패를 알리고 반영을 실행할 수 없다`() {
        setProfileImageEditScreen(viewModel = screenTestViewModel(), photoPickerFactory = screenTestPhotoPickerFactory(UNREADABLE_URI))

        choosePhoto()
        awaitText(DEFAULT_UNREADABLE_MESSAGE)

        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsEnabled()
    }

    @Test
    fun `TC-c8721d7a-b4b0-4938-b5ee-8df36ee8206b 읽을 수 없는 상태에서 읽을 수 있는 사진을 고르면 반영을 실행할 수 있다`() {
        setProfileImageEditScreen(viewModel = screenTestViewModel(), photoPickerFactory = screenTestPhotoPickerFactory(UNREADABLE_URI, LANDSCAPE_URI))
        choosePhoto()
        awaitText(DEFAULT_UNREADABLE_MESSAGE)

        choosePhoto()
        awaitReady()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertIsDisplayed()
    }

    @Test
    fun `TC-e68aa605-192e-4518-b69e-4fbb2c5084f3 뒤로가면 반영하지 않고 이전 화면으로 돌아간다`() {
        var navigateUpCount = 0
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI), navigateUp = { navigateUpCount += 1 })
        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 1
        verify(exactly = 0) { viewModel.changeProfileImage(uri = any(), cropRegion = any()) }
    }

    @Test
    fun `TC-98fe5832-7c44-4a99-82fd-9d3c2b312e36 반영 중에 뒤로가면 결과를 기다리지 않고 돌아간다`() {
        var navigateUpCount = 0
        val uiState = MutableStateFlow(ProfileImageEditUiState())
        val viewModel = screenTestViewModel(uiState = uiState)
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI), navigateUp = { navigateUpCount += 1 })
        choosePhoto()
        awaitReady()
        composeRule.runOnIdle { uiState.value = ProfileImageEditUiState(isInProgress = true) }

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        navigateUpCount shouldBe 1
    }

    @Test
    fun `TC-f889e1d0-a32b-4422-a7c6-7fef8c52e73b 처음 상태의 남길 영역은 사진 가운데의 짧은 변 정사각형이다`() {
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(
            viewModel = viewModel,
            photoPickerFactory = screenTestPhotoPickerFactory(*INITIAL_REGION_CASES.map { (uri, _) -> uri }.toTypedArray()),
        )

        INITIAL_REGION_CASES.forEach { (uri, expected) ->
            choosePhoto()
            awaitReady()

            composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
            composeRule.waitForIdle()

            capturedRegions(viewModel = viewModel, uri = FileUri(uri)).single().shouldBeCloseTo(expected)
        }
    }

    @Test
    fun `TC-4be3d3f3-3e47-46f2-a9b4-bb506875bc47 사진을 어느 방향으로 밀어도 남길 영역은 사진 안에 머문다`() {
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI))
        choosePhoto()
        awaitReady()

        PUSH_CASES.forEach { (isStartDirection, _) ->
            repeat(PUSH_COUNT) {
                composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput {
                    if (isStartDirection) swipeLeft() else swipeRight()
                }
            }
            composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
            composeRule.waitForIdle()
        }

        val regions = capturedRegions(viewModel = viewModel, uri = FileUri(LANDSCAPE_URI))
        regions.size shouldBe PUSH_CASES.size
        regions.zip(PUSH_CASES).forEach { (region, case) -> region.shouldBeCloseTo(case.second) }
    }

    @Test
    fun `TC-70924d88-4ea9-40c8-bb3b-cfcf5f6b6acd 처음 상태보다 작게 줄일 수 없다`() {
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI))
        choosePhoto()
        awaitReady()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput {
            pinch(
                start0 = Offset(center.x - width * WIDE_PINCH_RATIO, center.y),
                end0 = Offset(center.x - width * NARROW_PINCH_RATIO, center.y),
                start1 = Offset(center.x + width * WIDE_PINCH_RATIO, center.y),
                end1 = Offset(center.x + width * NARROW_PINCH_RATIO, center.y),
            )
        }
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        capturedRegions(viewModel = viewModel, uri = FileUri(LANDSCAPE_URI)).single().shouldBeCloseTo(LANDSCAPE_INITIAL_REGION)
    }

    @Test
    fun `TC-8814cbcd-57bd-4f08-ab35-d29b60fe4045 남길 영역의 한 변은 처음 상태의 5분의 1까지만 줄어든다`() {
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI))
        choosePhoto()
        awaitReady()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput {
            pinch(
                start0 = Offset(center.x - width * NARROW_PINCH_RATIO, center.y),
                end0 = Offset(center.x - width * WIDE_PINCH_RATIO, center.y),
                start1 = Offset(center.x + width * NARROW_PINCH_RATIO, center.y),
                end1 = Offset(center.x + width * WIDE_PINCH_RATIO, center.y),
            )
        }
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        val region = capturedRegions(viewModel = viewModel, uri = FileUri(LANDSCAPE_URI)).single()
        region.width shouldBe (LANDSCAPE_INITIAL_WIDTH / MAX_ZOOM plusOrMinus TOLERANCE)
        region.height shouldBe (1F / MAX_ZOOM plusOrMinus TOLERANCE)
    }

    @Test
    fun `TC-cfb7fadc-53d8-465c-9810-71e17b1460f3 반영 중에 화면이 재생성되어도 진행 표시가 이어지고 반영을 다시 요청하지 않는다`() {
        val uiState = MutableStateFlow(ProfileImageEditUiState())
        val viewModel = screenTestViewModel(uiState = uiState)
        val photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                ProfileImageEditScreen(
                    navigateUp = {},
                    photoPickerFactory = photoPickerFactory,
                    viewModel = viewModel,
                )
            }
        }
        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.runOnIdle { uiState.value = ProfileImageEditUiState(isInProgress = true) }
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        awaitReady()

        // 사진을 다시 읽은 뒤에도 진행 표시는 완료 버튼 안에만 있어야 한다. 사진을 불러오는 표시는 편집 영역에 그려진다.
        composeRule
            .onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate), useUnmergedTree = true)
            .assertCountEquals(1)
        composeRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate) and hasAnyAncestor(hasContentDescription(DEFAULT_APPLY_DESCRIPTION)), useUnmergedTree = true)
            .assertExists()
        verify(exactly = 1) { viewModel.changeProfileImage(uri = FileUri(LANDSCAPE_URI), cropRegion = any()) }
    }

    @Test
    fun `TC-38923099-6920-42f1-92b1-c76c2e36738e 고른 사진을 넘겨받지 못한 상태는 화면이 회전해 다시 만들어져도 유지한다`() {
        val viewModel = screenTestViewModel()
        val photoPickerFactory = screenTestPhotoPickerFactory(resultList = listOf(PhotoPickResult.Unreadable))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                ProfileImageEditScreen(navigateUp = {}, photoPickerFactory = photoPickerFactory, viewModel = viewModel)
            }
        }
        choosePhoto()
        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()

        assertPickUnreadable()
    }

    @Test
    fun `TC-38923099-6920-42f1-92b1-c76c2e36738e 고른 사진을 넘겨받지 못한 상태는 시스템이 앱을 정리했다가 다시 만들어도 유지한다`() {
        var viewModel = screenTestViewModel()
        val photoPickerFactory = screenTestPhotoPickerFactory(resultList = listOf(PhotoPickResult.Unreadable))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                ProfileImageEditScreen(navigateUp = {}, photoPickerFactory = photoPickerFactory, viewModel = viewModel)
            }
        }
        choosePhoto()
        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertIsDisplayed()

        // 시스템이 앱을 정리하면 ViewModel도 새로 만들어지고, 남겨 둔 상태만 되살아난다.
        viewModel = screenTestViewModel()
        restorationTester.emulateSavedInstanceStateRestore()

        assertPickUnreadable()
    }

    @Test
    fun `TC-619b6a2d-0052-407c-badf-7b74c9874ef0 사진 선택 도구가 열린 동안 화면이 회전해 다시 만들어져도 고른 사진을 받는다`() {
        val harness = ActivityResultRegistryHarness()
        val photoPickerFactory = AndroidPhotoPickerFactory()
        val viewModel = screenTestViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                DiaryTheme {
                    ProfileImageEditScreen(navigateUp = {}, photoPickerFactory = photoPickerFactory, viewModel = viewModel)
                }
            }
        }
        choosePhoto()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(harness.launchedRequestCode.shouldNotBeNull(), Uri.parse(LANDSCAPE_URI)) }
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        verify(exactly = 1) { viewModel.changeProfileImage(uri = FileUri(LANDSCAPE_URI), cropRegion = any()) }
    }

    @Test
    fun `TC-619b6a2d-0052-407c-badf-7b74c9874ef0 사진 선택 도구가 열린 동안 시스템이 앱을 정리했다가 다시 만들어도 고른 사진을 받는다`() {
        var harness = ActivityResultRegistryHarness()
        val photoPickerFactory = AndroidPhotoPickerFactory()
        var viewModel = screenTestViewModel()
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                DiaryTheme {
                    ProfileImageEditScreen(navigateUp = {}, photoPickerFactory = photoPickerFactory, viewModel = viewModel)
                }
            }
        }
        choosePhoto()
        val requestCode = harness.launchedRequestCode.shouldNotBeNull()

        // 시스템이 앱을 정리하면 결과 전달 수단도 새로 만들어지고, 남겨 둔 상태에서 선택 도구를 연 기록을 되살린다.
        val savedState = Bundle().also { bundle -> harness.registry.onSaveInstanceState(bundle) }
        harness = ActivityResultRegistryHarness().also { restored -> restored.registry.onRestoreInstanceState(savedState) }
        viewModel = screenTestViewModel()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(requestCode, Uri.parse(LANDSCAPE_URI)) }
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        verify(exactly = 1) { viewModel.changeProfileImage(uri = FileUri(LANDSCAPE_URI), cropRegion = any()) }
    }

    @Test
    fun `TC-1ce2744a-58f0-447e-838f-c002e5cb5aae 화면이 재생성되어도 사진과 남길 영역을 유지한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        val regions = mutableListOf<ImageCropRegion>()
        var latestState: ProfileImageEditState? = null
        restorationTester.setContent {
            DiaryTheme {
                val state = rememberProfileImageEditState()

                latestState = state
                ProfileImageEditScaffold(
                    onEvent = { event ->
                        if (event is ProfileImageEditScaffoldEvent.ClickApply) {
                            regions += checkNotNull(state.cropRegion())
                        }
                    },
                    state = state,
                )
            }
        }
        composeRule.runOnIdle { checkNotNull(latestState).changePhoto(uri = FileUri(LANDSCAPE_URI)) }
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).assertIsDisplayed()
        regions.size shouldBe 2
        regions[1] shouldBe regions[0]
        regions[1] shouldNotBe LANDSCAPE_INITIAL_REGION
    }

    @Test
    fun `TC-ee33707e-1e18-4b12-801d-492f45ee0273 사진을 고르기 전에 화면이 재생성되어도 사진이 없는 상태를 유지한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                ProfileImageEditScaffold(onEvent = {})
            }
        }
        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-1411ee23-d22e-4e3d-b3d3-761f62a5ea64 앱 정리 뒤 복원했을 때 고른 사진을 더 이상 읽을 수 없으면 읽기 실패로 처리한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        var latestState: ProfileImageEditState? = null
        restorationTester.setContent {
            DiaryTheme {
                val state = rememberProfileImageEditState()

                latestState = state
                ProfileImageEditScaffold(onEvent = {}, state = state)
            }
        }
        composeRule.runOnIdle { checkNotNull(latestState).changePhoto(uri = FileUri(LANDSCAPE_URI)) }
        awaitReady()

        // 새 이미지 로더는 메모리에 읽어 둔 사진이 없으므로, 복원된 화면이 사진을 다시 읽다가 실패한다.
        composeRule.runOnIdle { setImageLoader(isEveryPhotoUnreadable = true) }
        restorationTester.emulateSavedInstanceStateRestore()
        awaitText(DEFAULT_UNREADABLE_MESSAGE)

        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsEnabled()
    }

    @Test
    fun `TC-0e295d05-5f0d-47cc-9e23-710d75eca41d 화면을 떠난 뒤 다시 진입하면 사진이 없는 상태로 시작한다`() {
        val backStack = NavBackStack<ScreenNavKey>(ProfileNavKey, ProfileImageEditNavKey)
        val viewModel = screenTestViewModel()
        val photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI)
        composeRule.setContent {
            DiaryTheme {
                NavDisplay(
                    backStack = backStack,
                    // 화면을 떠나면 저장 상태를 버리는 것은 앱이 쓰는 저장 상태 decorator가 정하므로 그것만 둔다.
                    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                    entryProvider =
                        entryProvider {
                            entry<ProfileNavKey> { Text(text = PREVIOUS_SCREEN_CONTENT) }
                            entry<ProfileImageEditNavKey> {
                                ProfileImageEditScreen(
                                    navigateUp = backStack::removeLastOrNull,
                                    photoPickerFactory = photoPickerFactory,
                                    viewModel = viewModel,
                                )
                            }
                        },
                )
            }
        }
        choosePhoto()
        awaitReady()
        composeRule.onNodeWithContentDescription(DEFAULT_PHOTO_DESCRIPTION).performTouchInput { swipeLeft() }

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(PREVIOUS_SCREEN_CONTENT).assertIsDisplayed()
        composeRule.runOnIdle { backStack.add(ProfileImageEditNavKey) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-43d7c75f-d9f1-4c4a-93c8-8c391112198e 반영을 실행하면 사진의 위치와 비율로 표현한 남길 영역으로 프로필 이미지를 바꾸도록 요청한다`() {
        val viewModel = screenTestViewModel()
        setProfileImageEditScreen(viewModel = viewModel, photoPickerFactory = screenTestPhotoPickerFactory(LANDSCAPE_URI))
        choosePhoto()
        awaitReady()

        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        val regions = capturedRegions(viewModel = viewModel, uri = FileUri(LANDSCAPE_URI))
        regions.size shouldBe 1
        regions.single().shouldBeCloseTo(LANDSCAPE_INITIAL_REGION)
    }

    private fun setProfileImageEditScreen(
        viewModel: ProfileImageEditViewModel,
        photoPickerFactory: PhotoPickerFactory = screenTestPhotoPickerFactory(),
        navigateUp: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiaryTheme {
                ProfileImageEditScreen(
                    navigateUp = navigateUp,
                    photoPickerFactory = photoPickerFactory,
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun choosePhoto() {
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).performClick()
        composeRule.waitForIdle()
    }

    private fun awaitReady() {
        composeRule.waitUntil(timeoutMillis = LOAD_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithContentDescription(DEFAULT_APPLY_DESCRIPTION).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertPickUnreadable() {
        composeRule.onNodeWithText(DEFAULT_UNREADABLE_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_EMPTY_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_APPLY_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_CHOOSE_PHOTO_LABEL).assertIsEnabled()
    }

    private fun awaitText(text: String) {
        composeRule.waitUntil(timeoutMillis = LOAD_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    public companion object {
        private const val LOAD_TIMEOUT_MILLIS = 5_000L
        private const val UNREADABLE_PHOTO_MESSAGE = "Unreadable photo."
        private const val TOLERANCE = 0.001F
        private const val MAX_ZOOM = 5F
        private const val WIDE_PINCH_RATIO = 0.45F
        private const val NARROW_PINCH_RATIO = 0.05F
        private const val PUSH_COUNT = 2
        private const val IMAGE_COLOR = 0xFF3366CC.toInt()
        private const val LANDSCAPE_WIDTH = 400
        private const val LANDSCAPE_HEIGHT = 200
        private const val SQUARE_SIZE = 300
        private const val LANDSCAPE_INITIAL_WIDTH = 0.5F
        private const val LANDSCAPE_URI = "content://media/external/images/media/1"
        private const val PORTRAIT_URI = "content://media/external/images/media/2"
        private const val SQUARE_URI = "content://media/external/images/media/3"
        private const val UNREADABLE_URI = "content://media/external/images/media/4"
        private const val LOADING_URI = "content://media/external/images/media/5"
        private const val DEFAULT_PHOTO_DESCRIPTION = "Photo being edited"
        private const val DEFAULT_APPLY_DESCRIPTION = "Done"
        private const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        private const val DEFAULT_CHOOSE_PHOTO_LABEL = "Choose photo"
        private const val DEFAULT_EMPTY_MESSAGE = "Choose a photo to get started."
        private const val DEFAULT_UNREADABLE_MESSAGE = "Couldn't open the photo."
        private const val DEFAULT_FAILED_MESSAGE = "Couldn't update the profile photo."
        private const val PREVIOUS_SCREEN_CONTENT = "MoreHomeContent"
        private val LANDSCAPE_INITIAL_REGION = ImageCropRegion(left = 0.25F, top = 0F, right = 0.75F, bottom = 1F)
        private val INITIAL_REGION_CASES =
            listOf(
                LANDSCAPE_URI to LANDSCAPE_INITIAL_REGION,
                PORTRAIT_URI to ImageCropRegion(left = 0F, top = 0.25F, right = 1F, bottom = 0.75F),
                SQUARE_URI to ImageCropRegion.FULL,
            )
        private val PUSH_CASES =
            listOf(
                true to ImageCropRegion(left = 0.5F, top = 0F, right = 1F, bottom = 1F),
                false to ImageCropRegion(left = 0F, top = 0F, right = 0.5F, bottom = 1F),
            )

        private fun ImageCropRegion.shouldBeCloseTo(expected: ImageCropRegion) {
            left shouldBe (expected.left plusOrMinus TOLERANCE)
            top shouldBe (expected.top plusOrMinus TOLERANCE)
            right shouldBe (expected.right plusOrMinus TOLERANCE)
            bottom shouldBe (expected.bottom plusOrMinus TOLERANCE)
        }

        private fun screenTestViewModel(
            uiState: MutableStateFlow<ProfileImageEditUiState> = MutableStateFlow(ProfileImageEditUiState()),
            effect: Flow<ProfileImageEditEffect> = emptyFlow(),
        ): ProfileImageEditViewModel {
            val viewModel = mockk<ProfileImageEditViewModel>()
            every { viewModel.uiState } returns uiState
            every { viewModel.effect } returns effect
            every { viewModel.changeProfileImage(uri = any(), cropRegion = any()) } returns Unit
            return viewModel
        }

        private fun screenTestPhotoPickerFactory(vararg pickedUris: String?): ScreenTestPhotoPickerFactory = screenTestPhotoPickerFactory(resultList = pickedUris.map { uri -> uri?.let { value -> PhotoPickResult.Picked(uri = FileUri(value)) } })

        // 사진 선택 도구는 열 때마다 순서대로 다음 결과를 넘기고, 마지막 결과 뒤에는 그 결과를 반복한다. 결과가 null이면 고르지 않고 닫은 것이다.
        private fun screenTestPhotoPickerFactory(resultList: List<PhotoPickResult?>): ScreenTestPhotoPickerFactory {
            val factory = ScreenTestPhotoPickerFactory(photoPicker = mockk<PhotoPicker>())
            val queue = resultList.ifEmpty { listOf(null) }
            var openCount = 0
            every { factory.photoPicker.open() } answers {
                val result = queue[openCount.coerceAtMost(queue.lastIndex)]
                openCount += 1
                if (result != null) factory.pick(result = result)
            }
            return factory
        }

        private fun capturedRegions(
            viewModel: ProfileImageEditViewModel,
            uri: FileUri,
        ): List<ImageCropRegion> {
            val regions = mutableListOf<ImageCropRegion>()
            verify { viewModel.changeProfileImage(uri = uri, cropRegion = capture(regions)) }
            return regions
        }
    }
}

// 화면이 넘긴 onPick을 붙잡아 두고 MockK로 만든 사진 선택 도구를 돌려준다. 고른 결과는 테스트가 pick으로 넘긴다.
private class ScreenTestPhotoPickerFactory(
    val photoPicker: PhotoPicker,
) : PhotoPickerFactory {
    private var onPick: (PhotoPickResult) -> Unit = {}

    fun pick(result: PhotoPickResult) {
        onPick(result)
    }

    @Composable
    override fun rememberPhotoPicker(onPick: (PhotoPickResult) -> Unit): PhotoPicker {
        SideEffect(onPick) { this.onPick = onPick }

        return photoPicker
    }
}
