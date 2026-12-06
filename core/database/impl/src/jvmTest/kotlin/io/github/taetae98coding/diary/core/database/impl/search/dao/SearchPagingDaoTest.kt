package io.github.taetae98coding.diary.core.database.impl.search.dao

import androidx.paging.PagingSource
import androidx.room3.Room
import androidx.room3.withWriteTransaction
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.taetae98coding.diary.core.data.testing.dday.ddayDetailLocalEntity
import io.github.taetae98coding.diary.core.data.testing.dday.ddayLocalEntity
import io.github.taetae98coding.diary.core.data.testing.memo.memoDetailLocalEntity
import io.github.taetae98coding.diary.core.data.testing.memo.memoLocalEntity
import io.github.taetae98coding.diary.core.data.testing.memotag.memoTagLocalEntity
import io.github.taetae98coding.diary.core.data.testing.place.placeDetailLocalEntity
import io.github.taetae98coding.diary.core.data.testing.place.placeLocalEntity
import io.github.taetae98coding.diary.core.data.testing.routine.localRoutine
import io.github.taetae98coding.diary.core.data.testing.tag.tagDetailLocalEntity
import io.github.taetae98coding.diary.core.data.testing.tag.tagLocalEntity
import io.github.taetae98coding.diary.core.data.testing.web.webLocalEntity
import io.github.taetae98coding.diary.core.database.api.dday.entity.DDayLocalEntity
import io.github.taetae98coding.diary.core.database.api.list.entity.ListSortLocalEntity
import io.github.taetae98coding.diary.core.database.api.memo.entity.MemoDetailLocalEntity
import io.github.taetae98coding.diary.core.database.api.memo.entity.MemoLocalEntity
import io.github.taetae98coding.diary.core.database.api.memofilter.entity.MemoExistenceFilterLocalEntity
import io.github.taetae98coding.diary.core.database.api.memotag.entity.MemoTagLocalEntity
import io.github.taetae98coding.diary.core.database.api.place.entity.PlaceDetailLocalEntity
import io.github.taetae98coding.diary.core.database.api.place.entity.PlaceLocalEntity
import io.github.taetae98coding.diary.core.database.api.routine.entity.RoutineLocalEntity
import io.github.taetae98coding.diary.core.database.api.routine.entity.RoutineSummaryLocalEntity
import io.github.taetae98coding.diary.core.database.api.routinefilter.entity.RoutineViewScopeLocalEntity
import io.github.taetae98coding.diary.core.database.api.tag.entity.TagDetailLocalEntity
import io.github.taetae98coding.diary.core.database.api.tag.entity.TagLocalEntity
import io.github.taetae98coding.diary.core.database.api.web.entity.WebDetailLocalEntity
import io.github.taetae98coding.diary.core.database.api.web.entity.WebHeaderLocalEntity
import io.github.taetae98coding.diary.core.database.api.web.entity.WebLocalEntity
import io.github.taetae98coding.diary.core.database.impl.DiaryDatabase
import io.github.taetae98coding.diary.core.database.impl.dday.entity.AccountDDayLocalEntity
import io.github.taetae98coding.diary.core.database.impl.ddayfilter.entity.DDayFilterTagLocalEntity
import io.github.taetae98coding.diary.core.database.impl.memo.entity.AccountMemoLocalEntity
import io.github.taetae98coding.diary.core.database.impl.memofilter.entity.MemoFilterTagLocalEntity
import io.github.taetae98coding.diary.core.database.impl.memotag.entity.AccountMemoTagLocalEntity
import io.github.taetae98coding.diary.core.database.impl.place.entity.AccountPlaceLocalEntity
import io.github.taetae98coding.diary.core.database.impl.routine.insertRoutine
import io.github.taetae98coding.diary.core.database.impl.routine.routineCurrentCycleOf
import io.github.taetae98coding.diary.core.database.impl.routinefilter.entity.RoutineFilterLocalEntity
import io.github.taetae98coding.diary.core.database.impl.routinefilter.entity.RoutineFilterTagLocalEntity
import io.github.taetae98coding.diary.core.database.impl.search.datasource.SearchRoutineLocalDataSourceImpl
import io.github.taetae98coding.diary.core.database.impl.tag.entity.AccountTagLocalEntity
import io.github.taetae98coding.diary.core.database.impl.web.entity.AccountWebLocalEntity
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.uuid.Uuid

class SearchPagingDaoTest :
    FunSpec({
        lateinit var database: DiaryDatabase

        beforeTest {
            database =
                Room
                    .inMemoryDatabaseBuilder<DiaryDatabase>()
                    .setDriver(BundledSQLiteDriver())
                    .build()
        }

        afterTest {
            database.close()
        }

        suspend fun insertMemo(
            accountId: Uuid,
            vararg memoList: MemoLocalEntity,
        ) {
            database.withWriteTransaction {
                database.memoDao().upsert(memoList.toList())
                database.accountMemoDao().upsert(
                    memoList.map { memo ->
                        AccountMemoLocalEntity(
                            accountId = accountId,
                            memoId = memo.id,
                            isDirty = true,
                        )
                    },
                )
            }
        }

        suspend fun insertTag(
            accountId: Uuid,
            vararg tagList: TagLocalEntity,
        ) {
            database.withWriteTransaction {
                database.tagDao().upsert(tagList.toList())
                database.accountTagDao().upsert(
                    tagList.map { tag ->
                        AccountTagLocalEntity(
                            accountId = accountId,
                            tagId = tag.id,
                            isDirty = true,
                        )
                    },
                )
            }
        }

        suspend fun insertPlace(
            accountId: Uuid,
            vararg placeList: PlaceLocalEntity,
        ) {
            database.withWriteTransaction {
                database.placeDao().upsert(placeList.toList())
                database.accountPlaceDao().upsert(
                    placeList.map { place ->
                        AccountPlaceLocalEntity(
                            accountId = accountId,
                            placeId = place.id,
                            isDirty = true,
                        )
                    },
                )
            }
        }

        suspend fun insertWeb(
            accountId: Uuid,
            vararg webList: WebLocalEntity,
        ) {
            database.withWriteTransaction {
                database.webDao().upsert(webList.toList())
                database.accountWebDao().upsert(
                    webList.map { web ->
                        AccountWebLocalEntity(
                            accountId = accountId,
                            webId = web.id,
                            isDirty = true,
                        )
                    },
                )
            }
        }

        suspend fun insertDDay(
            accountId: Uuid,
            vararg ddayList: DDayLocalEntity,
        ) {
            database.withWriteTransaction {
                database.ddayDao().upsert(ddayList.toList())
                database.accountDDayDao().upsert(
                    ddayList.map { dday ->
                        AccountDDayLocalEntity(
                            accountId = accountId,
                            ddayId = dday.id,
                            isDirty = true,
                        )
                    },
                )
            }
        }

        suspend fun insertMemoTag(
            accountId: Uuid,
            memoTag: MemoTagLocalEntity,
        ) {
            database.withWriteTransaction {
                database.memoTagDao().upsert(listOf(memoTag))
                database.accountMemoTagDao().upsert(
                    AccountMemoTagLocalEntity(
                        accountId = accountId,
                        memoId = memoTag.memoId,
                        tagId = memoTag.tagId,
                        isDirty = true,
                    ),
                )
            }
        }

        suspend fun memoIdList(
            accountId: Uuid,
            query: String = QUERY,
        ): List<Uuid> =
            database
                .searchMemoDao()
                .page(accountId = accountId, query = query, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadMemoPage()
                .data
                .map { memo -> memo.id }

        suspend fun tagIdList(
            accountId: Uuid,
            query: String = QUERY,
        ): List<Uuid> =
            database
                .searchTagDao()
                .page(accountId = accountId, query = query, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadTagPage()
                .data
                .map { tag -> tag.id }

        suspend fun placeIdList(
            accountId: Uuid,
            query: String = QUERY,
        ): List<Uuid> =
            database
                .searchPlaceDao()
                .page(accountId = accountId, query = query, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadPlacePage()
                .data
                .map { place -> place.id }

        suspend fun webIdList(
            accountId: Uuid,
            query: String = QUERY,
        ): List<Uuid> =
            database
                .searchWebDao()
                .page(accountId = accountId, query = query, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadWebPage()
                .data
                .map { web -> web.id }

        suspend fun ddayIdList(
            accountId: Uuid,
            query: String = QUERY,
        ): List<Uuid> =
            database
                .searchDDayDao()
                .page(accountId = accountId, query = query, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadDDayPage()
                .data
                .map { dday -> dday.id }

        suspend fun routinePagingSource(accountId: Uuid): PagingSource<Int, RoutineSummaryLocalEntity> = SearchRoutineLocalDataSourceImpl(database = database).page(accountId = accountId, query = QUERY, currentCycle = routineCurrentCycleOf(today = ROUTINE_TODAY))

        suspend fun routineIdList(accountId: Uuid): List<Uuid> =
            routinePagingSource(accountId = accountId)
                .load(PagingSource.LoadParams.Refresh(key = null, loadSize = 100, placeholdersEnabled = false))
                .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, RoutineSummaryLocalEntity>>()
                .data
                .map { summary -> summary.routine.id }

        test("TC-cd483a5b-ad04-4c6c-bedb-ea734aa93d42 루틴은 제목과 설명 중 하나가 질의를 포함하면 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val titleMatched = routine(title = "$QUERY 준비")
            val descriptionMatched = routine(description = "$QUERY 전에")
            val unmatched = routine()
            database.insertRoutine(accountId, titleMatched, descriptionMatched, unmatched)

            routineIdList(accountId) shouldContainExactlyInAnyOrder listOf(titleMatched.id, descriptionMatched.id)
        }

        test("TC-cd483a5b-ad04-4c6c-bedb-ea734aa93d42 메모는 제목과 설명 중 하나가 질의를 포함하면 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val titleMatched = memo(title = "$QUERY 계획")
            val descriptionMatched = memo(description = "$QUERY 준비물")
            val unmatched = memo()
            insertMemo(accountId, titleMatched, descriptionMatched, unmatched)

            memoIdList(accountId) shouldContainExactlyInAnyOrder listOf(titleMatched.id, descriptionMatched.id)
        }

        test("TC-cd483a5b-ad04-4c6c-bedb-ea734aa93d42 태그는 이모지, 제목, 설명 중 하나가 질의를 포함하면 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val emojiMatched = tag(emoji = QUERY)
            val titleMatched = tag(title = "$QUERY 태그")
            val descriptionMatched = tag(description = "$QUERY 기록")
            val unmatched = tag()
            insertTag(accountId, emojiMatched, titleMatched, descriptionMatched, unmatched)

            tagIdList(accountId) shouldContainExactlyInAnyOrder
                listOf(emojiMatched.id, titleMatched.id, descriptionMatched.id)
        }

        test("TC-cd483a5b-ad04-4c6c-bedb-ea734aa93d42 장소는 제목, 설명, 주소 중 하나가 질의를 포함하면 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val titleMatched = place(title = "$QUERY 숙소")
            val descriptionMatched = place(description = "$QUERY 후보")
            val addressMatched = place(address = "$QUERY 로 12")
            val unmatched = place()
            insertPlace(accountId, titleMatched, descriptionMatched, addressMatched, unmatched)

            placeIdList(accountId) shouldContainExactlyInAnyOrder
                listOf(titleMatched.id, descriptionMatched.id, addressMatched.id)
        }

        test("TC-cd483a5b-ad04-4c6c-bedb-ea734aa93d42 웹 항목은 제목, 설명, URL 중 하나가 질의를 포함하면 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val titleMatched = web(title = "$QUERY 준비")
            val descriptionMatched = web(description = "$QUERY 정보")
            val urlMatched = web(url = "https://example.com/$QUERY")
            val unmatched = web()
            insertWeb(accountId, titleMatched, descriptionMatched, urlMatched, unmatched)

            webIdList(accountId) shouldContainExactlyInAnyOrder
                listOf(titleMatched.id, descriptionMatched.id, urlMatched.id)
        }

        test("TC-cd483a5b-ad04-4c6c-bedb-ea734aa93d42 디데이는 제목과 설명 중 하나가 질의를 포함하면 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val titleMatched = dday(title = "$QUERY 기념일")
            val descriptionMatched = dday(description = "$QUERY 준비")
            val unmatched = dday()
            insertDDay(accountId, titleMatched, descriptionMatched, unmatched)

            ddayIdList(accountId) shouldContainExactlyInAnyOrder listOf(titleMatched.id, descriptionMatched.id)
        }

        test("TC-5aa4a76d-2c8d-4107-b957-ea606797d8fd 웹 항목의 요청 헤더만 질의를 포함하면 결과가 되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val headerMatched =
                web(
                    headerList =
                        listOf(
                            WebHeaderLocalEntity(name = "$QUERY-name", value = "$QUERY-value"),
                        ),
                )
            insertWeb(accountId, headerMatched)

            webIdList(accountId).shouldBeEmpty()
        }

        test("TC-8612b422-528c-4e41-a851-b278b1a8449e 값 전체가 질의와 같지 않아도 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo(title = "여름 $QUERY 계획")
            insertMemo(accountId, memo)

            memoIdList(accountId) shouldBe listOf(memo.id)
        }

        test("TC-48bc994f-728d-4d74-a8bc-6f61c8516199 ASCII 영문자는 대소문자를 구분하지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo(title = "Travel")
            insertMemo(accountId, memo)

            memoIdList(accountId = accountId, query = "travel") shouldBe listOf(memo.id)
        }

        test("TC-b4a06a31-5f7d-417f-a3f1-42efa5a4c66e ASCII 밖의 글자는 대소문자를 맞추지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo(title = "Café")
            insertMemo(accountId, memo)

            memoIdList(accountId = accountId, query = "CAFÉ").shouldBeEmpty()
        }

        test("TC-ea4292ca-1646-4d09-b29a-33653c5e14d9 연결된 태그의 제목만 질의를 포함하면 메모는 결과가 되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val tag = tag(title = "$QUERY 태그")
            insertMemo(accountId, memo)
            insertTag(accountId, tag)
            insertMemoTag(
                accountId = accountId,
                memoTag = memoTag(memoId = memo.id, tagId = tag.id),
            )

            memoIdList(accountId).shouldBeEmpty()
            tagIdList(accountId) shouldBe listOf(tag.id)
        }

        test("TC-51e82cb9-b34f-47f6-8f80-7ec533eaa72e 삭제된 항목은 어느 유형에서도 결과가 되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            insertMemo(accountId, memo(title = QUERY, isDeleted = true))
            insertTag(accountId, tag(title = QUERY, isDeleted = true))
            insertPlace(accountId, place(title = QUERY, isDeleted = true))
            insertWeb(accountId, web(title = QUERY, isDeleted = true))
            insertDDay(accountId, dday(title = QUERY, isDeleted = true))
            database.insertRoutine(accountId, routine(title = QUERY, isDeleted = true))

            memoIdList(accountId).shouldBeEmpty()
            tagIdList(accountId).shouldBeEmpty()
            placeIdList(accountId).shouldBeEmpty()
            webIdList(accountId).shouldBeEmpty()
            ddayIdList(accountId).shouldBeEmpty()
            routineIdList(accountId).shouldBeEmpty()
        }

        test("TC-ab2e0d4c-f761-4de6-b44c-6ed7de86c7f9 완료된 메모와 완료된 태그도 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val finishedMemo = memo(title = QUERY, isFinished = true)
            val finishedTag = tag(title = QUERY, isFinished = true)
            insertMemo(accountId, finishedMemo)
            insertTag(accountId, finishedTag)

            memoIdList(accountId) shouldBe listOf(finishedMemo.id)
            tagIdList(accountId) shouldBe listOf(finishedTag.id)
        }

        test("TC-609e4786-9dfc-48eb-a035-4bf76058601e 다섯 유형의 결과를 제목 오름차순으로 조회한다") {
            val accountId = Arb.kotlinUuid().next()
            val secondMemo = memo(title = "나 $QUERY")
            val firstMemo = memo(title = "가 $QUERY")
            val thirdMemo = memo(title = "다 $QUERY")
            val secondTag = tag(title = "나 $QUERY")
            val firstTag = tag(title = "가 $QUERY")
            val thirdTag = tag(title = "다 $QUERY")
            val secondPlace = place(title = "나 $QUERY")
            val firstPlace = place(title = "가 $QUERY")
            val thirdPlace = place(title = "다 $QUERY")
            val secondWeb = web(title = "나 $QUERY")
            val firstWeb = web(title = "가 $QUERY")
            val thirdWeb = web(title = "다 $QUERY")
            insertMemo(accountId, secondMemo, firstMemo, thirdMemo)
            insertTag(accountId, secondTag, firstTag, thirdTag)
            insertPlace(accountId, secondPlace, firstPlace, thirdPlace)
            val secondDDay = dday(title = "나 $QUERY")
            val firstDDay = dday(title = "가 $QUERY")
            val thirdDDay = dday(title = "다 $QUERY")
            insertWeb(accountId, secondWeb, firstWeb, thirdWeb)
            insertDDay(accountId, secondDDay, firstDDay, thirdDDay)

            ddayIdList(accountId) shouldBe listOf(firstDDay.id, secondDDay.id, thirdDDay.id)
            memoIdList(accountId) shouldBe listOf(firstMemo.id, secondMemo.id, thirdMemo.id)
            tagIdList(accountId) shouldBe listOf(firstTag.id, secondTag.id, thirdTag.id)
            placeIdList(accountId) shouldBe listOf(firstPlace.id, secondPlace.id, thirdPlace.id)
            webIdList(accountId) shouldBe listOf(firstWeb.id, secondWeb.id, thirdWeb.id)
        }

        test("TC-dbb63bc4-ee53-4d78-ac07-f920773ca782 한 유형을 이어서 조회해도 다른 유형의 조회 범위는 바뀌지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memoList = List(ITEM_COUNT) { index -> memo(title = "$QUERY-${index.pad()}") }
            val tagList = List(ITEM_COUNT) { index -> tag(title = "$QUERY-${index.pad()}") }
            insertMemo(accountId, *memoList.toTypedArray())
            insertTag(accountId, *tagList.toTypedArray())

            val memoPagingSource = database.searchMemoDao().page(accountId = accountId, query = QUERY, sort = ListSortLocalEntity.DEFAULT.queryValue)
            val firstMemoPage = memoPagingSource.loadMemoPage(loadSize = PAGE_SIZE)
            firstMemoPage.data.map { memo -> memo.id } shouldBe memoList.take(PAGE_SIZE).map { memo -> memo.id }

            val secondMemoPage = memoPagingSource.loadMemoPage(key = firstMemoPage.nextKey, loadSize = PAGE_SIZE)
            secondMemoPage.data.map { memo -> memo.id } shouldBe
                memoList.drop(PAGE_SIZE).take(PAGE_SIZE).map { memo -> memo.id }

            database
                .searchTagDao()
                .page(accountId = accountId, query = QUERY, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadTagPage(loadSize = PAGE_SIZE)
                .data
                .map { tag -> tag.id } shouldBe tagList.take(PAGE_SIZE).map { tag -> tag.id }
        }

        test("TC-dbb63bc4-ee53-4d78-ac07-f920773ca782 루틴을 이어서 조회해도 다른 유형의 조회 범위는 바뀌지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val routineList = List(ITEM_COUNT) { index -> routine(title = "$QUERY-${index.pad()}") }
            val memoList = List(ITEM_COUNT) { index -> memo(title = "$QUERY-${index.pad()}") }
            database.insertRoutine(accountId, *routineList.toTypedArray())
            insertMemo(accountId, *memoList.toTypedArray())

            val pagingSource = routinePagingSource(accountId = accountId)
            val firstPage =
                pagingSource
                    .load(PagingSource.LoadParams.Refresh(key = null, loadSize = PAGE_SIZE, placeholdersEnabled = false))
                    .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, RoutineSummaryLocalEntity>>()
            firstPage.data.map { summary -> summary.routine.id } shouldBe routineList.take(PAGE_SIZE).map { routine -> routine.id }

            val secondPage =
                pagingSource
                    .load(PagingSource.LoadParams.Append(key = checkNotNull(firstPage.nextKey), loadSize = PAGE_SIZE, placeholdersEnabled = false))
                    .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, RoutineSummaryLocalEntity>>()
            secondPage.data.map { summary -> summary.routine.id } shouldBe routineList.drop(PAGE_SIZE).take(PAGE_SIZE).map { routine -> routine.id }

            database
                .searchMemoDao()
                .page(accountId = accountId, query = QUERY, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadMemoPage(loadSize = PAGE_SIZE)
                .data
                .map { memo -> memo.id } shouldBe memoList.take(PAGE_SIZE).map { memo -> memo.id }
        }

        test("TC-dbb63bc4-ee53-4d78-ac07-f920773ca782 디데이를 이어서 조회해도 다른 유형의 조회 범위는 바뀌지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val ddayList = List(ITEM_COUNT) { index -> dday(title = "$QUERY-${index.pad()}") }
            val memoList = List(ITEM_COUNT) { index -> memo(title = "$QUERY-${index.pad()}") }
            insertDDay(accountId, *ddayList.toTypedArray())
            insertMemo(accountId, *memoList.toTypedArray())

            val ddayPagingSource = database.searchDDayDao().page(accountId = accountId, query = QUERY, sort = ListSortLocalEntity.DEFAULT.queryValue)
            val firstDDayPage = ddayPagingSource.loadDDayPage(loadSize = PAGE_SIZE)
            firstDDayPage.data.map { dday -> dday.id } shouldBe ddayList.take(PAGE_SIZE).map { dday -> dday.id }

            val secondDDayPage = ddayPagingSource.loadDDayPage(key = firstDDayPage.nextKey, loadSize = PAGE_SIZE)
            secondDDayPage.data.map { dday -> dday.id } shouldBe
                ddayList.drop(PAGE_SIZE).take(PAGE_SIZE).map { dday -> dday.id }

            database
                .searchMemoDao()
                .page(accountId = accountId, query = QUERY, sort = ListSortLocalEntity.DEFAULT.queryValue)
                .loadMemoPage(loadSize = PAGE_SIZE)
                .data
                .map { memo -> memo.id } shouldBe memoList.take(PAGE_SIZE).map { memo -> memo.id }
        }

        test("TC-55b41830-5dd2-442f-ad02-4fb73a8e0e4f 저장된 항목이 바뀌면 결과가 갱신된다") {
            val accountId = Arb.kotlinUuid().next()
            val savedMemo = memo(title = "가 $QUERY")
            insertMemo(accountId, savedMemo)
            val pagingSource = database.searchMemoDao().page(accountId = accountId, query = QUERY, sort = ListSortLocalEntity.DEFAULT.queryValue)
            pagingSource.loadMemoPage().data.map { memo -> memo.id } shouldBe listOf(savedMemo.id)

            val invalidated = CompletableDeferred<Unit>()
            pagingSource.registerInvalidatedCallback { invalidated.complete(Unit) }
            val addedMemo = memo(title = "나 $QUERY")
            insertMemo(accountId, addedMemo)

            withTimeout(INVALIDATION_TIMEOUT_MILLIS) { invalidated.await() }
            pagingSource.invalid.shouldBeTrue()
            memoIdList(accountId) shouldBe listOf(savedMemo.id, addedMemo.id)
        }

        test("TC-5f357cf5-11d8-4dcf-898a-46e6d9bb2cf1 질의를 만족하지 않게 바뀌거나 삭제된 항목은 결과에서 사라진다") {
            val changeList: List<(MemoLocalEntity) -> MemoLocalEntity> =
                listOf(
                    { memo -> memo.copy(detail = memo.detail.copy(title = "변경-${Arb.int().next()}", description = "")) },
                    { memo -> memo.copy(isDeleted = true) },
                )

            changeList.forEach { change ->
                val accountId = Arb.kotlinUuid().next()
                val savedMemo = memo(title = "가 $QUERY", description = "")
                insertMemo(accountId, savedMemo)
                val pagingSource = database.searchMemoDao().page(accountId = accountId, query = QUERY, sort = ListSortLocalEntity.DEFAULT.queryValue)
                pagingSource.loadMemoPage().data.map { memo -> memo.id } shouldBe listOf(savedMemo.id)

                val invalidated = CompletableDeferred<Unit>()
                pagingSource.registerInvalidatedCallback { invalidated.complete(Unit) }
                insertMemo(accountId, change(savedMemo))

                withTimeout(INVALIDATION_TIMEOUT_MILLIS) { invalidated.await() }
                pagingSource.invalid.shouldBeTrue()
                memoIdList(accountId).shouldBeEmpty()
            }
        }

        test("TC-e7eb7b80-8ee7-4906-ae52-8081df9ff769 다른 계정과 연결된 항목은 어느 유형에서도 결과가 되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val otherAccountId = Arb.kotlinUuid().next()
            insertMemo(otherAccountId, memo(title = QUERY))
            insertTag(otherAccountId, tag(title = QUERY))
            insertPlace(otherAccountId, place(title = QUERY))
            insertWeb(otherAccountId, web(title = QUERY))
            insertDDay(otherAccountId, dday(title = QUERY))
            database.insertRoutine(otherAccountId, routine(title = QUERY))

            memoIdList(accountId).shouldBeEmpty()
            tagIdList(accountId).shouldBeEmpty()
            placeIdList(accountId).shouldBeEmpty()
            webIdList(accountId).shouldBeEmpty()
            ddayIdList(accountId).shouldBeEmpty()
            routineIdList(accountId).shouldBeEmpty()
        }

        test("TC-1d910620-bfc0-4ea1-871c-f17561570aaf MemoHome에 걸어 둔 필터는 메모 결과를 좁히지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val filterTag = tag()
            val filterTagMemo = memo(title = "$QUERY 태그 있음")
            val untaggedMemo = memo(title = "$QUERY 태그 없음")
            insertTag(accountId, filterTag)
            insertMemo(accountId, filterTagMemo, untaggedMemo)
            insertMemoTag(accountId, memoTag(memoId = filterTagMemo.id, tagId = filterTag.id))
            database.memoFilterTagDao().upsert(entity = MemoFilterTagLocalEntity(accountId = accountId, tagId = filterTag.id))
            // 장소가 있는 메모만 남기는 유무 필터라 MemoHome 목록에는 두 메모 모두 보이지 않는다.
            database.memoExistenceFilterDao().upsert(
                entity = MemoExistenceFilterLocalEntity(hasDate = null, hasTag = true, hasPlace = true),
            )

            memoIdList(accountId) shouldContainExactlyInAnyOrder listOf(filterTagMemo.id, untaggedMemo.id)
        }

        test("TC-3050f895-0569-46b1-bc92-a64095d847f3 DDayHome에 걸어 둔 태그 필터는 디데이 결과를 좁히지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val filterTag = tag()
            val untaggedDDay = dday(title = "$QUERY 태그 없음")
            insertTag(accountId, filterTag)
            insertDDay(accountId, untaggedDDay)
            database.ddayFilterTagDao().upsert(entity = DDayFilterTagLocalEntity(accountId = accountId, tagId = filterTag.id))

            ddayIdList(accountId) shouldContainExactlyInAnyOrder listOf(untaggedDDay.id)
        }

        test("TC-3050f895-0569-46b1-bc92-a64095d847f3 RoutineHome에 걸어 둔 태그 필터는 루틴 결과를 좁히지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val filterTag = tag()
            val untaggedRoutine = routine(title = "$QUERY 태그 없음")
            insertTag(accountId, filterTag)
            database.insertRoutine(accountId, untaggedRoutine)
            database.routineFilterTagDao().upsert(entity = RoutineFilterTagLocalEntity(accountId = accountId, tagId = filterTag.id))

            routineIdList(accountId) shouldContainExactlyInAnyOrder listOf(untaggedRoutine.id)
        }

        test("TC-3050f895-0569-46b1-bc92-a64095d847f3 RoutineHome의 보기 범위 오늘 할 루틴은 시작 전인 루틴을 결과에서 빼지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val notStartedRoutine =
                Arb.localRoutine(startDate = ROUTINE_TODAY.plus(1, DateTimeUnit.DAY), title = "$QUERY 시작 전", isDeleted = false).next()
            database.insertRoutine(accountId, notStartedRoutine)
            database.routineFilterDao().upsert(entity = RoutineFilterLocalEntity(accountId = accountId, viewScope = RoutineViewScopeLocalEntity.TODAY))

            routineIdList(accountId) shouldContainExactlyInAnyOrder listOf(notStartedRoutine.id)
        }

        test("TC-3675cf4a-13d8-4607-b7db-80f39b09fafb 서로 멀리 떨어진 장소도 위치와 관계없이 모두 결과가 된다") {
            val accountId = Arb.kotlinUuid().next()
            val seoulPlace = place(title = "$QUERY 서울").located(latitude = SEOUL_LATITUDE, longitude = SEOUL_LONGITUDE)
            val parisPlace = place(title = "$QUERY 파리").located(latitude = PARIS_LATITUDE, longitude = PARIS_LONGITUDE)
            insertPlace(accountId, seoulPlace, parisPlace)

            placeIdList(accountId) shouldContainExactlyInAnyOrder listOf(seoulPlace.id, parisPlace.id)
        }

        test("질의의 SQL 와일드카드 문자는 패턴이 아니라 문자 그대로 판정한다") {
            val accountId = Arb.kotlinUuid().next()
            val literalMemo = memo(title = "10% 할인")
            val patternMemo = memo(title = "10 할인")
            insertMemo(accountId, literalMemo, patternMemo)

            memoIdList(accountId = accountId, query = "10%") shouldBe listOf(literalMemo.id)
        }
    }) {
    public companion object {
        private const val QUERY: String = "여행"
        private const val ITEM_COUNT: Int = 25
        private const val PAGE_SIZE: Int = 10
        private const val INVALIDATION_TIMEOUT_MILLIS: Long = 30_000
        private val ROUTINE_TODAY: LocalDate = LocalDate(2026, 3, 20)
        private const val SEOUL_LATITUDE: Double = 37.5665
        private const val SEOUL_LONGITUDE: Double = 126.978
        private const val PARIS_LATITUDE: Double = 48.8566
        private const val PARIS_LONGITUDE: Double = 2.3522

        private fun Int.pad(): String = toString().padStart(length = 3, padChar = '0')

        private suspend fun PagingSource<Int, MemoLocalEntity>.loadMemoPage(
            key: Int? = null,
            loadSize: Int = 100,
        ): PagingSource.LoadResult.Page<Int, MemoLocalEntity> =
            load(loadParams(key = key, loadSize = loadSize))
                .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, MemoLocalEntity>>()

        private suspend fun PagingSource<Int, TagLocalEntity>.loadTagPage(
            key: Int? = null,
            loadSize: Int = 100,
        ): PagingSource.LoadResult.Page<Int, TagLocalEntity> =
            load(loadParams(key = key, loadSize = loadSize))
                .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, TagLocalEntity>>()

        private suspend fun PagingSource<Int, PlaceLocalEntity>.loadPlacePage(
            key: Int? = null,
            loadSize: Int = 100,
        ): PagingSource.LoadResult.Page<Int, PlaceLocalEntity> =
            load(loadParams(key = key, loadSize = loadSize))
                .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, PlaceLocalEntity>>()

        private suspend fun PagingSource<Int, WebLocalEntity>.loadWebPage(
            key: Int? = null,
            loadSize: Int = 100,
        ): PagingSource.LoadResult.Page<Int, WebLocalEntity> =
            load(loadParams(key = key, loadSize = loadSize))
                .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, WebLocalEntity>>()

        private suspend fun PagingSource<Int, DDayLocalEntity>.loadDDayPage(
            key: Int? = null,
            loadSize: Int = 100,
        ): PagingSource.LoadResult.Page<Int, DDayLocalEntity> =
            load(loadParams(key = key, loadSize = loadSize))
                .shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, DDayLocalEntity>>()

        private fun loadParams(
            key: Int?,
            loadSize: Int,
        ): PagingSource.LoadParams<Int> =
            if (key == null) {
                PagingSource.LoadParams.Refresh(key = null, loadSize = loadSize, placeholdersEnabled = false)
            } else {
                PagingSource.LoadParams.Append(key = key, loadSize = loadSize, placeholdersEnabled = false)
            }

        private fun memo(
            title: String = Arb.string().next(),
            description: String = Arb.string().next(),
            isFinished: Boolean = false,
            isDeleted: Boolean = false,
        ): MemoLocalEntity =
            Arb
                .memoLocalEntity()
                .next()
                .copy(
                    detail = Arb.memoDetailLocalEntity().next().copy(title = title, description = description),
                    isFinished = isFinished,
                    isDeleted = isDeleted,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun tag(
            emoji: String = "",
            title: String = Arb.string().next(),
            description: String = Arb.string().next(),
            isFinished: Boolean = false,
            isDeleted: Boolean = false,
        ): TagLocalEntity =
            Arb
                .tagLocalEntity()
                .next()
                .copy(
                    detail =
                        Arb
                            .tagDetailLocalEntity()
                            .next()
                            .copy(emoji = emoji, title = title, description = description),
                    isFinished = isFinished,
                    isDeleted = isDeleted,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun place(
            title: String = Arb.string().next(),
            description: String = Arb.string().next(),
            address: String = Arb.string().next(),
            isDeleted: Boolean = false,
        ): PlaceLocalEntity =
            Arb
                .placeLocalEntity()
                .next()
                .copy(
                    detail =
                        Arb
                            .placeDetailLocalEntity()
                            .next()
                            .copy(title = title, description = description, address = address),
                    isDeleted = isDeleted,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun web(
            title: String = Arb.string().next(),
            description: String = Arb.string().next(),
            url: String = Arb.string().next(),
            headerList: List<WebHeaderLocalEntity> = emptyList(),
            isDeleted: Boolean = false,
        ): WebLocalEntity =
            Arb
                .webLocalEntity()
                .next()
                .copy(
                    detail =
                        WebDetailLocalEntity(
                            title = title,
                            description = description,
                            url = url,
                            headerList = headerList,
                        ),
                    isDeleted = isDeleted,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        // 오늘 2026-03-20에 진행 중이라 결과가 제목 오름차순으로 놓이는 루틴이다.
        private fun routine(
            title: String = Arb.alphanumericString(prefix = "RoutineTitle").next(),
            description: String = Arb.alphanumericString(prefix = "RoutineDescription").next(),
            isDeleted: Boolean = false,
        ): RoutineLocalEntity =
            Arb.localRoutine(startDate = LocalDate(2026, 1, 1), title = title, isDeleted = isDeleted).next().let { routine ->
                routine.copy(detail = routine.detail.copy(description = description))
            }

        private fun dday(
            title: String = Arb.string().next(),
            description: String = Arb.string().next(),
            isDeleted: Boolean = false,
        ): DDayLocalEntity =
            Arb
                .ddayLocalEntity()
                .next()
                .copy(
                    detail = Arb.ddayDetailLocalEntity().next().copy(title = title, description = description),
                    isDeleted = isDeleted,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun PlaceLocalEntity.located(
            latitude: Double,
            longitude: Double,
        ): PlaceLocalEntity = copy(detail = detail.copy(latitude = latitude, longitude = longitude))

        private fun memoTag(
            memoId: Uuid,
            tagId: Uuid,
        ): MemoTagLocalEntity =
            Arb
                .memoTagLocalEntity()
                .next()
                .copy(
                    memoId = memoId,
                    tagId = tagId,
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )
    }
}
