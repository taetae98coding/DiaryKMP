package io.github.taetae98coding.diary.domain.routine.exception

public class RoutineRecordDateOutOfRangeException(
    override val message: String? = "Routine record date is out of range.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
