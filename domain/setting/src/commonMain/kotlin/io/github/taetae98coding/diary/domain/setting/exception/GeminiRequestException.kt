package io.github.taetae98coding.diary.domain.setting.exception

public sealed class GeminiRequestException(
    cause: Throwable?,
    defaultMessage: String,
) : Exception(cause?.message ?: defaultMessage, cause) {
    public class QuotaExceeded(
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini quota is exceeded.")

    public class ModelNotFound(
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini model is not found.")

    public class Blocked(
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini blocked the request.")

    public class Truncated(
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini response was truncated.")

    public class Timeout(
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini request timed out.")

    public class Network(
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini request failed due to the network.")

    public class Server(
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini server failed.")

    public class Other(
        public val description: String,
        cause: Throwable?,
    ) : GeminiRequestException(cause = cause, defaultMessage = "Gemini request failed.")
}
