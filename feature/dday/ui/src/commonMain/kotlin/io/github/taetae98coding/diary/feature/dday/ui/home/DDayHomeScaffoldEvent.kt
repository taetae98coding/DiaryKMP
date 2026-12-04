package io.github.taetae98coding.diary.feature.dday.ui.home

internal sealed interface DDayHomeScaffoldEvent {
    data object ClickNavigateUp : DDayHomeScaffoldEvent

    data object ClickSearch : DDayHomeScaffoldEvent

    data object ClickAdd : DDayHomeScaffoldEvent

    data object ClickFilter : DDayHomeScaffoldEvent

    data object Refresh : DDayHomeScaffoldEvent
}
