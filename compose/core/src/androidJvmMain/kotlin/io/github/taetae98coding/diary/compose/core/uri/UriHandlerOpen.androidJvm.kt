package io.github.taetae98coding.diary.compose.core.uri

import androidx.compose.ui.platform.UriHandler

// Android는 받을 앱이 없는 주소를, 데스크톱은 열 수 없는 환경을 예외로 알린다.
public actual suspend fun UriHandler.tryOpenUri(uri: String): Boolean = runCatching { openUri(uri) }.isSuccess
