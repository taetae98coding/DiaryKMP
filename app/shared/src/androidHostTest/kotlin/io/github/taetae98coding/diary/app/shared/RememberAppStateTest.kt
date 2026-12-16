package io.github.taetae98coding.diary.app.shared

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import io.github.taetae98coding.diary.app.shared.navigation.TopLevelNavigation
import io.github.taetae98coding.diary.app.shared.navigation.appTestDependencies
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactDetailNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactHomeNavKey
import io.github.taetae98coding.diary.feature.contact.api.ContactMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.file.api.FileDetailNavKey
import io.github.taetae98coding.diary.feature.file.api.FileHomeNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.more.api.MoreHomeNavKey
import io.github.taetae98coding.diary.feature.place.api.PlaceDetailNavKey
import io.github.taetae98coding.diary.feature.place.api.PlaceHomeNavKey
import io.github.taetae98coding.diary.feature.place.api.PlaceMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagFinishedListNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagHomeFilterNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagHomeNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagMemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.web.api.WebDetailNavKey
import io.github.taetae98coding.diary.feature.web.api.WebHomeNavKey
import io.github.taetae98coding.diary.feature.web.api.WebMemoFinishedListNavKey
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class RememberAppStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var launchCount by mutableIntStateOf(0)

    @Test
    fun `TC-a1456939-ef2d-44a8-b187-db9eccce49e9 앱을 캘린더 목적지에서 시작한다`() {
        lateinit var appState: AppState
        composeRule.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.Calendar.key)
            appState.currentTopLevelNavigation shouldBe TopLevelNavigation.Calendar
            appState.isNavigationVisible.shouldBeTrue()
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-af129482-c473-4ec8-a9df-79c72a9de480 넓은 창에서 세부 화면과 함께 표시되면 내비게이션을 유지한다`() {
        lateinit var appState: AppState
        composeRule.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }

        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.Memo)
            appState.backStack.add(MemoAddNavKey())
        }

        composeRule.runOnIdle {
            appState.isNavigationVisible.shouldBeTrue()
        }
    }

    @Test
    fun `TC-e499dc91-528f-4d46-a621-c4f9867ec27a 좁은 창에서 세부 화면으로 이동하면 내비게이션을 숨긴다`() {
        lateinit var appState: AppState
        composeRule.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }

        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.Memo)
            appState.backStack.add(MemoAddNavKey())
        }

        composeRule.runOnIdle {
            appState.isNavigationVisible.shouldBeFalse()
        }
    }

    @Test
    fun `TC-7e17dbec-9193-4e60-b99a-5db2f754b712 TC-85383f1d-597a-4b1a-b06e-4e970f83a7eb 재생성과 정리 뒤 목적지와 이력 복원`() {
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var appState: AppState
        restorationTester.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }
        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.More)
        }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            appState.currentTopLevelNavigation shouldBe TopLevelNavigation.More
            appState.backStack shouldContainExactly
                listOf(
                    TopLevelNavigation.DEFAULT.key,
                    TopLevelNavigation.More.key,
                )
            appState.backStack.removeLast()
            appState.currentTopLevelNavigation shouldBe TopLevelNavigation.DEFAULT
        }
    }

    @Test
    fun `요청 키를 가진 TagAdd 내비게이션 키를 화면 재생성 후 복원한다`() {
        val navKey = TagAddNavKey(requestKey = Arb.kotlinUuid().next())
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var appState: AppState
        restorationTester.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }
        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.Tag)
            appState.backStack.add(navKey)
        }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly
                listOf(
                    TopLevelNavigation.DEFAULT.key,
                    TopLevelNavigation.Tag.key,
                    navKey,
                )
        }
    }

    @Test
    fun `TC-c7cf0275-7d03-4a99-ad22-fafc877cc5a8 TC-2175691f-201f-4720-b7a2-221b65b01550 재생성과 정리 뒤 TagAdd 복원`() {
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var appState: AppState
        restorationTester.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }
        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.Tag)
            appState.backStack.add(TagAddNavKey())
        }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly
                listOf(
                    TopLevelNavigation.DEFAULT.key,
                    TopLevelNavigation.Tag.key,
                    TagAddNavKey(),
                )
            appState.currentTopLevelNavigation shouldBe TopLevelNavigation.Tag
            appState.isNavigationVisible.shouldBeFalse()
        }
    }

    @Test
    fun `TC-68464a70-d5a2-4cbb-a393-b24dddda10fd 다른 앱에 다녀와도 보던 목적지와 그 위에 열린 화면이 그대로 남는다`() {
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = listOf(TagAddNavKey()))

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TopLevelNavigation.Tag.key, TagAddNavKey())
            appState.currentTopLevelNavigation shouldBe TopLevelNavigation.Tag
            appState.isNavigationVisible.shouldBeFalse()
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe TopLevelNavigation.Tag.key
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe TopLevelNavigation.DEFAULT.key
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-0c98d16c-241e-4b8e-a459-6dd782ce11d4 화면 재생성 후 연락처 목록과 함께 놓인 상세 선택을 유지한다`() {
        val detailNavKey = ContactDetailNavKey(id = Arb.kotlinUuid().next())
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var appState: AppState
        restorationTester.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }
        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.More)
            appState.backStack.add(ContactHomeNavKey)
            appState.backStack.add(detailNavKey)
        }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly
                listOf(
                    TopLevelNavigation.DEFAULT.key,
                    TopLevelNavigation.More.key,
                    ContactHomeNavKey,
                    detailNavKey,
                )
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe ContactHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-3702fa15-098d-46a9-a36e-ec1d5b5aa318 시스템이 앱을 정리했다가 다시 만들어도 연락처 목록과 함께 놓인 상세 선택과 뒤로가기 기록을 유지한다`() {
        val detailNavKey = ContactDetailNavKey(id = Arb.kotlinUuid().next())
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = listOf(ContactHomeNavKey, detailNavKey))

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TopLevelNavigation.More.key, ContactHomeNavKey, detailNavKey)
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe ContactHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-99c06fa7-892e-4ac3-ab5c-f159e79473c6 앱이 백그라운드에 다녀와도 연락처 목록과 함께 놓인 상세 선택을 유지한다`() {
        val detailNavKey = ContactDetailNavKey(id = Arb.kotlinUuid().next())
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = listOf(ContactHomeNavKey, detailNavKey))

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TopLevelNavigation.More.key, ContactHomeNavKey, detailNavKey)
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe ContactHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-cca9e6c2-7793-45a7-88e9-b83b66b8f98c 화면 재생성 후 파일 목록과 함께 놓인 상세 선택을 유지한다`() {
        val detailNavKey = FileDetailNavKey(id = Arb.kotlinUuid().next())
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var appState: AppState
        restorationTester.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }
        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.More)
            appState.backStack.add(FileHomeNavKey)
            appState.backStack.add(detailNavKey)
        }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TopLevelNavigation.More.key, FileHomeNavKey, detailNavKey)
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe FileHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-d74e781c-d7cb-4d80-a96d-c3c66fa897c7 시스템이 앱을 정리했다가 다시 만들어도 파일 목록과 함께 놓인 상세 선택과 뒤로가기 기록을 유지한다`() {
        val detailNavKey = FileDetailNavKey(id = Arb.kotlinUuid().next())
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = listOf(FileHomeNavKey, detailNavKey))

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TopLevelNavigation.More.key, FileHomeNavKey, detailNavKey)
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe FileHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6fbc8782-e3e3-4c31-8f30-856af745434f 앱이 백그라운드에 다녀와도 파일 목록과 함께 놓인 상세 선택을 유지한다`() {
        val detailNavKey = FileDetailNavKey(id = Arb.kotlinUuid().next())
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = listOf(FileHomeNavKey, detailNavKey))

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TopLevelNavigation.More.key, FileHomeNavKey, detailNavKey)
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe FileHomeNavKey
        }
    }

    @Test
    fun `TC-b5f45006-3374-483a-a120-7ecfef59ed4d 필터를 연 채 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 필터는 열린 채로 남는다`() {
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = listOf(TagHomeFilterNavKey))

        composeRule.runOnIdle {
            appState.backStack.last() shouldBe TagHomeFilterNavKey
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe TagHomeNavKey
        }
    }

    @Test
    fun `TC-b5f45006-3374-483a-a120-7ecfef59ed4d 필터를 연 채 앱이 백그라운드에 다녀와도 필터는 열린 채로 남는다`() {
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = listOf(TagHomeFilterNavKey))

        composeRule.runOnIdle {
            appState.backStack.last() shouldBe TagHomeFilterNavKey
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe TagHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-d5f32641-3fc3-4a11-8d45-cc992296b975 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 태그 목록과 함께 놓인 상세 선택과 뒤로가기 기록을 유지한다`() {
        val detailNavKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = listOf(detailNavKey))

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TagHomeNavKey, detailNavKey)
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe TagHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-d5f32641-3fc3-4a11-8d45-cc992296b975 앱이 백그라운드에 다녀와도 태그 목록과 함께 놓인 상세 선택을 유지한다`() {
        val detailNavKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = listOf(detailNavKey))

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TagHomeNavKey, detailNavKey)
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe TagHomeNavKey
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-9983c108-678b-49fe-b0af-fc7d90664706 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 완료된 메모 목록과 함께 놓인 메모 상세 선택과 뒤로가기 기록을 유지한다`() {
        val pathKeyList = tagMemoFinishedListPathKeyList()
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = pathKeyList)

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TagHomeNavKey) + pathKeyList
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe pathKeyList[1]
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-9983c108-678b-49fe-b0af-fc7d90664706 앱이 백그라운드에 다녀와도 완료된 메모 목록과 함께 놓인 메모 상세 선택을 유지한다`() {
        val pathKeyList = tagMemoFinishedListPathKeyList()
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = pathKeyList)

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TagHomeNavKey) + pathKeyList
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe pathKeyList[1]
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-dc4a0691-9da3-49df-915a-2602cf3eb4e4 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 완료된 메모 목록과 함께 놓인 메모 상세 선택과 뒤로가기 기록을 유지한다`() {
        val pathKeyList = listOf(MemoFinishedListNavKey, MemoDetailNavKey(id = Arb.kotlinUuid().next()))
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.Memo, pathKeyList = pathKeyList)

        assertFinishedListDetailKept(appState = appState, topLevelNavigation = TopLevelNavigation.Memo, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-dc4a0691-9da3-49df-915a-2602cf3eb4e4 앱이 백그라운드에 다녀와도 완료된 메모 목록과 함께 놓인 메모 상세 선택을 유지한다`() {
        val pathKeyList = listOf(MemoFinishedListNavKey, MemoDetailNavKey(id = Arb.kotlinUuid().next()))
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.Memo, pathKeyList = pathKeyList)

        assertFinishedListDetailKept(appState = appState, topLevelNavigation = TopLevelNavigation.Memo, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-dc8a359a-9028-41d2-8813-a6314372eae2 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 완료된 태그 목록과 함께 놓인 태그 상세 선택과 뒤로가기 기록을 유지한다`() {
        val pathKeyList = listOf(TagFinishedListNavKey, TagDetailNavKey(id = Arb.kotlinUuid().next()))
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = pathKeyList)

        assertFinishedListDetailKept(appState = appState, topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-dc8a359a-9028-41d2-8813-a6314372eae2 앱이 백그라운드에 다녀와도 완료된 태그 목록과 함께 놓인 태그 상세 선택을 유지한다`() {
        val pathKeyList = listOf(TagFinishedListNavKey, TagDetailNavKey(id = Arb.kotlinUuid().next()))
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = pathKeyList)

        assertFinishedListDetailKept(appState = appState, topLevelNavigation = TopLevelNavigation.Tag, pathKeyList = pathKeyList)
    }

    private fun assertFinishedListDetailKept(
        appState: AppState,
        topLevelNavigation: TopLevelNavigation,
        pathKeyList: List<ScreenNavKey>,
    ) {
        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, topLevelNavigation.key) + pathKeyList
            appState.backStack.removeLast()
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, topLevelNavigation.key) + pathKeyList.dropLast(1)
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6c520cf1-1bdc-4ac8-8cb7-67e732496b14 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 ContactMemoFinishedList와 함께 놓인 메모 상세 선택과 뒤로가기 기록을 유지한다`() {
        val pathKeyList = entityMemoFinishedListPathKeyListCases()[0]
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = pathKeyList)

        assertEntityMemoFinishedListDetailKept(appState = appState, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6c520cf1-1bdc-4ac8-8cb7-67e732496b14 앱이 백그라운드에 다녀와도 ContactMemoFinishedList와 함께 놓인 메모 상세 선택을 유지한다`() {
        val pathKeyList = entityMemoFinishedListPathKeyListCases()[0]
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = pathKeyList)

        assertEntityMemoFinishedListDetailKept(appState = appState, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6c520cf1-1bdc-4ac8-8cb7-67e732496b14 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 PlaceMemoFinishedList와 함께 놓인 메모 상세 선택과 뒤로가기 기록을 유지한다`() {
        val pathKeyList = entityMemoFinishedListPathKeyListCases()[1]
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = pathKeyList)

        assertEntityMemoFinishedListDetailKept(appState = appState, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6c520cf1-1bdc-4ac8-8cb7-67e732496b14 앱이 백그라운드에 다녀와도 PlaceMemoFinishedList와 함께 놓인 메모 상세 선택을 유지한다`() {
        val pathKeyList = entityMemoFinishedListPathKeyListCases()[1]
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = pathKeyList)

        assertEntityMemoFinishedListDetailKept(appState = appState, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6c520cf1-1bdc-4ac8-8cb7-67e732496b14 화면이 재생성되거나 시스템이 앱을 정리했다가 다시 만들어도 WebMemoFinishedList와 함께 놓인 메모 상세 선택과 뒤로가기 기록을 유지한다`() {
        val pathKeyList = entityMemoFinishedListPathKeyListCases()[2]
        val appState = restoredAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = pathKeyList)

        assertEntityMemoFinishedListDetailKept(appState = appState, pathKeyList = pathKeyList)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6c520cf1-1bdc-4ac8-8cb7-67e732496b14 앱이 백그라운드에 다녀와도 WebMemoFinishedList와 함께 놓인 메모 상세 선택을 유지한다`() {
        val pathKeyList = entityMemoFinishedListPathKeyListCases()[2]
        val appState = backgroundReturnedAppState(topLevelNavigation = TopLevelNavigation.More, pathKeyList = pathKeyList)

        assertEntityMemoFinishedListDetailKept(appState = appState, pathKeyList = pathKeyList)
    }

    private fun assertEntityMemoFinishedListDetailKept(
        appState: AppState,
        pathKeyList: List<ScreenNavKey>,
    ) {
        composeRule.runOnIdle {
            appState.backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, MoreHomeNavKey) + pathKeyList
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe pathKeyList[2]
        }
    }

    private fun entityMemoFinishedListPathKeyListCases(): List<List<ScreenNavKey>> {
        val contactId = Arb.kotlinUuid().next()
        val placeId = Arb.kotlinUuid().next()
        val webId = Arb.kotlinUuid().next()

        return listOf(
            listOf(ContactHomeNavKey, ContactDetailNavKey(id = contactId), ContactMemoFinishedListNavKey(contactId = contactId), MemoDetailNavKey(id = Arb.kotlinUuid().next())),
            listOf(PlaceHomeNavKey, PlaceDetailNavKey(id = placeId), PlaceMemoFinishedListNavKey(placeId = placeId), MemoDetailNavKey(id = Arb.kotlinUuid().next())),
            listOf(WebHomeNavKey, WebDetailNavKey(id = webId), WebMemoFinishedListNavKey(webId = webId), MemoDetailNavKey(id = Arb.kotlinUuid().next())),
        )
    }

    private fun tagMemoFinishedListPathKeyList(): List<ScreenNavKey> {
        val tagId = Arb.kotlinUuid().next()

        return listOf(TagDetailNavKey(id = tagId), TagMemoFinishedListNavKey(tagId = tagId), MemoDetailNavKey(id = Arb.kotlinUuid().next()))
    }

    private fun restoredAppState(
        topLevelNavigation: TopLevelNavigation,
        pathKeyList: List<ScreenNavKey>,
    ): AppState {
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var appState: AppState
        restorationTester.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }
        composeRule.runOnIdle {
            appState.navigateTo(topLevelNavigation)
            appState.backStack.addAll(pathKeyList)
        }

        restorationTester.emulateSavedInstanceStateRestore()

        return appState
    }

    private fun backgroundReturnedAppState(
        topLevelNavigation: TopLevelNavigation,
        pathKeyList: List<ScreenNavKey>,
    ): AppState {
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        lateinit var appState: AppState
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
            }
        }
        composeRule.runOnIdle {
            appState.navigateTo(topLevelNavigation)
            appState.backStack.addAll(pathKeyList)
        }

        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.RESUMED }

        return appState
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-6be9adcd-df35-4fb3-886c-8b2b6762a465 시스템이 앱을 정리한 뒤 다시 만들면 상세 영역의 메모 상세와 뒤로가기 기록이 그대로다`() {
        val detailNavKey = MemoDetailNavKey(id = Arb.kotlinUuid().next())
        val restorationTester = StateRestorationTester(composeRule)
        lateinit var appState: AppState
        restorationTester.setContent {
            appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
        }
        composeRule.runOnIdle {
            appState.navigateTo(TopLevelNavigation.Memo)
            appState.backStack.add(detailNavKey)
        }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle {
            appState.backStack shouldContainExactly
                listOf(
                    TopLevelNavigation.DEFAULT.key,
                    TopLevelNavigation.Memo.key,
                    detailNavKey,
                )
            appState.backStack.removeLast()
            appState.backStack.last() shouldBe TopLevelNavigation.Memo.key
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-14c02ff8-deff-4a5c-80cf-d39b8bacf642 앱을 종료하고 다시 실행한 뒤 메모로 가면 상세 영역이 선택 전 상태로 돌아간다`() {
        val appState = relaunchableAppState()
        composeRule.runOnIdle {
            appState().navigateTo(TopLevelNavigation.Memo)
            appState().backStack.add(MemoDetailNavKey(id = Arb.kotlinUuid().next()))
        }

        relaunch()

        composeRule.runOnIdle {
            appState().backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key)
            appState().navigateTo(TopLevelNavigation.Memo)
        }
        composeRule.runOnIdle {
            appState().backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, TopLevelNavigation.Memo.key)
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `TC-d7992a4c-6aa1-40e0-8f4f-6bbee4216df3 앱을 종료하고 다시 실행한 뒤 완료된 메모 목록에 다시 진입하면 상세가 선택 전 상태다`() {
        val appState = relaunchableAppState()

        // 다시 진입하는 동작은 목록 화면만 전환 이력에 더하므로(각 화면의 MemoFinishedListNavigationTest),
        // 종료 전에 열었던 메모 상세가 다시 실행한 앱의 전환 이력에 남지 않는지를 판정한다.
        entityMemoFinishedListPathKeyListCases().forEach { pathKeyList ->
            composeRule.runOnIdle {
                appState().navigateTo(TopLevelNavigation.More)
                appState().backStack.addAll(pathKeyList)
            }
            composeRule.runOnIdle {
                appState().backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key, MoreHomeNavKey) + pathKeyList
            }

            relaunch()

            composeRule.runOnIdle {
                appState().backStack shouldContainExactly listOf(TopLevelNavigation.DEFAULT.key)
            }
        }
    }

    // 앱을 다시 실행하면 저장해 둔 화면 상태가 없으므로, 새 키로 저장 상태 없이 앱 상태를 다시 구성한다.
    private fun relaunchableAppState(): () -> AppState {
        lateinit var appState: AppState
        composeRule.setContent {
            key(launchCount) {
                appState = rememberAppState(configuration = appTestDependencies.navKeySavedStateConfiguration)
            }
        }
        composeRule.waitForIdle()

        return { appState }
    }

    private fun relaunch() {
        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()
    }
}
