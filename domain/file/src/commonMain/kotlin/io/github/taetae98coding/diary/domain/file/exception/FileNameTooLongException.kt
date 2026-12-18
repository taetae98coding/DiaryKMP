package io.github.taetae98coding.diary.domain.file.exception

public class FileNameTooLongException(
    override val message: String? = "File name is too long.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
