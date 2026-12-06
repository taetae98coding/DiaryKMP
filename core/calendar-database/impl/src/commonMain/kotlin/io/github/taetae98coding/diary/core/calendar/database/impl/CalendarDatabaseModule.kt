package io.github.taetae98coding.diary.core.calendar.database.impl

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.github.taetae98coding.diary.core.calendar.database.impl.di.CalendarDatabaseBuilder

@BindingContainer
@ContributesTo(AppScope::class)
public object CalendarDatabaseModule {
    @Provides
    @SingleIn(AppScope::class)
    internal fun providesCalendarDatabase(
        @CalendarDatabaseBuilder
        builder: RoomDatabase.Builder<CalendarDatabase>,
    ): CalendarDatabase =
        builder
            .setDriver(BundledSQLiteDriver())
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
}
