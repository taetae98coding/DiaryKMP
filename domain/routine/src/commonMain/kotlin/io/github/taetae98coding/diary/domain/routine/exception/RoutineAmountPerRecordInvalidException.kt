package io.github.taetae98coding.diary.domain.routine.exception

public class RoutineAmountPerRecordInvalidException(
    override val message: String? = "Routine amount per record is invalid.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
