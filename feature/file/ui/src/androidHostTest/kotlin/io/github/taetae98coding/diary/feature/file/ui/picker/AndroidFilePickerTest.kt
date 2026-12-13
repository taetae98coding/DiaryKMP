package io.github.taetae98coding.diary.feature.file.ui.picker

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.taetae98coding.diary.core.model.file.FileUri
import io.github.taetae98coding.diary.feature.file.ui.ActivityResultRegistryHarness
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
class AndroidFilePickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-297131e8-7445-4e19-a12c-12f900568c0d 선택 도구가 열린 동안 화면이 재생성되어도 고른 파일이 다시 만들어진 화면에 전달된다`() {
        val uri = Uri.parse("content://documents/${Arb.int().next()}")
        val harness = ActivityResultRegistryHarness()
        val pickedList = mutableListOf<FileUri>()
        lateinit var picker: FilePicker
        val tester = StateRestorationTester(composeRule)

        tester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                picker = remember { AndroidFilePickerFactory() }.rememberFilePicker(onPick = { value -> pickedList += value })
            }
        }
        composeRule.runOnIdle { picker.open() }
        tester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(harness.launchedRequestCode.shouldNotBeNull(), uri) }

        composeRule.runOnIdle { pickedList shouldBe listOf(FileUri(uri.toString())) }
    }

    @Test
    fun `TC-297131e8-7445-4e19-a12c-12f900568c0d 선택 도구가 열린 동안 시스템이 앱을 정리했다가 다시 만들어도 고른 파일이 다시 만들어진 화면에 전달된다`() {
        val uri = Uri.parse("content://documents/${Arb.int().next()}")
        var harness = ActivityResultRegistryHarness()
        val pickedList = mutableListOf<FileUri>()
        lateinit var picker: FilePicker
        val tester = StateRestorationTester(composeRule)

        tester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                picker = remember { AndroidFilePickerFactory() }.rememberFilePicker(onPick = { value -> pickedList += value })
            }
        }
        composeRule.runOnIdle { picker.open() }
        val requestCode = harness.launchedRequestCode.shouldNotBeNull()
        // 시스템이 앱을 정리하면 결과 전달 수단도 새로 만들어지고, 남겨 둔 상태에서 선택 도구를 연 기록을 되살린다.
        val savedState = Bundle().also { bundle -> harness.registry.onSaveInstanceState(bundle) }
        harness = ActivityResultRegistryHarness().also { restored -> restored.registry.onRestoreInstanceState(savedState) }
        tester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(requestCode, uri) }

        composeRule.runOnIdle { pickedList shouldBe listOf(FileUri(uri.toString())) }
    }
}
