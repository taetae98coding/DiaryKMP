package io.github.taetae98coding.diary.feature.place.ui.search

import io.github.taetae98coding.diary.core.model.location.CoordinateBounds
import io.github.taetae98coding.diary.core.model.map.MapProvider
import io.github.taetae98coding.diary.domain.place.usecase.FetchSearchedPlaceUseCase

internal data class PlaceSearchRequest(
    val query: String,
    val provider: MapProvider,
    val bounds: CoordinateBounds? = null,
    val searchBounds: CoordinateBounds? = bounds,
)

// 목록의 장소로 지도를 옮긴 뒤에는 요청에 담는 영역이 다시 검색할지 정하는 영역과 다를 수 있으므로, 같은 검색인지는 다시 검색하는 기준(앞뒤 공백을 뺀 검색어, 제공자, 기준 영역)으로 판단한다.
internal fun PlaceSearchRequest.isSameSearch(other: PlaceSearchRequest): Boolean = query.trim() == other.query.trim() && provider == other.provider && searchBounds == other.searchBounds

internal fun PlaceSearchRequest.toParameter(): FetchSearchedPlaceUseCase.Parameter =
    FetchSearchedPlaceUseCase.Parameter(
        query = query,
        provider = provider,
        bounds = bounds,
    )
