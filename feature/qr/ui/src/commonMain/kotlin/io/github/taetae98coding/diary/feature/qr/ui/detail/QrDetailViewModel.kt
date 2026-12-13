package io.github.taetae98coding.diary.feature.qr.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import io.github.taetae98coding.diary.core.model.qr.QrDetail
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.qr.exception.QrValueEmptyException
import io.github.taetae98coding.diary.domain.qr.exception.QrValueTooLongException
import io.github.taetae98coding.diary.domain.qr.usecase.DeleteQrUseCase
import io.github.taetae98coding.diary.domain.qr.usecase.FindQrUseCase
import io.github.taetae98coding.diary.domain.qr.usecase.UpdateQrUseCase
import io.github.taetae98coding.diary.domain.setting.usecase.GetDefaultMapProviderUseCase
import io.github.taetae98coding.diary.feature.qr.ui.add.QrScanWaitingOwner
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@AssistedInject
internal class QrDetailViewModel(
    @Assisted private val id: Uuid,
    private val updateQrUseCase: UpdateQrUseCase,
    private val deleteQrUseCase: DeleteQrUseCase,
    findQrUseCase: FindQrUseCase,
    getDefaultMapProviderUseCase: GetDefaultMapProviderUseCase,
) : ViewModel(),
    QrScanWaitingOwner {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ManualViewModelAssistedFactory {
        fun create(id: Uuid): QrDetailViewModel
    }

    override val isScanWaiting: StateFlow<Boolean>
        field = MutableStateFlow(false)

    private val isUpdateInProgress = MutableStateFlow(false)
    private val isDeleteInProgress = MutableStateFlow(false)

    val uiState: StateFlow<QrDetailUiState> =
        combine(
            findQrUseCase(parameter = id),
            isUpdateInProgress,
            isDeleteInProgress,
            getDefaultMapProviderUseCase(),
        ) { result, isUpdateInProgress, isDeleteInProgress, providerResult ->
            result.getOrNull()?.let { qr ->
                QrDetailUiState.Content(
                    id = qr.id,
                    detail = qr.detail,
                    isUpdateInProgress = isUpdateInProgress,
                    isDeleteInProgress = isDeleteInProgress,
                    defaultProvider = providerResult.getOrNull(),
                )
            } ?: QrDetailUiState.Loading
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = QrDetailUiState.Loading,
        )

    private val _effect = Channel<QrDetailEffect>(Channel.BUFFERED)
    val effect: Flow<QrDetailEffect> = _effect.receiveAsFlow()

    fun update(detail: QrDetail) {
        if (isUpdateInProgress.value) return

        viewModelScope.launch {
            isUpdateInProgress.value = true
            try {
                updateQrUseCase(parameter = UpdateQrUseCase.Parameter(id = id, detail = detail))
                    .onSuccess { _effect.send(QrDetailEffect.UpdateSucceeded) }
                    .onFailure { throwable ->
                        when (throwable) {
                            is QrValueEmptyException -> _effect.send(QrDetailEffect.ValueEmpty)
                            is QrValueTooLongException -> _effect.send(QrDetailEffect.ValueTooLong)
                        }
                    }
            } finally {
                isUpdateInProgress.value = false
            }
        }
    }

    fun delete() {
        if (isDeleteInProgress.value) return

        viewModelScope.launch {
            isDeleteInProgress.value = true
            try {
                deleteQrUseCase(parameter = id)
                    .onSuccess { _effect.send(QrDetailEffect.DeleteSucceeded) }
            } finally {
                isDeleteInProgress.value = false
            }
        }
    }

    override fun markScanWaiting() {
        isScanWaiting.value = true
    }

    override fun clearScanWaiting() {
        isScanWaiting.value = false
    }
}
