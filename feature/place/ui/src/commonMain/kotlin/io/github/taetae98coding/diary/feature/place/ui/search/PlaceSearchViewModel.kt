package io.github.taetae98coding.diary.feature.place.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.github.taetae98coding.diary.domain.place.usecase.FetchSearchedPlaceUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
internal class PlaceSearchViewModel(
    private val fetchSearchedPlaceUseCase: FetchSearchedPlaceUseCase,
) : ViewModel() {
    // 결과는 검색한 순간에 한 번 받는 값이므로 구독이 잠시 끊겨도 다시 조회하지 않도록 ViewModel이 들고 있는다.
    val uiState: StateFlow<PlaceSearchUiState>
        field = MutableStateFlow<PlaceSearchUiState>(PlaceSearchUiState.Idle)

    private var lastRequest: PlaceSearchRequest? = null
    private var searchJob: Job? = null

    // 화면이 다시 만들어지면 검색어가 그대로 다시 들어오므로, 마지막 검색과 같은 검색은 받은 결과를 그대로 둔다.
    fun search(request: PlaceSearchRequest) {
        if (lastRequest?.isSameSearch(request) == true) return

        val previousRequest = lastRequest

        lastRequest = request
        searchJob?.cancel()

        if (previousRequest != null && previousRequest.provider != request.provider) {
            uiState.value = PlaceSearchUiState.Idle
        }

        searchJob =
            viewModelScope.launch {
                uiState.value =
                    fetchSearchedPlaceUseCase(parameter = request.toParameter()).fold(
                        onSuccess = { placeList -> PlaceSearchUiState.Content(placeList = placeList) },
                        onFailure = { PlaceSearchUiState.Failed },
                    )
            }
    }

    fun clear() {
        lastRequest = null
        searchJob?.cancel()
        searchJob = null
        uiState.value = PlaceSearchUiState.Idle
    }
}
