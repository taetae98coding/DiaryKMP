package io.github.taetae98coding.diary.domain.place.exception

public class PlaceTitleBlankException(
    override val message: String? = "Place title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
