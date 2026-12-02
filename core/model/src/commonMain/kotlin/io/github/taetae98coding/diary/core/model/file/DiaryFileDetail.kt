package io.github.taetae98coding.diary.core.model.file

public data class DiaryFileDetail(
    val name: String,
    val title: String,
    val description: String,
)

public fun DiaryFileDetail.trimmed(): DiaryFileDetail =
    copy(
        name = name.trim(),
        title = title.trim(),
        description = description.trim(),
    )
