package io.github.taetae98coding.diary.feature.memo.ui

import androidx.lifecycle.SavedStateHandle

// 시스템이 앱을 정리하면 저장해 둔 값만 남고, 되살아난 ViewModel은 그 값으로 만든 새 SavedStateHandle을 받는다.
internal fun SavedStateHandle.restoredCopy(): SavedStateHandle = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })
