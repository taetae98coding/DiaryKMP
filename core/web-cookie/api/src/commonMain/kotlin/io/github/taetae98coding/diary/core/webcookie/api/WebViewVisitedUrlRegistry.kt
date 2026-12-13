package io.github.taetae98coding.diary.core.webcookie.api

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

// 웹 표시 수단을 그리는 화면은 의존성 그래프 밖에 있어, 웹 표시 수단이 연 주소를 앱 전체에 하나인 이 목록에 남긴다.
public object WebViewVisitedUrlRegistry {
    private const val QUERY_DELIMITER = '?'
    private const val FRAGMENT_DELIMITER = '#'

    private val urlSet = MutableStateFlow(emptySet<String>())

    // 쿠키는 주소의 질의와 조각으로 가리지 않으므로, 그 앞부분만 남겨 같은 페이지를 한 번만 확인하게 한다.
    public fun record(url: String) {
        val pageUrl = url.substringBefore(FRAGMENT_DELIMITER).substringBefore(QUERY_DELIMITER)

        urlSet.update { set -> set + pageUrl }
    }

    public fun read(): Set<String> = urlSet.value
}
