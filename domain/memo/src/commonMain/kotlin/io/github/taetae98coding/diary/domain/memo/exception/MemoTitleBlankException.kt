package io.github.taetae98coding.diary.domain.memo.exception

public class MemoTitleBlankException(
    override val message: String? = "Memo title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
