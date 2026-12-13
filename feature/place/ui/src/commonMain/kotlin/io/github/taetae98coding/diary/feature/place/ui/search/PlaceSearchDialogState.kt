package io.github.taetae98coding.diary.feature.place.ui.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import io.github.taetae98coding.diary.compose.map.DiaryMapBounds
import io.github.taetae98coding.diary.compose.map.DiaryMapCoordinate
import io.github.taetae98coding.diary.compose.map.DiaryMapState
import io.github.taetae98coding.diary.compose.map.isCentered
import io.github.taetae98coding.diary.compose.map.isMapCentered
import io.github.taetae98coding.diary.compose.map.provider.DiaryMapProvider
import io.github.taetae98coding.diary.compose.map.rememberDiaryMapState

@Stable
internal class PlaceSearchDialogState(
    val queryState: TextFieldState,
    val focusRequester: FocusRequester,
    val mapState: DiaryMapState,
    initialSearchBounds: DiaryMapBounds? = mapState.bounds,
    initialObservedBounds: DiaryMapBounds? = mapState.bounds,
    initialShownCoordinate: DiaryMapCoordinate? = null,
) {
    val query: String
        get() = queryState.text.toString()

    val hasQuery: Boolean by computedStateOf { queryState.text.isNotBlank() }

    var searchBounds: DiaryMapBounds? by mutableStateOf(initialSearchBounds)
        private set

    // 다시 만들어진 지도는 저장해 둔 영역을 먼저 알려 오므로, 이미 반영한 영역과 같으면 바뀐 것으로 보지 않는다.
    private var observedBounds: DiaryMapBounds? = initialObservedBounds

    private var shownCoordinate: DiaryMapCoordinate? = initialShownCoordinate

    fun showOnMap(coordinate: DiaryMapCoordinate) {
        shownCoordinate = coordinate
        mapState.moveTo(coordinate)
    }

    fun showOnMapOrSelect(
        coordinate: DiaryMapCoordinate,
        onSelect: () -> Unit,
    ) {
        if (mapState.isCentered(coordinate)) {
            onSelect()
        } else {
            showOnMap(coordinate)
        }
    }

    fun updateSearchBounds(
        bounds: DiaryMapBounds?,
        center: DiaryMapCoordinate?,
    ) {
        if (bounds == observedBounds) return

        observedBounds = bounds

        val shown = shownCoordinate

        shownCoordinate = null

        if (shown != null && bounds != null && isMapCentered(center = center, bounds = bounds, target = shown)) return

        searchBounds = bounds
    }

    companion object {
        private const val SEARCH_SOUTH_KEY = "searchSouth"
        private const val SEARCH_NORTH_KEY = "searchNorth"
        private const val SEARCH_WEST_KEY = "searchWest"
        private const val SEARCH_EAST_KEY = "searchEast"
        private const val OBSERVED_SOUTH_KEY = "observedSouth"
        private const val OBSERVED_NORTH_KEY = "observedNorth"
        private const val OBSERVED_WEST_KEY = "observedWest"
        private const val OBSERVED_EAST_KEY = "observedEast"
        private const val SHOWN_LATITUDE_KEY = "shownLatitude"
        private const val SHOWN_LONGITUDE_KEY = "shownLongitude"

        fun saver(
            queryState: TextFieldState,
            focusRequester: FocusRequester,
            mapState: DiaryMapState,
        ): Saver<PlaceSearchDialogState, Any> =
            mapSaver(
                save = { state ->
                    mapOf(
                        SEARCH_SOUTH_KEY to state.searchBounds?.south,
                        SEARCH_NORTH_KEY to state.searchBounds?.north,
                        SEARCH_WEST_KEY to state.searchBounds?.west,
                        SEARCH_EAST_KEY to state.searchBounds?.east,
                        OBSERVED_SOUTH_KEY to state.observedBounds?.south,
                        OBSERVED_NORTH_KEY to state.observedBounds?.north,
                        OBSERVED_WEST_KEY to state.observedBounds?.west,
                        OBSERVED_EAST_KEY to state.observedBounds?.east,
                        SHOWN_LATITUDE_KEY to state.shownCoordinate?.latitude,
                        SHOWN_LONGITUDE_KEY to state.shownCoordinate?.longitude,
                    )
                },
                restore = { saved ->
                    PlaceSearchDialogState(
                        queryState = queryState,
                        focusRequester = focusRequester,
                        mapState = mapState,
                        initialSearchBounds = saved.boundsOrNull(SEARCH_SOUTH_KEY, SEARCH_NORTH_KEY, SEARCH_WEST_KEY, SEARCH_EAST_KEY),
                        initialObservedBounds = saved.boundsOrNull(OBSERVED_SOUTH_KEY, OBSERVED_NORTH_KEY, OBSERVED_WEST_KEY, OBSERVED_EAST_KEY),
                        initialShownCoordinate = saved.coordinateOrNull(),
                    )
                },
            )

        private fun Map<String, Any?>.boundsOrNull(
            southKey: String,
            northKey: String,
            westKey: String,
            eastKey: String,
        ): DiaryMapBounds? {
            val south = get(southKey) as Double?
            val north = get(northKey) as Double?
            val west = get(westKey) as Double?
            val east = get(eastKey) as Double?

            if (listOf(south, north, west, east).any { value -> value == null }) return null

            return DiaryMapBounds(
                south = checkNotNull(south),
                north = checkNotNull(north),
                west = checkNotNull(west),
                east = checkNotNull(east),
            )
        }

        private fun Map<String, Any?>.coordinateOrNull(): DiaryMapCoordinate? {
            val latitude = get(SHOWN_LATITUDE_KEY) as Double?
            val longitude = get(SHOWN_LONGITUDE_KEY) as Double?

            return if (latitude == null || longitude == null) null else DiaryMapCoordinate(latitude = latitude, longitude = longitude)
        }
    }
}

@Composable
internal fun rememberPlaceSearchDialogState(
    initialProvider: DiaryMapProvider,
    initialCoordinate: DiaryMapCoordinate? = null,
): PlaceSearchDialogState {
    val queryState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val mapState =
        rememberDiaryMapState(
            initialProvider = initialProvider,
            initialCoordinate = initialCoordinate,
        )

    return rememberSaveable(
        queryState,
        focusRequester,
        mapState,
        saver = PlaceSearchDialogState.saver(queryState = queryState, focusRequester = focusRequester, mapState = mapState),
    ) {
        PlaceSearchDialogState(
            queryState = queryState,
            focusRequester = focusRequester,
            mapState = mapState,
        )
    }
}

@Composable
internal fun rememberPlaceSearchDialogState(hostMapState: DiaryMapState): PlaceSearchDialogState =
    rememberPlaceSearchDialogState(
        initialProvider = hostMapState.provider,
        initialCoordinate = hostMapState.coordinate,
    )
