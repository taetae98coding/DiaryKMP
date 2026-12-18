package io.github.taetae98coding.diary.domain.web.exception

public class WebUrlBlankException(
    override val message: String? = "Web URL is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
