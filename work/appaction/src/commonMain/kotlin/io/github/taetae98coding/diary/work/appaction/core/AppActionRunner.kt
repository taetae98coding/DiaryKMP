package io.github.taetae98coding.diary.work.appaction.core

import io.github.taetae98coding.diary.domain.core.FlowUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

internal suspend fun <T> runAppAction(block: suspend () -> T): T =
    try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: AppActionException) {
        throw exception
    } catch (throwable: Throwable) {
        throw AppActionException.Failure(message = throwable.toFailureMessage(), cause = throwable)
    }

private fun Throwable.toFailureMessage(): String = message?.takeIf(String::isNotBlank) ?: UNKNOWN_FAILURE_MESSAGE

private const val UNKNOWN_FAILURE_MESSAGE = "The request failed."

public suspend fun <Parameter, Output> FlowUseCase<Parameter, Output>.readFirst(parameter: Parameter): Output = invoke(parameter = parameter).first().getOrThrow()
