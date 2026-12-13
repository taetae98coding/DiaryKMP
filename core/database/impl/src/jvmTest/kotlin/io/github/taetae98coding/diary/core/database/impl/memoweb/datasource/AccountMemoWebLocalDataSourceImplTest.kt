package io.github.taetae98coding.diary.core.database.impl.memoweb.datasource

import androidx.paging.PagingSource
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.data.testing.memo.memoLocalEntity
import io.github.taetae98coding.diary.core.data.testing.web.webDetailLocalEntity
import io.github.taetae98coding.diary.core.data.testing.web.webLocalEntity
import io.github.taetae98coding.diary.core.database.api.entitytag.entity.EntityTagLocalEntity
import io.github.taetae98coding.diary.core.database.api.memo.entity.MemoLocalEntity
import io.github.taetae98coding.diary.core.database.api.memotag.entity.MemoTagLocalEntity
import io.github.taetae98coding.diary.core.database.api.memoweb.entity.MemoWebLocalEntity
import io.github.taetae98coding.diary.core.database.api.web.entity.WebDetailLocalEntity
import io.github.taetae98coding.diary.core.database.api.web.entity.WebHeaderLocalEntity
import io.github.taetae98coding.diary.core.database.api.web.entity.WebLocalEntity
import io.github.taetae98coding.diary.core.database.impl.DiaryDatabase
import io.github.taetae98coding.diary.core.database.impl.memo.transaction.AccountMemoTransactionImpl
import io.github.taetae98coding.diary.core.database.impl.memoweb.transaction.AccountMemoWebSyncTransactionImpl
import io.github.taetae98coding.diary.core.database.impl.web.transaction.AccountWebSyncTransactionImpl
import io.github.taetae98coding.diary.core.database.impl.web.transaction.AccountWebTransactionImpl
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlin.uuid.Uuid

class AccountMemoWebLocalDataSourceImplTest :
    FunSpec({
        lateinit var database: DiaryDatabase
        lateinit var dataSource: AccountMemoWebLocalDataSourceImpl
        lateinit var memoTransaction: AccountMemoTransactionImpl
        lateinit var webTransaction: AccountWebTransactionImpl
        lateinit var syncTransaction: AccountMemoWebSyncTransactionImpl

        beforeTest {
            database =
                Room
                    .inMemoryDatabaseBuilder<DiaryDatabase>()
                    .setDriver(BundledSQLiteDriver())
                    .build()
            dataSource = AccountMemoWebLocalDataSourceImpl(database = database)
            memoTransaction = AccountMemoTransactionImpl(database = database)
            webTransaction = AccountWebTransactionImpl(database = database)
            syncTransaction = AccountMemoWebSyncTransactionImpl(database = database)
        }

        afterTest {
            database.close()
        }

        suspend fun insertMemoWithWebList(
            accountId: Uuid,
            memo: MemoLocalEntity,
            webList: List<WebLocalEntity>,
        ) {
            webTransaction.upsert(accountId = accountId, webList = webList, webTagList = emptyList())
            memoTransaction.upsert(
                accountId = accountId,
                memoList = listOf(memo),
                memoTagList = emptyList(),
                memoWebList =
                    webList.map { web ->
                        MemoWebLocalEntity(
                            memoId = memo.id,
                            webId = web.id,
                            isDeleted = false,
                            updatedAt = memo.updatedAt,
                            createdAt = memo.createdAt,
                        )
                    },
            )
        }

        suspend fun awaitSelectableWebInvalidated(
            accountId: Uuid,
            query: String = "",
            change: suspend () -> Unit,
        ) {
            val pagingSource = dataSource.pageSelectableWeb(accountId = accountId, query = query)
            pagingSource.load(PagingSource.LoadParams.Refresh(key = null, loadSize = PAGE_SIZE, placeholdersEnabled = false))
            val invalidated = CompletableDeferred<Unit>()
            pagingSource.registerInvalidatedCallback { invalidated.complete(Unit) }

            change()

            withTimeout(INVALIDATION_TIMEOUT_MILLIS) { invalidated.await() }
        }

        suspend fun loadSelectableWeb(
            accountId: Uuid,
            query: String = "",
        ): List<WebLocalEntity> {
            val page =
                dataSource.pageSelectableWeb(accountId = accountId, query = query).load(
                    PagingSource.LoadParams.Refresh(
                        key = null,
                        loadSize = PAGE_SIZE,
                        placeholdersEnabled = false,
                    ),
                )

            return (page as PagingSource.LoadResult.Page).data
        }

        test("TC-55bbe837-e22f-4c82-b395-3a3e6b83bd66 삭제된 웹 항목은 연결이 남아 있어도 조회되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val web = web()
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(web))

            webTransaction.upsert(accountId = accountId, webList = listOf(web.copy(isDeleted = true)), webTagList = emptyList())

            dataSource.getWebList(accountId = accountId, memoId = memo.id).first().shouldBeEmpty()
            loadSelectableWeb(accountId = accountId).shouldBeEmpty()
        }

        test("TC-e76b1675-49db-42aa-a50a-f6b4adf775b7 TC-424db2e8-0488-4798-9c86-fb32bbe220a6 TC-6960fd0c-8e84-4220-9a04-2ed98fc35e59 조회한 웹 항목은 연결한 순서와 관계없이 제목 오름차순으로 정렬된다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val lastWeb = web(title = LAST_WEB_TITLE)
            val firstWeb = web(title = FIRST_WEB_TITLE)
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(lastWeb, firstWeb))

            dataSource.getWebList(accountId = accountId, memoId = memo.id).first() shouldBe listOf(firstWeb, lastWeb)
        }

        test("TC-e9444682-39b7-4828-85f9-91c1f76ca31b 가리키는 웹 항목이 기기에 없는 연결은 저장되지만 조회에 나타나지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val missingWebId = Arb.kotlinUuid().next()
            memoTransaction.upsert(
                accountId = accountId,
                memoList = listOf(memo),
                memoTagList = emptyList(),
                memoWebList = emptyList(),
            )

            syncTransaction.upsert(
                accountId = accountId,
                memoWebList = listOf(memoWeb(memoId = memo.id, webId = missingWebId)),
                cursor = 1L,
            )

            database.memoWebDao().findByMemoIdList(listOf(memo.id)).size shouldBe 1
            dataSource.getWebList(accountId = accountId, memoId = memo.id).first().shouldBeEmpty()
        }

        test("TC-e9444682-39b7-4828-85f9-91c1f76ca31b 가리키는 메모가 기기에 없는 연결은 저장되지만 조회에 나타나지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val missingMemoId = Arb.kotlinUuid().next()
            val web = web()
            webTransaction.upsert(accountId = accountId, webList = listOf(web), webTagList = emptyList())

            syncTransaction.upsert(
                accountId = accountId,
                memoWebList = listOf(memoWeb(memoId = missingMemoId, webId = web.id)),
                cursor = 1L,
            )

            database.memoWebDao().findByMemoIdList(listOf(missingMemoId)).size shouldBe 1
            dataSource.getWebList(accountId = accountId, memoId = missingMemoId).first().shouldBeEmpty()
        }

        test("TC-afeca13f-3b78-49ec-99c8-88d6b05d4efa 메모가 내려받아지면 먼저 저장되어 있던 연결의 웹 항목이 함께 나타난다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val web = web()
            webTransaction.upsert(accountId = accountId, webList = listOf(web), webTagList = emptyList())
            syncTransaction.upsert(
                accountId = accountId,
                memoWebList = listOf(memoWeb(memoId = memo.id, webId = web.id)),
                cursor = 1L,
            )
            dataSource.getWebList(accountId = accountId, memoId = memo.id).first().shouldBeEmpty()

            memoTransaction.upsert(
                accountId = accountId,
                memoList = listOf(memo),
                memoTagList = emptyList(),
                memoWebList = emptyList(),
            )

            dataSource.getWebList(accountId = accountId, memoId = memo.id).first() shouldBe listOf(web)
        }

        test("TC-f94ceadd-c56d-4759-a601-d612bcdde052 다른 계정의 메모를 기준으로 하면 연결된 웹 항목이 조회되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val otherAccountId = Arb.kotlinUuid().next()
            val memo = memo()
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(web()))

            dataSource.getWebList(accountId = otherAccountId, memoId = memo.id).first().shouldBeEmpty()
        }

        test("TC-07d54a79-48a2-45ce-8a51-1cf82a5e46b6 계정과 연결되지 않은 웹 항목은 메모의 연결된 웹 항목으로 조회되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val otherAccountId = Arb.kotlinUuid().next()
            val memo = memo()
            val otherAccountWeb = web()
            webTransaction.upsert(accountId = otherAccountId, webList = listOf(otherAccountWeb), webTagList = emptyList())

            memoTransaction.upsert(
                accountId = accountId,
                memoList = listOf(memo),
                memoTagList = emptyList(),
                memoWebList = listOf(memoWeb(memoId = memo.id, webId = otherAccountWeb.id)),
            )

            database.memoWebDao().findByMemoIdList(listOf(memo.id)).size shouldBe 1
            dataSource.getWebList(accountId = accountId, memoId = memo.id).first().shouldBeEmpty()
        }

        test("TC-236e3acd-9fd1-45fe-842a-4be76c62464d 같은 태그와 연결되어 있어도 메모와 웹 항목은 연결되지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val tagId = Arb.kotlinUuid().next()
            val memo = memo()
            val web = web()
            webTransaction.upsert(
                accountId = accountId,
                webList = listOf(web),
                webTagList =
                    listOf(
                        EntityTagLocalEntity(
                            entityId = web.id,
                            tagId = tagId,
                            isDeleted = false,
                            updatedAt = web.updatedAt,
                            createdAt = web.createdAt,
                        ),
                    ),
            )

            memoTransaction.upsert(
                accountId = accountId,
                memoList = listOf(memo),
                memoTagList =
                    listOf(
                        MemoTagLocalEntity(
                            memoId = memo.id,
                            tagId = tagId,
                            isDeleted = false,
                            updatedAt = memo.updatedAt,
                            createdAt = memo.createdAt,
                        ),
                    ),
            )

            dataSource.getWebList(accountId = accountId, memoId = memo.id).first().shouldBeEmpty()
        }

        test("TC-27e5b63c-9169-4794-8b00-967e2599601c 삭제된 웹 항목의 삭제가 다른 기기에서 받은 내용으로 풀리면 다시 조회된다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val web = web()
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(web))
            webTransaction.upsert(accountId = accountId, webList = listOf(web.copy(isDeleted = true)), webTagList = emptyList())
            dataSource.getWebList(accountId = accountId, memoId = memo.id).first().shouldBeEmpty()

            AccountWebSyncTransactionImpl(database = database).upsert(
                accountId = accountId,
                webList = listOf(web.copy(isDeleted = false)),
                cursor = 1L,
            )

            dataSource.getWebList(accountId = accountId, memoId = memo.id).first() shouldBe listOf(web)
        }

        test("TC-89d8de55-5bef-4789-a0b0-231ef02fe974 선택할 수 있는 웹 항목은 계정과 연결된 삭제되지 않은 웹 항목이다") {
            val accountId = Arb.kotlinUuid().next()
            val otherAccountId = Arb.kotlinUuid().next()
            val selectableWeb = web()
            val deletedWeb = web().copy(isDeleted = true)
            val otherAccountWeb = web()
            webTransaction.upsert(accountId = accountId, webList = listOf(selectableWeb, deletedWeb), webTagList = emptyList())
            webTransaction.upsert(accountId = otherAccountId, webList = listOf(otherAccountWeb), webTagList = emptyList())

            loadSelectableWeb(accountId = accountId) shouldBe listOf(selectableWeb)
        }

        test("TC-901baeec-4bf8-43d0-b255-4713ee5c5b6f 선택할 수 있는 웹 항목은 제목 오름차순으로 정렬된다") {
            val accountId = Arb.kotlinUuid().next()
            val lastWeb = web(title = LAST_WEB_TITLE)
            val firstWeb = web(title = FIRST_WEB_TITLE)
            webTransaction.upsert(accountId = accountId, webList = listOf(lastWeb, firstWeb), webTagList = emptyList())

            loadSelectableWeb(accountId = accountId) shouldBe listOf(firstWeb, lastWeb)
        }

        test("TC-a5bb5bdd-231e-4510-b72e-b0e944ae0f0c 선택했더라도 삭제된 웹 항목은 선택 목록에 나타나지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val keptWeb = web()
            val deletedWeb = web()
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(keptWeb, deletedWeb))

            webTransaction.upsert(accountId = accountId, webList = listOf(deletedWeb.copy(isDeleted = true)), webTagList = emptyList())

            loadSelectableWeb(accountId = accountId) shouldBe listOf(keptWeb)
        }

        test("TC-500023fc-2d3f-40da-ab0e-9653e681213d TC-96152606-17bd-4fe8-93b7-6ccdbc6f759c 검색어는 제목과 설명으로 판정한다") {
            val accountId = Arb.kotlinUuid().next()
            val titleMatchedWeb = web(title = "$SEARCH_QUERY-title")
            val descriptionMatchedWeb =
                web(title = FIRST_WEB_TITLE).let { web ->
                    web.copy(detail = web.detail.copy(description = SEARCH_QUERY))
                }
            val urlMatchedWeb =
                web(title = LAST_WEB_TITLE).let { web ->
                    web.copy(detail = web.detail.copy(url = "https://$SEARCH_QUERY.example.com"))
                }
            val headerMatchedWeb =
                web(title = HEADER_WEB_TITLE).let { web ->
                    web.copy(detail = web.detail.copy(headerList = listOf(WebHeaderLocalEntity(name = SEARCH_QUERY, value = SEARCH_QUERY))))
                }
            webTransaction.upsert(
                accountId = accountId,
                webList = listOf(titleMatchedWeb, descriptionMatchedWeb, urlMatchedWeb, headerMatchedWeb),
                webTagList = emptyList(),
            )

            loadSelectableWeb(accountId = accountId, query = SEARCH_QUERY) shouldBe listOf(descriptionMatchedWeb, titleMatchedWeb)
        }

        test("TC-970b49fd-805e-4068-96d4-009765bb586c 빈 검색어는 선택 목록을 좁히지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val firstWeb = web(title = FIRST_WEB_TITLE)
            val lastWeb = web(title = LAST_WEB_TITLE)
            webTransaction.upsert(accountId = accountId, webList = listOf(firstWeb, lastWeb), webTagList = emptyList())

            loadSelectableWeb(accountId = accountId, query = "") shouldBe listOf(firstWeb, lastWeb)
        }

        test("TC-47b094bf-6b6d-49a9-bc8b-432bff85c22c 검색어는 선택한 웹 항목에도 같은 기준으로 적용된다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val matchedWeb = web(title = "$SEARCH_QUERY-title")
            val selectedWeb = web(title = FIRST_WEB_TITLE)
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(matchedWeb, selectedWeb))

            loadSelectableWeb(accountId = accountId, query = SEARCH_QUERY) shouldBe listOf(matchedWeb)
            dataSource.getWebList(accountId = accountId, memoId = memo.id).first() shouldBe listOf(selectedWeb, matchedWeb)
        }

        test("TC-2ff0fb38-aad4-48fe-8c2c-2ed28995761a 선택 목록 페이지 조회는 요청한 크기만큼만 가져오고 다음 페이지를 이어서 가져온다") {
            val accountId = Arb.kotlinUuid().next()
            val webList =
                List(WEB_COUNT) { index ->
                    web(title = "Web-${index.toString().padStart(length = 3, padChar = '0')}")
                }.reversed()
            val expected = webList.sortedBy { web -> web.detail.title }
            webTransaction.upsert(accountId = accountId, webList = webList, webTagList = emptyList())

            val firstPage = dataSource.pageSelectableWeb(accountId = accountId, query = "").loadPage(loadSize = SMALL_PAGE_SIZE)

            firstPage.data shouldBe expected.take(SMALL_PAGE_SIZE)
            firstPage.nextKey shouldBe SMALL_PAGE_SIZE

            val secondPage =
                dataSource
                    .pageSelectableWeb(accountId = accountId, query = "")
                    .loadPage(key = firstPage.nextKey, loadSize = SMALL_PAGE_SIZE)

            secondPage.data shouldBe expected.drop(SMALL_PAGE_SIZE).take(SMALL_PAGE_SIZE)
        }

        test("TC-4c802fe3-ab30-4d77-85f9-ca5c61f79ecd 웹 항목이 추가되면 열려 있는 선택 목록이 스스로 다시 조회되어 나타난다") {
            val accountId = Arb.kotlinUuid().next()
            val firstWeb = web(title = FIRST_WEB_TITLE)
            webTransaction.upsert(accountId = accountId, webList = listOf(firstWeb), webTagList = emptyList())
            val addedWeb = web(title = LAST_WEB_TITLE)

            awaitSelectableWebInvalidated(accountId = accountId) {
                webTransaction.upsert(accountId = accountId, webList = listOf(addedWeb), webTagList = emptyList())
            }

            loadSelectableWeb(accountId = accountId) shouldBe listOf(firstWeb, addedWeb)
        }

        test("TC-5bf8bc46-ce01-4c59-ad16-6b7d53a5890e TC-4c802fe3-ab30-4d77-85f9-ca5c61f79ecd 저장된 웹 항목의 제목이 바뀌면 연결된 웹 항목 조회와 열려 있는 선택 목록에 스스로 반영된다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val web = web(title = FIRST_WEB_TITLE)
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(web))
            val renamedWeb = web.copy(detail = web.detail.copy(title = LAST_WEB_TITLE))

            dataSource.getWebList(accountId = accountId, memoId = memo.id).test {
                awaitItem() shouldBe listOf(web)

                awaitSelectableWebInvalidated(accountId = accountId) {
                    webTransaction.upsert(accountId = accountId, webList = listOf(renamedWeb), webTagList = emptyList())
                }

                awaitItem() shouldBe listOf(renamedWeb)
                cancelAndIgnoreRemainingEvents()
            }
            loadSelectableWeb(accountId = accountId) shouldBe listOf(renamedWeb)
        }

        test("TC-4c802fe3-ab30-4d77-85f9-ca5c61f79ecd 저장된 웹 항목의 URL이 바뀌면 열려 있는 선택 목록에 스스로 반영된다") {
            val accountId = Arb.kotlinUuid().next()
            val web = web(title = FIRST_WEB_TITLE)
            webTransaction.upsert(accountId = accountId, webList = listOf(web), webTagList = emptyList())
            val movedWeb = web.copy(detail = web.detail.copy(url = "${web.detail.url}/moved"))

            awaitSelectableWebInvalidated(accountId = accountId) {
                webTransaction.upsert(accountId = accountId, webList = listOf(movedWeb), webTagList = emptyList())
            }

            loadSelectableWeb(accountId = accountId) shouldBe listOf(movedWeb)
        }

        test("TC-152eb8e0-856c-459c-9812-9f80327f79ef 저장된 웹 항목이 삭제되면 연결된 웹 항목 조회와 열려 있는 선택 목록에서 스스로 사라진다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val web = web(title = FIRST_WEB_TITLE)
            val otherWeb = web(title = LAST_WEB_TITLE)
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(web, otherWeb))

            dataSource.getWebList(accountId = accountId, memoId = memo.id).test {
                awaitItem() shouldBe listOf(web, otherWeb)

                awaitSelectableWebInvalidated(accountId = accountId) {
                    webTransaction.upsert(accountId = accountId, webList = listOf(web.copy(isDeleted = true)), webTagList = emptyList())
                }

                awaitItem() shouldBe listOf(otherWeb)
                cancelAndIgnoreRemainingEvents()
            }
            loadSelectableWeb(accountId = accountId) shouldBe listOf(otherWeb)
        }

        test("TC-e518bff5-6308-4343-b541-aeb0a40aa09f 검색어로 좁힌 선택 목록은 설명이 바뀌면 바뀐 값으로 다시 걸러지고 연결은 바뀌지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val memo = memo()
            val unmatchedDescription = "other-${Arb.string().next()}"
            val leavingWeb = web(title = FIRST_WEB_TITLE).withDescription(description = SEARCH_QUERY)
            val joiningWeb = web(title = LAST_WEB_TITLE).withDescription(description = unmatchedDescription)
            insertMemoWithWebList(accountId = accountId, memo = memo, webList = listOf(leavingWeb))
            webTransaction.upsert(accountId = accountId, webList = listOf(joiningWeb), webTagList = emptyList())
            loadSelectableWeb(accountId = accountId, query = SEARCH_QUERY) shouldBe listOf(leavingWeb)
            val leftWeb = leavingWeb.withDescription(description = unmatchedDescription)
            val joinedWeb = joiningWeb.withDescription(description = SEARCH_QUERY)

            awaitSelectableWebInvalidated(accountId = accountId, query = SEARCH_QUERY) {
                webTransaction.upsert(accountId = accountId, webList = listOf(leftWeb, joinedWeb), webTagList = emptyList())
            }

            loadSelectableWeb(accountId = accountId, query = SEARCH_QUERY) shouldBe listOf(joinedWeb)
            dataSource.getWebList(accountId = accountId, memoId = memo.id).first() shouldBe listOf(leftWeb)
        }

        test("검색어의 대소문자는 판정에 영향을 주지 않는다") {
            val accountId = Arb.kotlinUuid().next()
            val web = web(title = "AndroidDeveloper")
            webTransaction.upsert(accountId = accountId, webList = listOf(web), webTagList = emptyList())

            loadSelectableWeb(accountId = accountId, query = "androidDEVELOPER") shouldBe listOf(web)
        }
    }) {
    public companion object {
        private const val FIRST_WEB_TITLE = "AppleWeb"
        private const val LAST_WEB_TITLE = "ZebraWeb"
        private const val HEADER_WEB_TITLE = "HeaderWeb"
        private const val SEARCH_QUERY = "searchable"
        private const val INVALIDATION_TIMEOUT_MILLIS = 30_000L
        private const val PAGE_SIZE = 20
        private const val SMALL_PAGE_SIZE = 10
        private const val WEB_COUNT = 25

        private fun memo(): MemoLocalEntity =
            Arb
                .memoLocalEntity()
                .next()
                .copy(
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun web(title: String = "title-${Arb.string().next()}"): WebLocalEntity =
            Arb
                .webLocalEntity()
                .next()
                .copy(
                    detail = webDetail(title = title),
                    isDeleted = false,
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun WebLocalEntity.withDescription(description: String): WebLocalEntity = copy(detail = detail.copy(description = description))

        private fun webDetail(title: String): WebDetailLocalEntity =
            Arb
                .webDetailLocalEntity()
                .next()
                .copy(
                    title = title,
                    headerList = emptyList<Nothing>(),
                )

        private fun memoWeb(
            memoId: Uuid,
            webId: Uuid,
        ): MemoWebLocalEntity =
            MemoWebLocalEntity(
                memoId = memoId,
                webId = webId,
                isDeleted = false,
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )

        private suspend fun PagingSource<Int, WebLocalEntity>.loadPage(
            key: Int? = null,
            loadSize: Int = PAGE_SIZE,
        ): PagingSource.LoadResult.Page<Int, WebLocalEntity> {
            val params: PagingSource.LoadParams<Int> =
                if (key == null) {
                    PagingSource.LoadParams.Refresh(key = null, loadSize = loadSize, placeholdersEnabled = false)
                } else {
                    PagingSource.LoadParams.Append(key = key, loadSize = loadSize, placeholdersEnabled = false)
                }

            return load(params).shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, WebLocalEntity>>()
        }
    }
}
