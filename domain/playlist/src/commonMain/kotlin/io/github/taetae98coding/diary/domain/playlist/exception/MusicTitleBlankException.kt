package io.github.taetae98coding.diary.domain.playlist.exception

public class MusicTitleBlankException(
    override val message: String? = "Music title is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
