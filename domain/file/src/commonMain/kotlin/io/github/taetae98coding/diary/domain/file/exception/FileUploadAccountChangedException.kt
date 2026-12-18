package io.github.taetae98coding.diary.domain.file.exception

public class FileUploadAccountChangedException(
    override val message: String? = "Account changed during file upload.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
