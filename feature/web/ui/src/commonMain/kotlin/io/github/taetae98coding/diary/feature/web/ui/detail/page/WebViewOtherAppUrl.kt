package io.github.taetae98coding.diary.feature.web.ui.detail.page

// 주소의 종류는 첫 ':' 앞의 이름이며, 영문자로 시작하고 영문자·숫자·'+'·'-'·'.'로 이어진다(RFC 3986).
private val schemeRegex = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")

private val webSchemeSet = setOf("http", "https")

private val webViewSchemeSet = webSchemeSet + setOf("about", "data", "blob", "javascript")

internal fun String.opensInOtherApp(): Boolean {
    val scheme = schemeOrNull() ?: return false

    return scheme !in webViewSchemeSet
}

internal fun String.isWebUrl(): Boolean = schemeOrNull() in webSchemeSet

private fun String.schemeOrNull(): String? =
    schemeRegex
        .find(this)
        ?.groupValues
        ?.get(1)
        ?.lowercase()
