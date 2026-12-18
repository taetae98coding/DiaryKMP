package io.github.taetae98coding.diary.domain.place.exception

public class PlaceCoordinateInvalidException(
    override val message: String? = "Place coordinate is invalid.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
