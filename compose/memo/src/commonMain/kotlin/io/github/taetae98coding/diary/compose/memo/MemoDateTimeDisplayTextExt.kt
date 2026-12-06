package io.github.taetae98coding.diary.compose.memo

import androidx.compose.runtime.Composable
import io.github.taetae98coding.diary.compose.core.format.toDisplayText
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import kotlinx.datetime.LocalDateTime

@Composable
public fun MemoDateTime.toDisplayText(): String =
    when (this) {
        is MemoDateTime.AllDay if dateRange.start == dateRange.endInclusive -> dateRange.start.toDisplayText()
        is MemoDateTime.AllDay -> "${dateRange.start.toDisplayText()} ~ ${dateRange.endInclusive.toDisplayText()}"
        is MemoDateTime.DateTime if start.date == endInclusive.date -> "${start.toDisplayText()} ~ ${endInclusive.time.toDisplayText()}"
        is MemoDateTime.DateTime -> "${start.toDisplayText()} ~ ${endInclusive.date.toDisplayText()} ${endInclusive.time.toDisplayText()}"
    }

@Composable
private fun LocalDateTime.toDisplayText(): String = "${date.toDisplayText()} ${time.toDisplayText()}"
