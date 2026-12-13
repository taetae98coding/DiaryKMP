package io.github.taetae98coding.diary.feature.file.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.file.DiaryFile
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.file.downloadedFile
import io.github.taetae98coding.diary.core.testing.file.nonBlankDiaryFile
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.file.exception.FileNameBlankException
import io.github.taetae98coding.diary.domain.file.exception.FileTitleBlankException
import io.github.taetae98coding.diary.domain.file.usecase.DeleteDownloadedFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.DownloadFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.FetchFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.SaveDownloadedFileUseCase
import io.github.taetae98coding.diary.domain.file.usecase.UpdateFileUseCase
import io.github.taetae98coding.diary.feature.file.ui.saver.FileSaveResult
import io.github.taetae98coding.diary.feature.file.ui.saver.FileSaver
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow

internal const val DOWNLOAD_DESCRIPTION = "다운로드"
internal const val UPDATE_DESCRIPTION = "파일 수정"
internal const val NAVIGATE_UP = "뒤로가기"
internal const val LOADING_DESCRIPTION = "파일 불러오는 중"
internal const val LOAD_FAILED = "파일을 불러오지 못했습니다"
internal const val RETRY = "다시 시도"
internal const val TITLE_BLANK = "제목을 입력해 주세요."
internal const val NAME_BLANK = "파일 이름을 입력해 주세요."
internal const val NAME_TOO_LONG = "파일 이름은 255자까지 입력할 수 있습니다."
internal const val UPDATE_SUCCEEDED = "파일이 수정되었습니다."
internal const val UPDATE_FAILED = "파일을 수정하지 못했습니다."
internal const val DOWNLOAD_SUCCEEDED = "파일을 저장했습니다."
internal const val SAVE_LOCATION_FAILED = "고른 곳에 파일을 저장하지 못했습니다."
internal const val FAILURE_MESSAGE = "failure"
internal const val PREVIEW_TAB_DESCRIPTION = "미리보기"
internal const val DOWNLOAD_FAILED = "파일을 내려받지 못했습니다."

private const val TITLE_INPUT_INDEX = 0
private const val DESCRIPTION_INPUT_INDEX = 1
private const val NAME_INPUT_INDEX = 2

// 서버, 저장 창, 고른 곳에 쓰기의 응답은 mock이 돌려주는 값으로 제어한다. 수정 성립 조건의 판단은 domain이 소유하므로 여기서는 그 결과만 흉내 낸다.
internal class FileDetailMocks(
    file: DiaryFile = Arb.nonBlankDiaryFile().next(),
) {
    var file: DiaryFile = file
        private set

    val accountFlow = MutableStateFlow<Result<Account>>(Result.success(Arb.accountUser().next()))
    val updateList = mutableListOf<UpdateFileUseCase.Parameter>()
    val downloadList = mutableListOf<DiaryFile>()
    val saveRequestList = mutableListOf<DownloadedFile>()
    val deletedList = mutableListOf<DownloadedFile>()

    var fetchAnswer: suspend () -> Result<DiaryFile> = { Result.success(this.file) }
    var updateAnswer: suspend (UpdateFileUseCase.Parameter) -> Result<DiaryFile> = { parameter ->
        when {
            accountFlow.value.isFailure -> Result.failure(IllegalStateException("account"))
            parameter.detail.title.isBlank() -> Result.failure(FileTitleBlankException())
            parameter.detail.name.isBlank() -> Result.failure(FileNameBlankException())
            else -> Result.success(this.file.copy(name = parameter.detail.name, title = parameter.detail.title, description = parameter.detail.description))
        }
    }
    var downloadAnswer: suspend (DiaryFile) -> Result<DownloadedFile> = { target ->
        if (accountFlow.value.isFailure) Result.failure(IllegalStateException("account")) else Result.success(Arb.downloadedFile().next().copy(name = target.name))
    }
    var saverAnswer: (DownloadedFile) -> FileSaveResult? = { file -> FileSaveResult.Picked(file = file, destination = Arb.alphanumericString(prefix = "destination-").next()) }
    var saveAnswer: suspend (SaveDownloadedFileUseCase.Parameter) -> Result<Unit> = { Result.success(Unit) }

    val fetchUseCase: FetchFileUseCase =
        mockk<FetchFileUseCase>().also { useCase ->
            coEvery { useCase(parameter = any()) } coAnswers { fetchAnswer() }
        }

    val updateUseCase: UpdateFileUseCase =
        mockk<UpdateFileUseCase>().also { useCase ->
            coEvery { useCase(parameter = any()) } coAnswers {
                val parameter = firstArg<UpdateFileUseCase.Parameter>()

                updateList += parameter
                updateAnswer(parameter)
            }
        }

    val downloadUseCase: DownloadFileUseCase =
        mockk<DownloadFileUseCase>().also { useCase ->
            coEvery { useCase(parameter = any()) } coAnswers {
                val target = firstArg<DiaryFile>()

                downloadList += target
                downloadAnswer(target)
            }
        }

    val saveUseCase: SaveDownloadedFileUseCase =
        mockk<SaveDownloadedFileUseCase>().also { useCase ->
            coEvery { useCase(parameter = any()) } coAnswers { saveAnswer(firstArg()) }
        }

    val deleteUseCase: DeleteDownloadedFileUseCase =
        mockk<DeleteDownloadedFileUseCase>().also { useCase ->
            coEvery { useCase(parameter = any()) } coAnswers {
                deletedList += firstArg<DownloadedFile>()
                Result.success(Unit)
            }
        }

    fun viewModel(): FileDetailViewModel =
        FileDetailViewModel(
            id = file.id,
            fetchFileUseCase = fetchUseCase,
            updateFileUseCase = updateUseCase,
            downloadFileUseCase = downloadUseCase,
            saveDownloadedFileUseCase = saveUseCase,
            deleteDownloadedFileUseCase = deleteUseCase,
        )

    // 운영체제의 저장 창 대신 saverAnswer가 정한 사용자의 선택을 곧바로 돌려준다. null이면 저장 창이 열린 채 사용자가 아직 고르지 않은 것으로 보고 아무것도 돌려주지 않는다.
    fun fileSaver(onResult: (FileSaveResult) -> Unit): FileSaver =
        mockk<FileSaver>().also { saver ->
            every { saver.save(file = any()) } answers {
                val file = firstArg<DownloadedFile>()

                saveRequestList += file
                val result = saverAnswer(file)
                if (result != null) onResult(result)
            }
        }

    fun accountViewModel(): FileDetailAccountViewModel {
        val getAccountUseCase = mockk<GetAccountUseCase>()
        every { getAccountUseCase() } returns accountFlow

        return FileDetailAccountViewModel(getAccountUseCase = getAccountUseCase)
    }

    fun changeSavedFile(file: DiaryFile) {
        this.file = file
    }
}

internal class FileDetailTestScreen(
    val mocks: FileDetailMocks = FileDetailMocks(),
    val viewModel: FileDetailViewModel = mocks.viewModel(),
    private val accountViewModel: FileDetailAccountViewModel = mocks.accountViewModel(),
) {
    var navigateUpCount: Int = 0
        private set

    @Composable
    fun Content() {
        DiaryTheme {
            FileDetailScreen(
                navigateUp = { navigateUpCount += 1 },
                componentVisibleProvider = { FileDetailScaffoldComponentVisible() },
                fileSaver = remember(viewModel) { mocks.fileSaver(onResult = viewModel::onSaveResult) },
                detailViewModel = viewModel,
                accountViewModel = accountViewModel,
            )
        }
    }
}

internal fun ComposeContentTestRule.titleInput(): SemanticsNodeInteraction = onAllNodes(hasSetTextAction())[TITLE_INPUT_INDEX]

internal fun ComposeContentTestRule.descriptionInput(): SemanticsNodeInteraction = onAllNodes(hasSetTextAction())[DESCRIPTION_INPUT_INDEX]

internal fun ComposeContentTestRule.nameInput(): SemanticsNodeInteraction = onAllNodes(hasSetTextAction())[NAME_INPUT_INDEX]

internal fun ComposeContentTestRule.clickUpdate() {
    onNodeWithContentDescription(UPDATE_DESCRIPTION).performClick()
    waitForIdle()
}

internal fun ComposeContentTestRule.clickDownload() {
    onNodeWithContentDescription(DOWNLOAD_DESCRIPTION).performClick()
    waitForIdle()
}

internal fun ComposeContentTestRule.progressIn(contentDescription: String): SemanticsNodeInteraction =
    onNode(
        hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate).and(hasAnyAncestor(hasContentDescription(contentDescription))),
        useUnmergedTree = true,
    )

internal fun ComposeContentTestRule.textCount(text: String): Int = onAllNodesWithText(text).fetchSemanticsNodes().size
