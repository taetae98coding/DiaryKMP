package io.github.taetae98coding.diary.domain.qr.exception

public class QrValueTooLongException(
    override val message: String? = "QR value is too long.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
