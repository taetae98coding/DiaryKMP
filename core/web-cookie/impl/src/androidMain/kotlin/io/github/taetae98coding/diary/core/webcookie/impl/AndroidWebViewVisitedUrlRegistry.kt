package io.github.taetae98coding.diary.core.webcookie.impl

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.taetae98coding.diary.core.webcookie.api.WebViewVisitedUrlRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

private const val QUERY_DELIMITER = '?'
private const val FRAGMENT_DELIMITER = '#'

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidWebViewVisitedUrlRegistry : WebViewVisitedUrlRegistry {
    private val urlSet = MutableStateFlow(emptySet<String>())

    // 쿠키는 주소의 질의와 조각으로 가리지 않으므로, 그 앞부분만 남겨 같은 페이지를 한 번만 확인하게 한다.
    override fun record(url: String) {
        val pageUrl = url.substringBefore(FRAGMENT_DELIMITER).substringBefore(QUERY_DELIMITER)

        urlSet.update { set -> set + pageUrl }
    }

    override fun read(): Set<String> = urlSet.value
}
