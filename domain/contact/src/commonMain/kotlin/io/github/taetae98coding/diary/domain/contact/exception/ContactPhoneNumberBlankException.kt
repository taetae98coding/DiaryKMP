package io.github.taetae98coding.diary.domain.contact.exception

public class ContactPhoneNumberBlankException(
    override val message: String? = "Contact phone number is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
