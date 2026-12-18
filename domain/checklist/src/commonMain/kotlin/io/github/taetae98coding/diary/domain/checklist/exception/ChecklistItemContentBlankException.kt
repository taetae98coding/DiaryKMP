package io.github.taetae98coding.diary.domain.checklist.exception

public class ChecklistItemContentBlankException(
    override val message: String? = "Checklist item content is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
