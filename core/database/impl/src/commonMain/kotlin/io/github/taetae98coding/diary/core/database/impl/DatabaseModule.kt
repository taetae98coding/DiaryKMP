package io.github.taetae98coding.diary.core.database.impl

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.github.taetae98coding.diary.core.database.impl.di.DiaryDatabaseBuilder

@BindingContainer
@ContributesTo(AppScope::class)
public object DatabaseModule {
    @Provides
    @SingleIn(AppScope::class)
    internal fun providesDiaryDatabase(
        @DiaryDatabaseBuilder
        builder: RoomDatabase.Builder<DiaryDatabase>,
    ): DiaryDatabase =
        builder
            .setDriver(BundledSQLiteDriver())
            .build()
}
