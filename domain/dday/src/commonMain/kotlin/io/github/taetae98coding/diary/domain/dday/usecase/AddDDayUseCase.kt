package io.github.taetae98coding.diary.domain.dday.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.dday.DDay
import io.github.taetae98coding.diary.core.model.dday.trimmed
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.account.usecase.requireAccount
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.domain.dday.DDayInput
import io.github.taetae98coding.diary.domain.dday.exception.DDayTitleBlankException
import io.github.taetae98coding.diary.domain.dday.repository.AccountDDayRepository
import io.github.taetae98coding.diary.domain.dday.toDetail
import io.github.taetae98coding.diary.domain.sync.SyncTrigger
import io.github.taetae98coding.diary.domain.sync.usecase.RequestSyncUseCase
import kotlin.time.Clock
import kotlin.uuid.Uuid

@Inject
public class AddDDayUseCase internal constructor(
    private val getAccountUseCase: GetAccountUseCase,
    private val requestSyncUseCase: RequestSyncUseCase,
    private val accountDDayRepository: AccountDDayRepository,
    private val clock: Clock,
) : UseCase<AddDDayUseCase.Parameter, Uuid>() {
    override suspend fun execute(parameter: Parameter): Uuid {
        if (parameter.input.title.isBlank()) throw DDayTitleBlankException()

        val detail = parameter.input.toDetail().trimmed()
        val account = getAccountUseCase.requireAccount()
        val now = clock.now()
        val tagIdSet = parameter.tagIdSet + setOfNotNull(parameter.primaryTagId)
        val dday =
            DDay(
                id = Uuid.random(),
                detail = detail,
                primaryTagId = parameter.primaryTagId,
                isDeleted = false,
                updatedAt = now,
                createdAt = now,
            )

        accountDDayRepository.upsert(
            account = account,
            dday = dday,
            tagIdSet = tagIdSet,
        )

        requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED)

        return dday.id
    }

    public data class Parameter(
        val input: DDayInput,
        val tagIdSet: Set<Uuid>,
        val primaryTagId: Uuid? = null,
    )
}
