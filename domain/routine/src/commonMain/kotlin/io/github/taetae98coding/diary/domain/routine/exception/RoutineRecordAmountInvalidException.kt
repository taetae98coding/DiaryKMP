package io.github.taetae98coding.diary.domain.routine.exception

public class RoutineRecordAmountInvalidException(
    override val message: String? = "Routine record amount is invalid.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
