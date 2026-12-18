package io.github.taetae98coding.diary.domain.contact.exception

public class ContactNameBlankException(
    override val message: String? = "Contact name is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
