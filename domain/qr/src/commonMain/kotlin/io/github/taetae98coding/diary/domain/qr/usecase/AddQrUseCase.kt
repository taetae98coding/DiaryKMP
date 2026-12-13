package io.github.taetae98coding.diary.domain.qr.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.qr.Qr
import io.github.taetae98coding.diary.core.model.qr.QrDetail
import io.github.taetae98coding.diary.core.model.qr.trimmed
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.account.usecase.requireAccount
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.domain.qr.exception.QrTitleBlankException
import io.github.taetae98coding.diary.domain.qr.exception.QrValueEmptyException
import io.github.taetae98coding.diary.domain.qr.exception.QrValueTooLongException
import io.github.taetae98coding.diary.domain.qr.fitsInQrCode
import io.github.taetae98coding.diary.domain.qr.repository.AccountQrRepository
import io.github.taetae98coding.diary.domain.sync.SyncTrigger
import io.github.taetae98coding.diary.domain.sync.usecase.RequestSyncUseCase
import kotlin.time.Clock
import kotlin.uuid.Uuid

@Inject
public class AddQrUseCase internal constructor(
    private val getAccountUseCase: GetAccountUseCase,
    private val requestSyncUseCase: RequestSyncUseCase,
    private val accountQrRepository: AccountQrRepository,
    private val clock: Clock,
) : UseCase<AddQrUseCase.Parameter, Uuid>() {
    override suspend fun execute(parameter: Parameter): Uuid {
        val detail = parameter.detail.trimmed()
        detail.validate()

        val account = getAccountUseCase.requireAccount()
        val now = clock.now()
        val qr =
            Qr(
                id = Uuid.random(),
                detail = detail,
                isDeleted = false,
                updatedAt = now,
                createdAt = now,
            )

        accountQrRepository.upsert(
            account = account,
            qr = qr,
            tagIdSet = parameter.tagIdSet,
        )

        requestSyncUseCase(parameter = SyncTrigger.DATA_CHANGED)

        return qr.id
    }

    private fun QrDetail.validate() {
        val exception =
            when {
                title.isBlank() -> QrTitleBlankException()
                value.isEmpty() -> QrValueEmptyException()
                !value.fitsInQrCode() -> QrValueTooLongException()
                else -> null
            }

        if (exception != null) throw exception
    }

    public data class Parameter(
        val detail: QrDetail,
        val tagIdSet: Set<Uuid>,
    )
}
