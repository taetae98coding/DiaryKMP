package io.github.taetae98coding.diary.domain.file.exception

public class FileTitleBlankException(
    override val message: String? = "File title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
