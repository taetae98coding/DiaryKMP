package io.github.taetae98coding.diary.domain.playlist.exception

public class MusicLinkNotYoutubeException(
    override val message: String? = "Music link is not a YouTube link.",
    override val cause: Throwable? = null,
) : Exception(message, cause)
