package io.github.taetae98coding.diary.feature.file.ui.saver

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.taetae98coding.diary.core.testing.file.downloadedFile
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
class AndroidFileSaverTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-6994f23c-111a-4656-880b-6ac762559c96 저장 창이 열린 동안 화면이 재생성되어도 고른 곳과 받은 파일이 다시 만들어진 화면에 전달된다`() {
        val file = Arb.downloadedFile().next()
        val uri = Uri.parse("content://documents/${Arb.int().next()}")
        val harness = ActivityResultRegistryHarness()
        val resultList = mutableListOf<FileSaveResult>()
        lateinit var saver: FileSaver
        val tester = StateRestorationTester(composeRule)

        tester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                saver = remember { AndroidFileSaverFactory() }.rememberFileSaver(onResult = { result -> resultList += result })
            }
        }
        composeRule.runOnIdle { saver.save(file = file) }
        tester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(harness.launchedRequestCode.shouldNotBeNull(), uri) }

        composeRule.runOnIdle { resultList shouldBe listOf(FileSaveResult.Picked(file = file, destination = uri.toString())) }
    }

    @Test
    fun `TC-c2f235d3-80b6-4642-a806-fcb0a3ab29f9 저장 창이 열린 동안 시스템이 앱을 정리했다가 다시 만들어도 고른 곳과 받은 파일이 되살아난 화면에 전달된다`() {
        val file = Arb.downloadedFile().next()
        val uri = Uri.parse("content://documents/${Arb.int().next()}")
        var harness = ActivityResultRegistryHarness()
        val resultList = mutableListOf<FileSaveResult>()
        lateinit var saver: FileSaver
        val tester = StateRestorationTester(composeRule)

        tester.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides harness.owner) {
                saver = remember { AndroidFileSaverFactory() }.rememberFileSaver(onResult = { result -> resultList += result })
            }
        }
        composeRule.runOnIdle { saver.save(file = file) }
        val requestCode = harness.launchedRequestCode.shouldNotBeNull()
        // 시스템이 앱을 정리하면 결과 전달 수단도 새로 만들어지고, 남겨 둔 상태에서 저장 창을 연 기록을 되살린다.
        val savedState = Bundle().also { bundle -> harness.registry.onSaveInstanceState(bundle) }
        harness = ActivityResultRegistryHarness().also { restored -> restored.registry.onRestoreInstanceState(savedState) }
        tester.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { harness.registry.dispatchResult(requestCode, uri) }

        composeRule.runOnIdle { resultList shouldBe listOf(FileSaveResult.Picked(file = file, destination = uri.toString())) }
    }
}
