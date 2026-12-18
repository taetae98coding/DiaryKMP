package io.github.taetae98coding.diary.domain.dday.exception

public class DDayTitleBlankException(
    override val message: String? = "D-day title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
