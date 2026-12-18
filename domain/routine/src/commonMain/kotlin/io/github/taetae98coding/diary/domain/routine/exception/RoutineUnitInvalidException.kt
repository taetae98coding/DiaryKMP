package io.github.taetae98coding.diary.domain.routine.exception

public class RoutineUnitInvalidException(
    override val message: String? = "Routine unit is invalid.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
