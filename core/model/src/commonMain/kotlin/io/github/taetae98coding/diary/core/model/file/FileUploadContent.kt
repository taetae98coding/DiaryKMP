package io.github.taetae98coding.diary.core.model.file

public data class FileUploadContent(
    val uri: FileUri,
    val title: String,
    val description: String,
)

public fun FileUploadContent.trimmed(): FileUploadContent =
    copy(
        title = title.trim(),
        description = description.trim(),
    )
