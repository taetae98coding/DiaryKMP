package io.github.taetae98coding.diary.domain.file.exception

public class FileNameBlankException(
    override val message: String? = "File name is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
