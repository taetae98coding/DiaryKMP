package io.github.taetae98coding.diary.domain.web.exception

public class WebHeaderNameBlankException(
    override val message: String? = "Web header name is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
