package io.github.taetae98coding.diary.domain.file.exception

public class FileTooLargeException(
    override val message: String? = "File is too large.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
