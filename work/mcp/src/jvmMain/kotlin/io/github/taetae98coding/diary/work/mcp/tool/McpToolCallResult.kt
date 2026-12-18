package io.github.taetae98coding.diary.work.mcp.tool

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal sealed interface McpToolCallResult {
    data class Success(
        val content: JsonElement,
    ) : McpToolCallResult

    data class Failure(
        val message: String,
    ) : McpToolCallResult
}

internal suspend fun McpTool.call(arguments: JsonObject): McpToolCallResult =
    try {
        McpToolCallResult.Success(content = execute(McpToolArguments(arguments)))
    } catch (exception: CancellationException) {
        throw exception
    } catch (throwable: Throwable) {
        McpToolCallResult.Failure(message = throwable.toFailureMessage())
    }

private fun Throwable.toFailureMessage(): String = message?.takeIf(String::isNotBlank) ?: UNKNOWN_FAILURE_MESSAGE

private const val UNKNOWN_FAILURE_MESSAGE = "The request failed."
