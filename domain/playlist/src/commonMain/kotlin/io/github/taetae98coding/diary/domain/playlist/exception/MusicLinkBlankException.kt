package io.github.taetae98coding.diary.domain.playlist.exception

public class MusicLinkBlankException(
    override val message: String? = "Music link is blank.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
