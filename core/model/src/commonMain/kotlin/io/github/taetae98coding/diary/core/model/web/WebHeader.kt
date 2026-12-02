package io.github.taetae98coding.diary.core.model.web

public data class WebHeader(
    val name: String,
    val value: String,
)

public fun WebHeader.trimmed(): WebHeader =
    copy(
        name = name.trim(),
        value = value.trim(),
    )
