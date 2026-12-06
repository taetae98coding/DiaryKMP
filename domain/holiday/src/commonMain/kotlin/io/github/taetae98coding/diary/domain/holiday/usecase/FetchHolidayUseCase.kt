package io.github.taetae98coding.diary.domain.holiday.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.holiday.Holiday
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.domain.holiday.repository.HolidayRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

@Inject
public class FetchHolidayUseCase internal constructor(
    private val getHolidayCountrySettingUseCase: GetHolidayCountrySettingUseCase,
    private val holidayRepository: HolidayRepository,
) : UseCase<Int, List<Holiday>>() {
    override suspend fun execute(parameter: Int): List<Holiday> {
        val countrySet = getHolidayCountrySettingUseCase.countrySetFlow().first()

        // 한 국가가 실패해도 나머지 국가를 끝까지 받은 뒤 첫 실패를 전달한다.
        val resultList =
            coroutineScope {
                countrySet
                    .map { country -> async { fetchCatching { holidayRepository.fetch(country = country, year = parameter) } } }
                    .awaitAll()
            }

        // coroutineScope 안에서 다시 던지면 코루틴의 스택 추적 복구가 예외를 복제하므로, 받은 예외를 그대로 전하도록 scope 밖에서 던진다.
        return resultList.flatMap { result -> result.getOrThrow() }
    }
}

private suspend fun fetchCatching(block: suspend () -> List<Holiday>): Result<List<Holiday>> =
    try {
        Result.success(block())
    } catch (exception: CancellationException) {
        throw exception
    } catch (throwable: Throwable) {
        Result.failure(throwable)
    }
