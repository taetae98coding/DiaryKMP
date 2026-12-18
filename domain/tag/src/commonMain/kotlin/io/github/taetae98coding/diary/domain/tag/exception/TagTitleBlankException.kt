package io.github.taetae98coding.diary.domain.tag.exception

public class TagTitleBlankException(
    override val message: String? = "Tag title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
