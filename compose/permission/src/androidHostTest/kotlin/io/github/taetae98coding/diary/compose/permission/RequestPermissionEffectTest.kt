package io.github.taetae98coding.diary.compose.permission

import android.Manifest
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import io.github.taetae98coding.diary.core.permission.Permission
import io.github.taetae98coding.diary.core.permission.PermissionResult
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import io.mockk.slot
import io.mockk.spyk
import io.mockk.verify
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RequestPermissionEffectTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-52457bc3-0db7-4a38-a91e-36a1f30c04ee 알림 권한이 허용되어 있지 않으면 앱 시작 시 시스템 알림 권한 요청이 시작된다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = false))

        setRequestPermissionEffect(permission = Permission.NOTIFICATION, registry = registry)
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-6703da4f-4a5b-46a5-bc63-d134b904063d Android에서는 하나의 알림 권한만 요청한다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = false))

        setRequestPermissionEffect(permission = Permission.NOTIFICATION, registry = registry)
        composeRule.waitForIdle()

        registry.launchedPermissionList.single() shouldContainExactly listOf(Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun `TC-27aa17da-ca0e-42f2-a4e2-9cf456734c61 알림 권한이 이미 허용되어 있으면 요청이 시작되지 않는다`() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val registry = permissionResultRegistry(result = notificationResult(isGranted = true))
        val resultList = mutableListOf<PermissionResult>()

        setRequestPermissionEffect(
            permission = Permission.NOTIFICATION,
            registry = registry,
            onResult = { result -> resultList += result },
        )
        composeRule.waitForIdle()

        registry.launchedPermissionList.shouldBeEmpty()
        resultList.single() shouldBe PermissionResult.ALREADY_GRANTED
    }

    @Test
    fun `TC-ebd72f3b-d874-4adc-b6e7-bb5713082f13 요청을 허용해도 앱 화면이 유지되고 별도 안내가 표시되지 않는다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = true))
        val resultList = mutableListOf<PermissionResult>()

        setRequestPermissionEffect(
            permission = Permission.NOTIFICATION,
            registry = registry,
            onResult = { result -> resultList += result },
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithText(APP_CONTENT, substring = true).assertIsDisplayed()
        composeRule.onRoot().onChildren().assertCountEquals(1)
        resultList.single() shouldBe PermissionResult.GRANTED
    }

    @Test
    fun `TC-ebd72f3b-d874-4adc-b6e7-bb5713082f13 요청을 거부해도 앱 화면이 유지되고 별도 안내가 표시되지 않는다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = false))
        val resultList = mutableListOf<PermissionResult>()

        setRequestPermissionEffect(
            permission = Permission.NOTIFICATION,
            registry = registry,
            onResult = { result -> resultList += result },
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithText(APP_CONTENT, substring = true).assertIsDisplayed()
        composeRule.onRoot().onChildren().assertCountEquals(1)
        resultList.single() shouldBe PermissionResult.DENIED
    }

    @Test
    fun `TC-ebd72f3b-d874-4adc-b6e7-bb5713082f13 요청에 응답하지 않고 앱을 계속 사용해도 앱 화면이 유지되고 별도 안내가 표시되지 않는다`() {
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } just runs
        val resultList = mutableListOf<PermissionResult>()

        setRequestPermissionEffect(
            permission = Permission.NOTIFICATION,
            registry = registry,
            onResult = { result -> resultList += result },
        )
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
        composeRule.onNodeWithText(APP_CONTENT, substring = true).assertIsDisplayed()
        composeRule.onRoot().onChildren().assertCountEquals(1)
        resultList.shouldBeEmpty()
    }

    @Test
    fun `TC-f2c3b71c-7e46-4194-b289-f0712758f25f 앱 안에서 다른 화면으로 이동해도 요청 조건을 다시 확인하지 않는다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = false))
        var currentScreen by mutableStateOf(FIRST_SCREEN)

        // 알림 권한은 앱 화면이 시작될 때 요청하므로, 요청 지점은 그대로 두고 그 안에 보이는 화면만 바꾼다.
        composeRule.setContent {
            val registryOwner =
                object : ActivityResultRegistryOwner {
                    override val activityResultRegistry: ActivityResultRegistry = registry
                }

            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                RequestPermissionEffect(permission = Permission.NOTIFICATION, onResult = {})
                Text(text = currentScreen)
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle { currentScreen = SECOND_SCREEN }
        composeRule.onNodeWithText(SECOND_SCREEN).assertIsDisplayed()
        composeRule.runOnIdle { currentScreen = FIRST_SCREEN }
        composeRule.onNodeWithText(FIRST_SCREEN).assertIsDisplayed()

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-f2c3b71c-7e46-4194-b289-f0712758f25f 앱이 백그라운드에 갔다가 돌아와도 요청 조건을 다시 확인하지 않는다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = false))
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.STARTED)

        setRequestPermissionEffect(
            permission = Permission.NOTIFICATION,
            registry = registry,
            lifecycleOwner = lifecycleOwner,
        )
        composeRule.waitForIdle()

        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.STARTED }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-f2c3b71c-7e46-4194-b289-f0712758f25f 화면 회전처럼 앱 화면이 재생성되어도 요청 조건을 다시 확인하지 않는다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = false))

        emulateConfigurationChange { RequestPermissionContent(permission = Permission.NOTIFICATION, registry = registry) }

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-70320a9f-4bc4-49c2-ad69-9577185df2b1 시스템이 앱을 정리했다가 다시 만들면 요청 조건을 다시 확인한다`() {
        val registry = permissionResultRegistry(result = notificationResult(isGranted = false))

        emulateProcessRecreation { RequestPermissionContent(permission = Permission.NOTIFICATION, registry = registry) }

        registry.launchedPermissionList shouldHaveSize 2
    }

    @Test
    fun `TC-15dfd27b-c1a4-4ae9-a4f2-3a58e7166ad9 화면이 다시 구성되어도 요청 조건을 다시 확인하지 않는다`() {
        val registry = permissionResultRegistry(result = locationResult(isFineGranted = false, isCoarseGranted = false))
        val recomposeCount = mutableIntStateOf(0)

        setRequestPermissionEffect(
            permission = Permission.LOCATION,
            registry = registry,
            recomposeCount = recomposeCount,
        )
        composeRule.waitForIdle()

        composeRule.runOnIdle { recomposeCount.intValue++ }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-15dfd27b-c1a4-4ae9-a4f2-3a58e7166ad9 다른 화면으로 이동했다가 복귀해도 요청 조건을 다시 확인하지 않는다`() {
        val registry = permissionResultRegistry(result = locationResult(isFineGranted = false, isCoarseGranted = false))
        var isScreenVisible by mutableStateOf(true)

        val store = ManagedRetainedValuesStore()

        // 내비게이션처럼 떠난 화면은 composition에서 내리되, back stack에 남은 화면의 저장 상태와 retain 값은 보관한다.
        composeRule.setContent {
            val saveableStateHolder = rememberSaveableStateHolder()

            if (isScreenVisible) {
                LocalRetainedValuesStoreProvider(store = store) {
                    saveableStateHolder.SaveableStateProvider(key = SCREEN_KEY) {
                        RequestPermissionContent(permission = Permission.LOCATION, registry = registry)
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle { isScreenVisible = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isScreenVisible = true }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-15dfd27b-c1a4-4ae9-a4f2-3a58e7166ad9 앱이 백그라운드에 갔다가 돌아와도 요청 조건을 다시 확인하지 않는다`() {
        val registry = permissionResultRegistry(result = locationResult(isFineGranted = false, isCoarseGranted = false))
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.STARTED)

        setRequestPermissionEffect(
            permission = Permission.LOCATION,
            registry = registry,
            lifecycleOwner = lifecycleOwner,
        )
        composeRule.waitForIdle()

        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.STARTED }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-15dfd27b-c1a4-4ae9-a4f2-3a58e7166ad9 화면 회전처럼 화면이 재생성되어도 요청 조건을 다시 확인하지 않는다`() {
        val registry = permissionResultRegistry(result = locationResult(isFineGranted = false, isCoarseGranted = false))

        emulateConfigurationChange { RequestPermissionContent(permission = Permission.LOCATION, registry = registry) }

        registry.launchedPermissionList shouldHaveSize 1
    }

    @Test
    fun `TC-308d94f5-4f5d-473d-9103-c57c8077dfba 시스템이 앱을 정리했다가 다시 만들면 요청 조건을 다시 확인한다`() {
        val registry = permissionResultRegistry(result = locationResult(isFineGranted = false, isCoarseGranted = false))

        emulateProcessRecreation { RequestPermissionContent(permission = Permission.LOCATION, registry = registry) }

        registry.launchedPermissionList shouldHaveSize 2
    }

    @Test
    fun `TC-6cfbeba4-fa17-4e27-a64d-f2a06f4350f1 Android에서는 정확한 위치 사용 권한을 포함해 요청한다`() {
        val registry = permissionResultRegistry(result = locationResult(isFineGranted = false, isCoarseGranted = false))

        setRequestPermissionEffect(permission = Permission.LOCATION, registry = registry)
        composeRule.waitForIdle()

        registry.launchedPermissionList.single() shouldContain Manifest.permission.ACCESS_FINE_LOCATION
    }

    @Test
    fun `대략적인 위치만 허용해도 허용으로 처리한다`() {
        val registry = permissionResultRegistry(result = locationResult(isFineGranted = false, isCoarseGranted = true))
        val resultList = mutableListOf<PermissionResult>()

        setRequestPermissionEffect(
            permission = Permission.LOCATION,
            registry = registry,
            onResult = { result -> resultList += result },
        )
        composeRule.waitForIdle()

        resultList.single() shouldBe PermissionResult.GRANTED
    }

    @Test
    fun `TC-cb36999a-3d83-46f4-a76d-515cbbfe4e4c 앱 안에서 요청을 허용하면 응답 직후 바뀐 허용 여부가 반영된다`() {
        val requestCode = slot<Int>()
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(capture(requestCode), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } just runs

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides TestLifecycleOwner(Lifecycle.State.RESUMED)) {
                val registryOwner =
                    object : ActivityResultRegistryOwner {
                        override val activityResultRegistry: ActivityResultRegistry = registry
                    }

                CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                    val permissionManager = rememberPermissionManager()
                    val isGranted = rememberIsPermissionGranted(Permission.LOCATION, permissionManager)

                    Text(text = GRANTED_CONTENT + isGranted)
                    RequestPermissionEffect(
                        permission = Permission.LOCATION,
                        onResult = {},
                        permissionManager = permissionManager,
                    )
                }
            }
        }
        composeRule.waitForIdle()

        requestCode.isCaptured shouldBe true
        composeRule.onNodeWithText(GRANTED_CONTENT + false).assertIsDisplayed()

        // 실제 시스템은 허용 응답과 함께 권한 상태도 바꾸므로 응답 전에 권한을 허용한다.
        composeRule.runOnIdle {
            val result = locationResult(isFineGranted = true, isCoarseGranted = true)
            shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(*result.keys.toTypedArray())
            registry.dispatchResult(requestCode.captured, result)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(GRANTED_CONTENT + true).assertIsDisplayed()
    }

    @Test
    fun `요청에 응답하기 전에 화면이 다시 만들어지면 다시 기다리는 요청이 새로 요청하지 않고 그 응답을 받는다`() {
        val requestCode = slot<Int>()
        val registry = spyk<ActivityResultRegistry>()
        every { registry.onLaunch(capture(requestCode), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } just runs
        val resultList = mutableListOf<PermissionResult>()
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            val registryOwner =
                object : ActivityResultRegistryOwner {
                    override val activityResultRegistry: ActivityResultRegistry = registry
                }

            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                val permissionManager = rememberPermissionManager()

                LaunchedEffect(permissionManager) { resultList += permissionManager.request(Permission.CAMERA) }
            }
        }
        composeRule.waitForIdle()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            val result = cameraResult(isGranted = true)
            shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(*result.keys.toTypedArray())
            registry.dispatchResult(requestCode.captured, result)
        }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
        resultList shouldContainExactly listOf(PermissionResult.GRANTED)
    }

    @Test
    fun `TC-b34f6ade-55e3-4a88-b93a-e9ceb1539f8d TC-711d04aa-0bf3-4eb0-8a12-29c9dd0fbff1 알림과 위치 요청을 하나씩 차례로 표시한다`() {
        val registry = spyk<ActivityResultRegistry>()
        val requestCodeList = mutableListOf<Int>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } answers {
            requestCodeList += firstArg<Int>()
        }
        val notificationResultList = mutableListOf<PermissionResult>()
        val locationResultList = mutableListOf<PermissionResult>()
        val registryOwner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = registry
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                RequestPermissionEffect(
                    permission = Permission.NOTIFICATION,
                    onResult = { result -> notificationResultList += result },
                )
                RequestPermissionEffect(
                    permission = Permission.LOCATION,
                    onResult = { result -> locationResultList += result },
                )
            }
        }
        composeRule.waitForIdle()

        registry.launchedPermissionList.single() shouldContainExactly listOf(Manifest.permission.POST_NOTIFICATIONS)

        composeRule.runOnUiThread { registry.dispatchResult(requestCodeList[0], notificationResult(isGranted = true)) }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 2
        registry.launchedPermissionList[1] shouldContain Manifest.permission.ACCESS_FINE_LOCATION

        composeRule.runOnUiThread { registry.dispatchResult(requestCodeList[1], locationResult(isFineGranted = false, isCoarseGranted = false)) }
        composeRule.waitForIdle()

        notificationResultList.single() shouldBe PermissionResult.GRANTED
        locationResultList.single() shouldBe PermissionResult.DENIED
    }

    @Test
    fun `TC-b34f6ade-55e3-4a88-b93a-e9ceb1539f8d 앞선 요청이 표시된 동안 화면이 재생성되어도 차례를 기다리던 요청은 앞선 요청에 응답한 뒤 표시된다`() {
        val registry = spyk<ActivityResultRegistry>()
        val requestCodeList = mutableListOf<Int>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } answers {
            requestCodeList += firstArg<Int>()
        }
        val notificationResultList = mutableListOf<PermissionResult>()
        val locationResultList = mutableListOf<PermissionResult>()
        val registryOwner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = registry
            }
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()

        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store) {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                    RequestPermissionEffect(
                        permission = Permission.NOTIFICATION,
                        onResult = { result -> notificationResultList += result },
                    )
                    RequestPermissionEffect(
                        permission = Permission.LOCATION,
                        onResult = { result -> locationResultList += result },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        registry.launchedPermissionList.single() shouldContainExactly listOf(Manifest.permission.POST_NOTIFICATIONS)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1

        composeRule.runOnUiThread { registry.dispatchResult(requestCodeList[0], notificationResult(isGranted = true)) }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 2
        registry.launchedPermissionList[1] shouldContain Manifest.permission.ACCESS_FINE_LOCATION

        composeRule.runOnUiThread { registry.dispatchResult(requestCodeList[1], locationResult(isFineGranted = true, isCoarseGranted = true)) }
        composeRule.waitForIdle()

        notificationResultList.single() shouldBe PermissionResult.GRANTED
        locationResultList.single() shouldBe PermissionResult.GRANTED
    }

    @Test
    fun `다른 화면의 같은 권한 요청이 차례를 기다리는 동안 앞선 요청이 허용되면 다시 요청하지 않고 이미 허용이다`() {
        val registry = spyk<ActivityResultRegistry>()
        val requestCodeList = mutableListOf<Int>()
        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } answers {
            requestCodeList += firstArg<Int>()
        }
        val firstResultList = mutableListOf<PermissionResult>()
        val secondResultList = mutableListOf<PermissionResult>()
        val registryOwner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = registry
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides screenViewModelStoreOwner()) {
                    RequestPermissionEffect(
                        permission = Permission.LOCATION,
                        onResult = { result -> firstResultList += result },
                    )
                }
                CompositionLocalProvider(LocalViewModelStoreOwner provides screenViewModelStoreOwner()) {
                    RequestPermissionEffect(
                        permission = Permission.LOCATION,
                        onResult = { result -> secondResultList += result },
                    )
                }
            }
        }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1

        composeRule.runOnUiThread {
            val result = locationResult(isFineGranted = true, isCoarseGranted = true)
            shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(*result.keys.toTypedArray())
            registry.dispatchResult(requestCodeList[0], result)
        }
        composeRule.waitForIdle()

        registry.launchedPermissionList shouldHaveSize 1
        firstResultList.single() shouldBe PermissionResult.GRANTED
        secondResultList.single() shouldBe PermissionResult.ALREADY_GRANTED
    }

    // Android는 설정 변경 동안 저장 상태와 retain 값을 함께 보관한다.
    private fun emulateConfigurationChange(content: @Composable () -> Unit) {
        val restorationTester = StateRestorationTester(composeRule)
        val store = ManagedRetainedValuesStore()

        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = store, content = content)
        }
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
    }

    // 프로세스가 다시 만들어지면 저장 상태만 복원되고 retain 값은 남지 않는다.
    private fun emulateProcessRecreation(content: @Composable () -> Unit) {
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent(content)
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
    }

    // 화면마다 자기 ViewModel 범위를 가지므로, 범위가 다른 두 화면의 요청은 응답을 기다리는 요청을 나눠 갖지 않는다.
    @Composable
    private fun screenViewModelStoreOwner(): ViewModelStoreOwner =
        remember {
            object : ViewModelStoreOwner {
                override val viewModelStore: ViewModelStore = ViewModelStore()
            }
        }

    private fun setRequestPermissionEffect(
        permission: Permission,
        registry: ActivityResultRegistry,
        onResult: (PermissionResult) -> Unit = {},
        lifecycleOwner: TestLifecycleOwner = TestLifecycleOwner(Lifecycle.State.STARTED),
        recomposeCount: MutableIntState = mutableIntStateOf(0),
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                RequestPermissionContent(
                    permission = permission,
                    registry = registry,
                    onResult = onResult,
                    recomposeCount = recomposeCount,
                )
            }
        }
    }

    @Composable
    private fun RequestPermissionContent(
        permission: Permission,
        registry: ActivityResultRegistry,
        onResult: (PermissionResult) -> Unit = {},
        recomposeCount: MutableIntState = mutableIntStateOf(0),
    ) {
        val registryOwner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = registry
            }

        CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
            // 재구성 계기를 효과 호출부와 같은 람다에서 읽어야 효과가 다시 호출된다.
            Text(text = "$APP_CONTENT ${recomposeCount.intValue}")
            RequestPermissionEffect(
                permission = permission,
                onResult = onResult,
            )
        }
    }

    private fun permissionResultRegistry(result: Map<String, Boolean>): ActivityResultRegistry {
        val registry = spyk<ActivityResultRegistry>()

        every { registry.onLaunch(any(), any<ActivityResultContract<Any?, Any?>>(), any(), any()) } answers {
            // 실제 시스템은 허용 응답과 함께 권한 상태도 바꾸므로 조회 결과가 응답을 따라가게 한다.
            val grantedList = result.filterValues { isGranted -> isGranted }.keys
            if (grantedList.isNotEmpty()) {
                shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(*grantedList.toTypedArray())
            }

            registry.dispatchResult(firstArg(), result)
        }

        return registry
    }

    companion object {
        private const val APP_CONTENT = "앱 화면"
        private const val GRANTED_CONTENT = "허용 여부="
        private const val FIRST_SCREEN = "첫 화면"
        private const val SECOND_SCREEN = "다른 화면"
        private const val SCREEN_KEY = "screen"

        private fun notificationResult(isGranted: Boolean) = mapOf(Manifest.permission.POST_NOTIFICATIONS to isGranted)

        private fun cameraResult(isGranted: Boolean) = mapOf(Manifest.permission.CAMERA to isGranted)

        private fun locationResult(
            isFineGranted: Boolean,
            isCoarseGranted: Boolean,
        ) = mapOf(
            Manifest.permission.ACCESS_FINE_LOCATION to isFineGranted,
            Manifest.permission.ACCESS_COARSE_LOCATION to isCoarseGranted,
        )
    }
}

private val ActivityResultRegistry.launchedPermissionList: List<List<String>>
    get() {
        val inputList = mutableListOf<Array<String>>()
        verify(atLeast = 0) { onLaunch(any(), any<ActivityResultContract<Array<String>, Map<String, Boolean>>>(), capture(inputList), any()) }

        return inputList.map(Array<String>::toList)
    }
