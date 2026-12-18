package io.github.taetae98coding.diary.domain.checklist.exception

public class ChecklistTitleBlankException(
    override val message: String? = "Checklist title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
