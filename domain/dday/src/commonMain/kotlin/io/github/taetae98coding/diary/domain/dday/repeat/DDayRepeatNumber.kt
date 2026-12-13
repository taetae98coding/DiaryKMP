package io.github.taetae98coding.diary.domain.dday.repeat

import kotlinx.datetime.DateTimeUnit

public val DDAY_REPEAT_NUMBER_RANGE: IntRange = 1..99_999

internal fun Set<DateTimeUnit.DateBased>.isInRepeatNumberRange(): Boolean = toRepeatInputList().all { input -> input.number?.let { number -> number in DDAY_REPEAT_NUMBER_RANGE } == true }
