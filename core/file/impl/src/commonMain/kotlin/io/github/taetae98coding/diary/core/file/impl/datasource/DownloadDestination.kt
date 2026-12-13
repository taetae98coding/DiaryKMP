package io.github.taetae98coding.diary.core.file.impl.datasource

import kotlinx.io.RawSink

internal interface DownloadDestination {
    fun openSink(destination: String): RawSink

    fun delete(destination: String)
}
