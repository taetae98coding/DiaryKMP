package io.github.taetae98coding.diary.core.webcookie.api

public interface WebViewVisitedUrlRegistry {
    public fun record(url: String)

    public fun read(): Set<String>
}
