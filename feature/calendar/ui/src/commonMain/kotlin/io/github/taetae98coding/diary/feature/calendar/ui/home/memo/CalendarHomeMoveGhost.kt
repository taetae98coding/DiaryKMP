package io.github.taetae98coding.diary.feature.calendar.ui.home.memo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.Ref
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import io.github.taetae98coding.diary.compose.calendar.CalendarDefaults
import io.github.taetae98coding.diary.compose.calendar.move.CalendarItemMoveState
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.compose.theme.preview.ScreenPreview
import io.github.taetae98coding.diary.core.model.memo.CalendarMemo
import io.github.taetae98coding.diary.feature.calendar.ui.previewCalendarMemo

internal const val CALENDAR_HOME_MOVE_GHOST_TEST_TAG: String = "CalendarHomeMoveGhost"

@Composable
internal fun CalendarHomeMoveGhost(
    moveState: CalendarItemMoveState,
    modifier: Modifier = Modifier,
    memoProvider: () -> List<CalendarMemo> = { emptyList() },
) {
    val moving = moveState.moving ?: return
    val memo = remember(moving) { memoProvider().firstOrNull { it.id == moving.key } } ?: return
    val density = LocalDensity.current
    val coordinatesRef = remember { Ref<LayoutCoordinates>() }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .onPlaced { coordinates -> coordinatesRef.value = coordinates },
    ) {
        moving.pieceBoundsList.forEach { pieceBounds ->
            CalendarHomeMemoText(
                memo = memo,
                modifier =
                    Modifier
                        .offset {
                            val coordinates = coordinatesRef.value ?: return@offset IntOffset.Zero
                            val dragDelta = moveState.pointerPosition - moving.startPointerPosition

                            coordinates.windowToLocal(pieceBounds.topLeft + dragDelta).round()
                        }.size(with(density) { pieceBounds.size.toDpSize() })
                        .shadow(elevation = CalendarHomeMoveGhostDefaults.Elevation, shape = CalendarDefaults.itemShape)
                        .testTag(CALENDAR_HOME_MOVE_GHOST_TEST_TAG)
                        .clearAndSetSemantics {},
            )
        }
    }
}

@ScreenPreview
@Composable
private fun CalendarHomeMoveGhostPreview() {
    val memoList = remember { listOf(previewCalendarMemo()) }

    DiaryTheme {
        CalendarHomeMoveGhost(
            moveState = remember { CalendarItemMoveState() },
            memoProvider = { memoList },
        )
    }
}
