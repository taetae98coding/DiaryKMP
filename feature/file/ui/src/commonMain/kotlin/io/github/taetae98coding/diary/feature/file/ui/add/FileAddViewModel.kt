package io.github.taetae98coding.diary.feature.file.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import io.github.taetae98coding.diary.core.model.file.FileUploadEvent
import io.github.taetae98coding.diary.core.model.file.FileUploadSource
import io.github.taetae98coding.diary.core.model.file.FileUploadState
import io.github.taetae98coding.diary.core.model.file.FileUri
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.file.exception.FileNotSelectedException
import io.github.taetae98coding.diary.domain.file.exception.FileTitleBlankException
import io.github.taetae98coding.diary.domain.file.exception.FileTooLargeException
import io.github.taetae98coding.diary.domain.file.usecase.GetFileUploadEventUseCase
import io.github.taetae98coding.diary.domain.file.usecase.GetFileUploadStateUseCase
import io.github.taetae98coding.diary.domain.file.usecase.ReadFileUploadSourceUseCase
import io.github.taetae98coding.diary.domain.file.usecase.RequestFileUploadUseCase
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@AssistedInject
internal class FileAddViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val readFileUploadSourceUseCase: ReadFileUploadSourceUseCase,
    private val requestFileUploadUseCase: RequestFileUploadUseCase,
    getFileUploadStateUseCase: GetFileUploadStateUseCase,
    getFileUploadEventUseCase: GetFileUploadEventUseCase,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(FileAddViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): FileAddViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): FileAddViewModel
    }

    private val savedSelectedFile = savedStateHandle.getMutableStateFlow(key = KEY_SELECTED_FILE, initialValue = emptyList<String>())
    private val selectedFile = savedSelectedFile.map { value -> value.toFileUploadSource() }
    private val isRequesting = MutableStateFlow(false)

    val uiState: StateFlow<FileAddUiState> =
        combine(
            selectedFile,
            getFileUploadStateUseCase().map { result -> result.getOrNull() is FileUploadState.Uploading },
            isRequesting,
        ) { selectedFile, isUploading, isRequesting ->
            FileAddUiState(selectedFile = selectedFile, isUploading = isUploading || isRequesting)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileUiSubscribed,
            initialValue = FileAddUiState(selectedFile = savedSelectedFile.value.toFileUploadSource()),
        )

    private val _effect = Channel<FileAddEffect>(Channel.BUFFERED)

    val effect: Flow<FileAddEffect> =
        merge(
            _effect.receiveAsFlow(),
            getFileUploadEventUseCase().mapNotNull { result -> result.getOrNull()?.toEffect() },
        )

    private val inProgressSelectUriSet = mutableSetOf<FileUri>()

    fun select(uri: FileUri) {
        if (!inProgressSelectUriSet.add(uri)) return

        viewModelScope.launch {
            try {
                readFileUploadSourceUseCase(parameter = uri)
                    .onSuccess { source -> savedSelectedFile.value = source.toSavedValue() }
                    .onFailure { throwable ->
                        _effect.send(if (throwable is FileTooLargeException) FileAddEffect.FileTooLarge else FileAddEffect.FileUnreadable)
                    }
            } finally {
                inProgressSelectUriSet.remove(uri)
            }
        }
    }

    fun upload(
        title: String,
        description: String,
    ) {
        if (uiState.value.isUploading) return

        isRequesting.value = true
        viewModelScope.launch {
            try {
                requestFileUploadUseCase(
                    parameter =
                        RequestFileUploadUseCase.Parameter(
                            uri = savedSelectedFile.value.toFileUploadSource()?.uri,
                            title = title,
                            description = description,
                        ),
                ).onSuccess {
                    savedSelectedFile.value = emptyList()
                    _effect.send(FileAddEffect.UploadStarted)
                }.onFailure { throwable -> _effect.send(throwable.toUploadFailureEffect()) }
            } finally {
                isRequesting.value = false
            }
        }
    }

    fun clearSelectedFile() {
        savedSelectedFile.value = emptyList()
    }

    private fun Throwable.toUploadFailureEffect(): FileAddEffect =
        when (this) {
            is FileTitleBlankException -> FileAddEffect.TitleBlank
            is FileNotSelectedException -> FileAddEffect.FileNotSelected
            else -> FileAddEffect.UploadFailed
        }

    private fun FileUploadEvent.toEffect(): FileAddEffect =
        when (this) {
            is FileUploadEvent.Succeeded -> FileAddEffect.UploadSucceeded
            is FileUploadEvent.TooLarge -> FileAddEffect.FileTooLarge
            is FileUploadEvent.Failed -> FileAddEffect.UploadFailed
        }
}

private const val KEY_SELECTED_FILE: String = "selectedFile"

// SavedStateHandle은 플랫폼마다 담을 수 있는 타입이 정해져 있으므로 고른 파일을 글자 목록으로 바꿔 둔다. 빈 목록은 고른 파일이 없다는 뜻이다.
private fun FileUploadSource.toSavedValue(): List<String> = listOf(uri.value, name, mimeType, size.toString())

private fun List<String>.toFileUploadSource(): FileUploadSource? {
    val (uri, name, mimeType, size) = takeIf { value -> value.size == SAVED_VALUE_SIZE } ?: return null

    return size.toLongOrNull()?.let { savedSize ->
        FileUploadSource(
            uri = FileUri(value = uri),
            name = name,
            mimeType = mimeType,
            size = savedSize,
        )
    }
}

private const val SAVED_VALUE_SIZE: Int = 4
