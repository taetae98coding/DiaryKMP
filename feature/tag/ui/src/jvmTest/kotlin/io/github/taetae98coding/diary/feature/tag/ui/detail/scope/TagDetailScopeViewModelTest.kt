@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.detail.scope

import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.core.model.tag.TagScope
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class TagDetailScopeViewModelTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        test("TC-1110555d-8e6c-4822-b18a-29ed6e4bd4bd TC-34dcc543-8a22-4ce7-906a-2cdae59d0e40 TC-c63a8493-76a6-41d6-b07f-8d269e98a310 새로 만든 화면은 이 태그만 범위로 시작한다") {
            runTest(mainDispatcher) {
                TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()).uiState.value shouldBe TagDetailScopeUiState(scope = TagScope.SELF)
            }
        }

        test("TC-8d95a383-bdbc-441b-9966-8a94d0a4620c 고른 범위가 그대로 유지된다") {
            runTest(mainDispatcher) {
                val viewModel = TagDetailScopeViewModel(savedStateHandle = SavedStateHandle())
                backgroundScope.launch { viewModel.uiState.collect {} }

                TagScope.entries.forEach { scope ->
                    viewModel.select(scope = scope)
                    advanceUntilIdle()

                    viewModel.uiState.value.scope shouldBe scope
                }
            }
        }

        test("TC-36d55fe8-3156-4a4b-a7e4-57a6b6dbedfe 시스템이 앱을 정리했다가 저장된 값으로 다시 만들면 고른 범위로 시작한다") {
            runTest(mainDispatcher) {
                TagScope.entries.forEach { scope ->
                    val savedStateHandle = SavedStateHandle()
                    val viewModel = TagDetailScopeViewModel(savedStateHandle = savedStateHandle)
                    backgroundScope.launch { viewModel.uiState.collect {} }
                    viewModel.select(scope = scope)
                    advanceUntilIdle()
                    val restored = SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) })

                    TagDetailScopeViewModel(savedStateHandle = restored).uiState.value.scope shouldBe scope
                }
            }
        }

        test("저장 상태에 모르는 범위 이름이 있으면 이 태그만 범위로 시작한다") {
            runTest(mainDispatcher) {
                TagDetailScopeViewModel(savedStateHandle = SavedStateHandle(mapOf("scope" to "UNKNOWN"))).uiState.value.scope shouldBe TagScope.SELF
            }
        }
    }
}
