package io.github.taetae98coding.diary.domain.checklist.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.checklist.ChecklistDetail
import io.github.taetae98coding.diary.core.model.checklist.trimmed
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.account.usecase.requireAccount
import io.github.taetae98coding.diary.domain.checklist.repository.AccountChecklistRepository
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.domain.sync.SyncTrigger
import io.github.taetae98coding.diary.domain.sync.usecase.RequestSyncUseCase
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.uuid.Uuid

@Inject
public class UpdateChecklistUseCase internal constructor(
    private val getAccountUseCase: GetAccountUseCase,
    private val requestSyncUseCase: RequestSyncUseCase,
    private val accountChecklistRepository: AccountChecklistRepository,
    private val clock: Clock,
) : UseCase<UpdateChecklistUseCase.Parameter, Int>() {
    override suspend fun execute(parameter: Parameter): Int {
        val account = getAccountUseCase.requireAccount()
        val detail = parameter.detail.withStoredTitleForBlank(account = account, id = parameter.id).trimmed()

        val updatedCount =
            accountChecklistRepository.updateDetail(
                account = account,
                checklistId = parameter.id,
                detail = detail,
                updatedAt = clock.now(),
            )

        requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED)

        return updatedCount
    }

    private suspend fun ChecklistDetail.withStoredTitleForBlank(
        account: Account,
        id: Uuid,
    ): ChecklistDetail {
        if (title.isNotBlank()) return this

        val stored =
            accountChecklistRepository
                .find(account = account, checklistId = id)
                .first()
                ?.detail

        return copy(title = stored?.title.orEmpty())
    }

    public data class Parameter(
        val id: Uuid,
        val detail: ChecklistDetail,
    )
}
