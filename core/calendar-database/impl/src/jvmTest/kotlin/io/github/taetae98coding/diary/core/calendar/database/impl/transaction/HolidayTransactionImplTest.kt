package io.github.taetae98coding.diary.core.calendar.database.impl.transaction

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.calendar.database.api.datasource.HolidayLocalDataSource
import io.github.taetae98coding.diary.core.calendar.database.api.entity.HolidayCountryLocalEntity
import io.github.taetae98coding.diary.core.calendar.database.api.entity.HolidayLocalEntity
import io.github.taetae98coding.diary.core.calendar.database.api.transaction.HolidayTransaction
import io.github.taetae98coding.diary.core.calendar.database.impl.CalendarDatabase
import io.github.taetae98coding.diary.core.calendar.database.impl.datasource.HolidayLocalDataSourceImpl
import io.github.taetae98coding.diary.core.data.testing.holiday.holidayLocalEntity
import io.github.taetae98coding.diary.library.fixture.kotlinxLocalDate
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.every
import io.mockk.spyk
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

class HolidayTransactionImplTest :
    FunSpec({
        lateinit var database: CalendarDatabase
        lateinit var dataSource: HolidayLocalDataSource
        lateinit var transaction: HolidayTransaction

        beforeTest {
            database =
                Room
                    .inMemoryDatabaseBuilder<CalendarDatabase>()
                    .setDriver(BundledSQLiteDriver())
                    .build()
            dataSource = HolidayLocalDataSourceImpl(database = database)
            transaction = HolidayTransactionImpl(database = database)
        }

        afterTest {
            database.close()
        }

        test("TC-8ddc64c1-911d-4dd2-92e5-dbdbb2d63c43 저장 시 해당 연도의 기존 목록 전체를 교체한다") {
            val previousHolidayList = listOf(holiday(), holiday())
            val replacementHolidayList = listOf(holiday())
            transaction.upsert(country = KOREA, year = YEAR, holidayList = previousHolidayList)

            transaction.upsert(country = KOREA, year = YEAR, holidayList = replacementHolidayList)

            dataSource.get(countrySet = setOf(KOREA), year = YEAR).first() shouldBe replacementHolidayList
        }

        test("TC-dcf8725d-a87b-4f29-b2b6-a5f403e1fe32 교체하는 동안 일부만 바뀐 공휴일이 보이지 않는다") {
            val start = Arb.kotlinxLocalDate().next()
            val keptStart = start.plus(Arb.int(1..10).next(), DateTimeUnit.DAY)
            val previousHolidayList = listOf(holiday(start = start), holiday(start = keptStart))
            val replacementHolidayList = listOf(holiday(start = keptStart), holiday(start = keptStart.plus(Arb.int(1..10).next(), DateTimeUnit.DAY)))
            transaction.upsert(country = KOREA, year = YEAR, holidayList = previousHolidayList)

            dataSource.get(countrySet = setOf(KOREA), year = YEAR).test {
                awaitItem() shouldBe previousHolidayList

                transaction.upsert(country = KOREA, year = YEAR, holidayList = replacementHolidayList)

                awaitItem() shouldBe replacementHolidayList
                expectNoEvents()
            }
        }

        test("TC-f7a9f8b2-4608-4967-a5a3-7140b4e722b5 빈 목록 저장 시 해당 연도의 기존 목록을 제거한다") {
            transaction.upsert(country = KOREA, year = YEAR, holidayList = listOf(holiday()))

            transaction.upsert(country = KOREA, year = YEAR, holidayList = emptyList())

            dataSource.get(countrySet = setOf(KOREA), year = YEAR).first().shouldBeEmpty()
        }

        test("TC-467b53cd-e360-451a-a4c4-c55672718f25 한 연도를 교체해도 다른 연도의 목록은 유지한다") {
            val otherHolidayList = listOf(holiday(year = OTHER_YEAR))
            transaction.upsert(country = KOREA, year = YEAR, holidayList = listOf(holiday()))
            transaction.upsert(country = KOREA, year = OTHER_YEAR, holidayList = otherHolidayList)

            transaction.upsert(country = KOREA, year = YEAR, holidayList = listOf(holiday()))

            dataSource.get(countrySet = setOf(KOREA), year = OTHER_YEAR).first() shouldBe otherHolidayList
        }
        test("TC-b2a60b71-739c-4640-9bc4-bc3e6a839c4b 한 국가·연도를 교체해도 같은 연도의 다른 국가 목록은 유지한다") {
            val unitedStatesHolidayList = listOf(holiday(country = UNITED_STATES))
            val replacementHolidayList = listOf(holiday(country = KOREA))
            transaction.upsert(country = KOREA, year = YEAR, holidayList = listOf(holiday(country = KOREA)))
            transaction.upsert(country = UNITED_STATES, year = YEAR, holidayList = unitedStatesHolidayList)

            transaction.upsert(country = KOREA, year = YEAR, holidayList = replacementHolidayList)

            dataSource.get(countrySet = setOf(KOREA), year = YEAR).first() shouldBe replacementHolidayList
            dataSource.get(countrySet = setOf(UNITED_STATES), year = YEAR).first() shouldBe unitedStatesHolidayList
        }

        test("한 국가에 빈 목록을 저장해도 같은 연도의 다른 국가 목록은 유지한다") {
            val unitedStatesHolidayList = listOf(holiday(country = UNITED_STATES))
            transaction.upsert(country = KOREA, year = YEAR, holidayList = listOf(holiday(country = KOREA)))
            transaction.upsert(country = UNITED_STATES, year = YEAR, holidayList = unitedStatesHolidayList)

            transaction.upsert(country = KOREA, year = YEAR, holidayList = emptyList())

            dataSource.get(countrySet = setOf(KOREA, UNITED_STATES), year = YEAR).first() shouldBe unitedStatesHolidayList
        }

        test("TC-f147850b-dc4c-401a-af7d-0f49f0062be8 교체가 끝까지 완료되지 못하면 그 국가·연도의 기존 공휴일을 유지한다") {
            val previousHolidayList = listOf(holiday(start = LocalDate(2026, 1, 1)), holiday(start = LocalDate(2026, 1, 2)))
            transaction.upsert(country = KOREA, year = YEAR, holidayList = previousHolidayList)
            val throwable = IllegalStateException(Arb.string().next())
            val failingDatabase = spyk(database)
            // 기존 목록을 지운 뒤 새 목록을 저장하려는 순간 쓰기가 실패하도록 한다.
            every { failingDatabase.holidayDao() } returns database.holidayDao() andThenThrows throwable
            val failingTransaction = HolidayTransactionImpl(database = failingDatabase)

            shouldThrow<IllegalStateException> {
                failingTransaction.upsert(country = KOREA, year = YEAR, holidayList = listOf(holiday()))
            }.message shouldBe throwable.message

            dataSource.get(countrySet = setOf(KOREA), year = YEAR).first() shouldBe previousHolidayList
        }
    }) {
    public companion object {
        private const val YEAR = 2026
        private const val OTHER_YEAR = 2027

        private val KOREA = HolidayCountryLocalEntity.KOREA
        private val UNITED_STATES = HolidayCountryLocalEntity.UNITED_STATES

        private fun holiday(
            country: HolidayCountryLocalEntity = KOREA,
            year: Int = YEAR,
            name: String = Arb.string().next(),
            isHoliday: Boolean = Arb.boolean().next(),
            start: LocalDate = LocalDate(2026, 1, 1),
            endInclusive: LocalDate = start,
        ): HolidayLocalEntity =
            Arb.holidayLocalEntity().next().copy(
                country = country,
                year = year,
                name = name,
                isHoliday = isHoliday,
                start = start,
                endInclusive = endInclusive,
            )
    }
}
