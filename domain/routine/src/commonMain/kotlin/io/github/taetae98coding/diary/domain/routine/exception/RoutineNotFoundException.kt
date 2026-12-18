package io.github.taetae98coding.diary.domain.routine.exception

public class RoutineNotFoundException(
    override val message: String? = "Routine is not found.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
