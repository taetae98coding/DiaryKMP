@file:OptIn(ExperimentalUnicodeApi::class)

package io.github.taetae98coding.diary.library.kotlin.text

import kotlin.text.unicode.ExperimentalUnicodeApi
import kotlin.text.unicode.forEachCodePoint

public fun String.codePointLength(): Int {
    var length = 0
    forEachCodePoint { length++ }

    return length
}
