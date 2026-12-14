package io.github.taetae98coding.diary.core.datastore.impl

import okio.FileSystem

internal actual fun systemFileSystem(): FileSystem = FileSystem.SYSTEM
