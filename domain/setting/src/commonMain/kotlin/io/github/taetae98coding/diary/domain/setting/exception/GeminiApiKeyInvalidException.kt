package io.github.taetae98coding.diary.domain.setting.exception

public class GeminiApiKeyInvalidException(
    override val message: String? = "Gemini API key is invalid.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
