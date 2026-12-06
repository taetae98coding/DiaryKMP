package io.github.taetae98coding.diary.core.model.playlist

public data class MusicDetail(
    val title: String,
    val artist: String,
    val link: String,
) {
    public companion object {
        public val EMPTY: MusicDetail =
            MusicDetail(
                title = "",
                artist = "",
                link = "",
            )
    }
}

public fun MusicDetail.trimmed(): MusicDetail =
    copy(
        title = title.trim(),
        artist = artist.trim(),
        link = link.trim(),
    )
