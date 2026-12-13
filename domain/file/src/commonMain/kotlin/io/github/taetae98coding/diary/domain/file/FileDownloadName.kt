@file:OptIn(ExperimentalUnicodeApi::class)

package io.github.taetae98coding.diary.domain.file

import kotlin.text.unicode.ExperimentalUnicodeApi
import kotlin.text.unicode.forEachCodePoint

private const val REPLACEMENT = '_'
private const val EXTENSION_SEPARATOR = '.'
private const val MAX_NAME_BYTE_COUNT = 255
private val UNSAFE_CHARACTER_SET: Set<Char> = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')
private val RESERVED_NAME_SET: Set<String> = setOf(".", "..")

internal fun String.toDownloadFileName(): String {
    val replaced = map { character -> if (character in UNSAFE_CHARACTER_SET || character.isISOControl()) REPLACEMENT else character }.joinToString(separator = "")
    val name = if (replaced in RESERVED_NAME_SET) REPLACEMENT.toString() else replaced

    return name.fitInNameByteLimit()
}

private fun String.fitInNameByteLimit(): String {
    if (utf8ByteCount() <= MAX_NAME_BYTE_COUNT) return this

    val separatorIndex = lastIndexOf(EXTENSION_SEPARATOR)
    val extension = if (separatorIndex < 0) "" else substring(separatorIndex)
    val stem = if (separatorIndex < 0) this else substring(0, separatorIndex)
    val shortenedStem = stem.takeUtf8Bytes(limit = MAX_NAME_BYTE_COUNT - extension.utf8ByteCount())

    return if (shortenedStem.isEmpty()) takeUtf8Bytes(limit = MAX_NAME_BYTE_COUNT) else shortenedStem + extension
}

// 서로게이트 쌍과 여러 바이트를 쓰는 글자를 중간에서 자르지 않도록 코드 포인트 단위로 담는다.
private fun String.takeUtf8Bytes(limit: Int): String {
    val builder = StringBuilder()
    var byteCount = 0
    var isFull = false

    forEachCodePoint { codePoint ->
        val unit = codePoint.toString()
        val unitByteCount = unit.utf8ByteCount()

        if (isFull || byteCount + unitByteCount > limit) {
            isFull = true
        } else {
            builder.append(unit)
            byteCount += unitByteCount
        }
    }

    return builder.toString()
}

private fun String.utf8ByteCount(): Int = encodeToByteArray().size
