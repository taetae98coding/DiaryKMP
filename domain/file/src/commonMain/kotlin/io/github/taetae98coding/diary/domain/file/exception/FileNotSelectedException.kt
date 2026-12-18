package io.github.taetae98coding.diary.domain.file.exception

public class FileNotSelectedException(
    override val message: String? = "No file is selected.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
