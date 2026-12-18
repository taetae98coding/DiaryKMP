package io.github.taetae98coding.diary.domain.web.exception

public class WebTitleBlankException(
    override val message: String? = "Web title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
