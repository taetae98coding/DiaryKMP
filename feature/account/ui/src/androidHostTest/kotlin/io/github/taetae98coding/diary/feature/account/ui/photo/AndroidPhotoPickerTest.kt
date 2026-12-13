package io.github.taetae98coding.diary.feature.account.ui.photo

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.taetae98coding.diary.core.model.file.FileUri
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AndroidPhotoPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `선택 도구가 열린 동안 화면이 회전해 다시 만들어져도 고른 사진이 다시 만들어진 화면의 onPick으로 전달된다`() {
        val uri = Uri.parse("content://media/picker/0/${Arb.int().next()}")
        val harness = ActivityResultRegistryHarness()
        val pickedList = mutableListOf<PhotoPickResult>()
        lateinit var picker: PhotoPicker
        val tester = StateRestorationTester(composeRule)

        tester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                picker = remember { AndroidPhotoPickerFactory() }.rememberPhotoPicker(onPick = { result -> pickedList += result })
            }
        }
        composeRule.runOnIdle { picker.open() }
        tester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(harness.launchedRequestCode.shouldNotBeNull(), uri) }

        composeRule.runOnIdle { pickedList shouldBe listOf(PhotoPickResult.Picked(uri = FileUri(uri.toString()))) }
    }

    @Test
    fun `선택 도구가 열린 동안 시스템이 앱을 정리했다가 다시 만들어도 고른 사진이 다시 만들어진 화면의 onPick으로 전달된다`() {
        val uri = Uri.parse("content://media/picker/0/${Arb.int().next()}")
        var harness = ActivityResultRegistryHarness()
        val pickedList = mutableListOf<PhotoPickResult>()
        lateinit var picker: PhotoPicker
        val tester = StateRestorationTester(composeRule)

        tester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                picker = remember { AndroidPhotoPickerFactory() }.rememberPhotoPicker(onPick = { result -> pickedList += result })
            }
        }
        composeRule.runOnIdle { picker.open() }
        val requestCode = harness.launchedRequestCode.shouldNotBeNull()
        // 시스템이 앱을 정리하면 결과 전달 수단도 새로 만들어지고, 남겨 둔 상태에서 선택 도구를 연 기록을 되살린다.
        val savedState = Bundle().also { bundle -> harness.registry.onSaveInstanceState(bundle) }
        harness = ActivityResultRegistryHarness().also { restored -> restored.registry.onRestoreInstanceState(savedState) }
        tester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(requestCode, uri) }

        composeRule.runOnIdle { pickedList shouldBe listOf(PhotoPickResult.Picked(uri = FileUri(uri.toString()))) }
    }

    @Test
    fun `사진을 고르지 않고 닫으면 결과를 전달하지 않는다`() {
        val harness = ActivityResultRegistryHarness()
        val pickedList = mutableListOf<PhotoPickResult>()
        lateinit var picker: PhotoPicker

        composeRule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                picker = remember { AndroidPhotoPickerFactory() }.rememberPhotoPicker(onPick = { result -> pickedList += result })
            }
        }
        composeRule.runOnIdle { picker.open() }
        composeRule.runOnIdle { harness.registry.dispatchResult(harness.launchedRequestCode.shouldNotBeNull(), null) }

        composeRule.runOnIdle { pickedList shouldBe emptyList() }
    }
}
