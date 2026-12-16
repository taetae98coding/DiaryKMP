package io.github.taetae98coding.diary.work.sync.work

import io.github.taetae98coding.diary.core.database.api.entitytag.entity.EntityTagKindLocalEntity
import io.github.taetae98coding.diary.domain.account.usecase.GetAccountUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.logger.testing.recordCrashlyticsLog
import io.github.taetae98coding.diary.work.sync.mapper.toLocal
import io.github.taetae98coding.diary.work.sync.mapper.toRemote
import io.kotest.assertions.throwables.shouldThrowExactly
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.MockKMatcherScope
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.uuid.Uuid

// 스물다섯 종류를 같은 방식으로 다루도록 종류마다 대기 항목, 서버 요청, 기기 저장을 묶는다.
private class SyncKindCase(
    val label: String,
    val push: suspend MockKMatcherScope.(TestContext) -> Unit,
    val pull: suspend MockKMatcherScope.(TestContext, Long) -> List<Any>,
    val clearPending: suspend MockKMatcherScope.(TestContext) -> Unit,
    val upsert: suspend MockKMatcherScope.(TestContext) -> Unit,
    val pulls: (List<Long>) -> Pair<List<Any>, List<Any>>,
    val listArgIndex: Int = 1,
) {
    // 연결 종류의 요청은 첫 인자가 종류이므로 목록이 한 칸 뒤에 온다.
    val pushListArgIndex: Int get() = listArgIndex - 1
}

private const val TAG = "태그"
private const val PLACE = "장소"
private const val WEB = "웹 항목"
private const val CONTACT = "연락처"
private const val MUSIC = "곡"
private const val QR = "QR"
private const val CHECKLIST = "체크리스트"
private const val CHECKLIST_ITEM = "체크 항목"
private const val DDAY = "디데이"
private const val ROUTINE = "루틴"
private const val ROUTINE_RECORD = "루틴 기록"
private const val MEMO = "메모"
private const val MEMO_TAG = "메모와 태그의 연결"
private const val MEMO_PLACE = "메모와 장소의 연결"
private const val MEMO_WEB = "메모와 웹 항목의 연결"
private const val MEMO_CONTACT = "메모와 연락처의 연결"
private const val TAG_LINK = "태그와 태그의 연결"
private const val WEB_TAG = "웹 항목과 태그의 연결"
private const val PLACE_TAG = "장소와 태그의 연결"
private const val CONTACT_TAG = "연락처와 태그의 연결"
private const val CHECKLIST_TAG = "체크리스트와 태그의 연결"
private const val MUSIC_TAG = "곡과 태그의 연결"
private const val QR_TAG = "QR과 태그의 연결"
private const val DDAY_TAG = "디데이와 태그의 연결"
private const val ROUTINE_TAG = "루틴과 태그의 연결"

private val entityTagLabelMap: Map<String, EntityTagKindLocalEntity> =
    mapOf(
        WEB_TAG to EntityTagKindLocalEntity.WEB,
        PLACE_TAG to EntityTagKindLocalEntity.PLACE,
        CONTACT_TAG to EntityTagKindLocalEntity.CONTACT,
        CHECKLIST_TAG to EntityTagKindLocalEntity.CHECKLIST,
        MUSIC_TAG to EntityTagKindLocalEntity.MUSIC,
        QR_TAG to EntityTagKindLocalEntity.QR,
        DDAY_TAG to EntityTagKindLocalEntity.DDAY,
        ROUTINE_TAG to EntityTagKindLocalEntity.ROUTINE,
    )

private fun entityTagKindCase(
    label: String,
    kind: EntityTagKindLocalEntity,
): SyncKindCase {
    val remoteKind = kind.toRemote()

    return SyncKindCase(
        label = label,
        push = { context -> context.entityTagRemoteDataSource.push(kind = remoteKind, entityTagList = any()) },
        pull = { context, usn -> context.entityTagRemoteDataSource.pull(kind = remoteKind, usn = usn) },
        clearPending = { context ->
            context.accountEntityTagSyncTransaction.clearPending(accountId = any(), kind = kind, entityTagList = any())
        },
        upsert = { context ->
            context.accountEntityTagSyncTransaction.upsert(accountId = any(), kind = kind, entityTagList = any(), cursor = any())
        },
        pulls = { usnList -> entityTagPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.entityTag.toLocal() } } },
        listArgIndex = 2,
    )
}

private const val FIRST_PAGE_USN = 2L
private const val SECOND_PAGE_USN = 5L

private val kindCaseList: List<SyncKindCase> =
    listOf(
        SyncKindCase(
            label = TAG,
            push = { context -> context.tagRemoteDataSource.push(any()) },
            pull = { context, usn -> context.tagRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountTagSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountTagSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> tagPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.tag.toLocal() } } },
        ),
        SyncKindCase(
            label = PLACE,
            push = { context -> context.placeRemoteDataSource.push(any()) },
            pull = { context, usn -> context.placeRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountPlaceSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountPlaceSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> placePulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.place.toLocal() } } },
        ),
        SyncKindCase(
            label = WEB,
            push = { context -> context.webRemoteDataSource.push(any()) },
            pull = { context, usn -> context.webRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountWebSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountWebSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> webPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.web.toLocal() } } },
        ),
        SyncKindCase(
            label = CONTACT,
            push = { context -> context.contactRemoteDataSource.push(any()) },
            pull = { context, usn -> context.contactRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountContactSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountContactSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> contactPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.contact.toLocal() } } },
        ),
        SyncKindCase(
            label = MUSIC,
            push = { context -> context.musicRemoteDataSource.push(any()) },
            pull = { context, usn -> context.musicRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountMusicSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountMusicSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> musicPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.music.toLocal() } } },
        ),
        SyncKindCase(
            label = QR,
            push = { context -> context.qrRemoteDataSource.push(any()) },
            pull = { context, usn -> context.qrRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountQrSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountQrSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> qrPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.qr.toLocal() } } },
        ),
        SyncKindCase(
            label = CHECKLIST,
            push = { context -> context.checklistRemoteDataSource.push(any()) },
            pull = { context, usn -> context.checklistRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountChecklistSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountChecklistSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList ->
                checklistPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.checklist.toLocal() } }
            },
        ),
        SyncKindCase(
            label = CHECKLIST_ITEM,
            push = { context -> context.checklistItemRemoteDataSource.push(any()) },
            pull = { context, usn -> context.checklistItemRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountChecklistItemSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountChecklistItemSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList ->
                checklistItemPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.checklistItem.toLocal() } }
            },
        ),
        SyncKindCase(
            label = DDAY,
            push = { context -> context.ddayRemoteDataSource.push(any()) },
            pull = { context, usn -> context.ddayRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountDDaySyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountDDaySyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> ddayPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.dday.toLocal() } } },
        ),
        SyncKindCase(
            label = ROUTINE,
            push = { context -> context.routineRemoteDataSource.push(any()) },
            pull = { context, usn -> context.routineRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountRoutineSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountRoutineSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> routinePulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.routine.toLocal() } } },
        ),
        SyncKindCase(
            label = ROUTINE_RECORD,
            push = { context -> context.routineRecordRemoteDataSource.push(any()) },
            pull = { context, usn -> context.routineRecordRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountRoutineRecordSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountRoutineRecordSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> routineRecordPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.routineRecord.toLocal() } } },
        ),
        SyncKindCase(
            label = MEMO,
            push = { context -> context.memoRemoteDataSource.push(any()) },
            pull = { context, usn -> context.memoRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountMemoSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountMemoSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> memoPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.memo.toLocal() } } },
        ),
        SyncKindCase(
            label = MEMO_TAG,
            push = { context -> context.memoTagRemoteDataSource.push(any()) },
            pull = { context, usn -> context.memoTagRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountMemoTagSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountMemoTagSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> memoTagPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.memoTag.toLocal() } } },
        ),
        SyncKindCase(
            label = MEMO_PLACE,
            push = { context -> context.memoPlaceRemoteDataSource.push(any()) },
            pull = { context, usn -> context.memoPlaceRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountMemoPlaceSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountMemoPlaceSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> memoPlacePulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.memoPlace.toLocal() } } },
        ),
        SyncKindCase(
            label = MEMO_WEB,
            push = { context -> context.memoWebRemoteDataSource.push(any()) },
            pull = { context, usn -> context.memoWebRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountMemoWebSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountMemoWebSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> memoWebPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.memoWeb.toLocal() } } },
        ),
        SyncKindCase(
            label = MEMO_CONTACT,
            push = { context -> context.memoContactRemoteDataSource.push(any()) },
            pull = { context, usn -> context.memoContactRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountMemoContactSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountMemoContactSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList ->
                memoContactPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.memoContact.toLocal() } }
            },
        ),
        SyncKindCase(
            label = TAG_LINK,
            push = { context -> context.tagLinkRemoteDataSource.push(any()) },
            pull = { context, usn -> context.tagLinkRemoteDataSource.pull(usn = usn) },
            clearPending = { context -> context.accountTagLinkSyncTransaction.clearPending(any(), any()) },
            upsert = { context -> context.accountTagLinkSyncTransaction.upsert(any(), any(), any()) },
            pulls = { usnList -> tagLinkPulls(usnList = usnList).let { pullList -> pullList to pullList.map { pull -> pull.tagLink.toLocal() } } },
        ),
    ) + entityTagLabelMap.map { (label, kind) -> entityTagKindCase(label = label, kind = kind) }

private val kindCaseMap: Map<String, SyncKindCase> = kindCaseList.associateBy { kindCase -> kindCase.label }

private fun kindCase(label: String): SyncKindCase = kindCaseMap.getValue(label)

private fun kindContext(pendingCountMap: Map<String, Int>): TestContext {
    fun count(label: String): Int = pendingCountMap[label] ?: 0

    return context(
        tagList = tags(size = count(TAG)),
        placeList = places(size = count(PLACE)),
        webList = webs(size = count(WEB)),
        contactList = contacts(size = count(CONTACT)),
        musicList = musics(size = count(MUSIC)),
        qrList = qrs(size = count(QR)),
        checklistList = checklists(size = count(CHECKLIST)),
        checklistItemList = checklistItems(size = count(CHECKLIST_ITEM)),
        ddayList = ddays(size = count(DDAY)),
        routineList = routines(size = count(ROUTINE)),
        routineRecordList = routineRecords(size = count(ROUTINE_RECORD)),
        memoList = memos(size = count(MEMO)),
        memoTagList = memoTags(size = count(MEMO_TAG)),
        memoPlaceList = memoPlaces(size = count(MEMO_PLACE)),
        memoWebList = memoWebs(size = count(MEMO_WEB)),
        memoContactList = memoContacts(size = count(MEMO_CONTACT)),
        tagLinkList = tagLinks(size = count(TAG_LINK)),
        entityTagMap = entityTagLabelMap.entries.associate { (label, kind) -> kind to entityTags(size = count(label)) },
    )
}

// 종류마다 보낸 묶음의 크기를 기록하고, 지정한 번째 묶음에서 실패시킨다.
private fun TestContext.recordPush(
    kindCase: SyncKindCase,
    failingRequestNumber: Int? = null,
    failure: Throwable? = null,
): MutableList<Int> {
    val requestSizeList = mutableListOf<Int>()
    coEvery { kindCase.push(this, this@recordPush) } coAnswers {
        requestSizeList += arg<List<Any>>(kindCase.pushListArgIndex).size
        if (requestSizeList.size == failingRequestNumber && failure != null) throw failure
    }
    return requestSizeList
}

private fun TestContext.verifyPushCount(
    label: String,
    exactly: Int,
) {
    val kindCase = kindCase(label = label)
    coVerify(exactly = exactly) { kindCase.push(this, this@verifyPushCount) }
}

private fun TestContext.verifyNoPull() {
    kindCaseList.forEach { kindCase ->
        coVerify(exactly = 0) { kindCase.pull(this, this@verifyNoPull, any()) }
    }
}

class SyncWorkKindTest :
    FunSpec({
        kindCaseList.forEach { kindCase ->
            test("TC-28a7ff40-be46-4362-a4de-ddf85ceba185 ${kindCase.label}만 대기하면 ${kindCase.label}만 요청하고 나머지 스물네 종류는 요청하지 않는다") {
                val context = kindContext(pendingCountMap = mapOf(kindCase.label to 1))

                context.subject.doWork()

                kindCaseList.forEach { other ->
                    context.verifyPushCount(label = other.label, exactly = if (other == kindCase) 1 else 0)
                }
            }
        }

        test("TC-28a7ff40-be46-4362-a4de-ddf85ceba185 대기 항목이 없으면 스물다섯 종류 모두 요청하지 않는다") {
            val context = kindContext(pendingCountMap = emptyMap())

            context.subject.doWork()

            kindCaseList.forEach { kindCase -> context.verifyPushCount(label = kindCase.label, exactly = 0) }
        }

        test("TC-28a7ff40-be46-4362-a4de-ddf85ceba185 스물다섯 종류 모두 대기하면 스물다섯 종류 모두 요청한다") {
            val context = kindContext(pendingCountMap = kindCaseList.associate { kindCase -> kindCase.label to 1 })

            context.subject.doWork()

            kindCaseList.forEach { kindCase -> context.verifyPushCount(label = kindCase.label, exactly = 1) }
        }

        val independentLabelList = listOf(TAG, PLACE, WEB, CONTACT, MUSIC, QR, CHECKLIST, DDAY, ROUTINE)
        independentLabelList.forEach { delayedLabel ->
            test("TC-d02e1fe4-3710-497f-b721-5bd09e834ad1 $delayedLabel 업로드가 지연되어도 나머지 여덟 종류의 첫 요청이 먼저 시작된다") {
                runTest {
                    val context = kindContext(pendingCountMap = independentLabelList.associateWith { 1 })
                    val eventList = mutableListOf<String>()
                    independentLabelList.forEach { label ->
                        coEvery { kindCase(label = label).push(this, context) } coAnswers {
                            eventList += "start:$label"
                            if (label == delayedLabel) delay(PUSH_DELAY)
                            eventList += "end:$label"
                        }
                    }

                    context.subject.doWork()

                    val delayedEndIndex = eventList.indexOf("end:$delayedLabel")
                    independentLabelList
                        .filterNot { label -> label == delayedLabel }
                        .filterNot { label -> setOf(delayedLabel, label) == setOf(TAG, DDAY) }
                        .forEach { label -> (eventList.indexOf("start:$label") < delayedEndIndex) shouldBe true }
                }
            }
        }

        test("TC-bb1f2746-1f2d-465a-8da5-35cff756be8c 태그 묶음이 실패하면 이후 태그와 메모, 디데이, 열세 종류의 연결을 모두 시도하지 않는다") {
            val linkLabelList = listOf(MEMO_TAG, MEMO_PLACE, MEMO_WEB, MEMO_CONTACT, TAG_LINK) + entityTagLabelMap.keys
            val context =
                kindContext(
                    pendingCountMap = mapOf(TAG to 201, PLACE to 1, WEB to 1, CONTACT to 1, MUSIC to 1, QR to 1, CHECKLIST to 1, DDAY to 1, ROUTINE to 1, MEMO to 1) + linkLabelList.associateWith { 1 },
                )
            val failure = TestException(Arb.string().next())
            val tagRequestSizeList = context.recordPush(kindCase = kindCase(label = TAG), failingRequestNumber = 2, failure = failure)

            val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

            actual.message shouldBe failure.message
            tagRequestSizeList shouldContainExactly listOf(100, 100)
            context.verifyPushCount(label = MEMO, exactly = 0)
            context.verifyPushCount(label = DDAY, exactly = 0)
            linkLabelList.forEach { label -> context.verifyPushCount(label = label, exactly = 0) }
        }

        test("TC-de4069c2-e7bb-4e76-b57a-4a67d557b007 메모 묶음이 실패하면 이후 메모와 메모를 기다리는 네 종류의 연결을 시도하지 않는다") {
            val memoLinkLabelList = listOf(MEMO_TAG, MEMO_PLACE, MEMO_WEB, MEMO_CONTACT)
            val context =
                kindContext(
                    pendingCountMap = mapOf(TAG to 1, PLACE to 1, WEB to 1, CONTACT to 1, MEMO to 201) + memoLinkLabelList.associateWith { 1 },
                )
            val failure = TestException(Arb.string().next())
            val memoRequestSizeList = context.recordPush(kindCase = kindCase(label = MEMO), failingRequestNumber = 2, failure = failure)

            val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

            actual.message shouldBe failure.message
            memoRequestSizeList shouldContainExactly listOf(100, 100)
            memoLinkLabelList.forEach { label -> context.verifyPushCount(label = label, exactly = 0) }
        }

        test("TC-8d545576-a91d-40e3-9faa-e18821fa4c27 장소 묶음이 실패하면 장소를 기다리는 연결만 시도하지 않고 나머지는 업로드한다") {
            val context =
                kindContext(
                    pendingCountMap =
                        mapOf(TAG to 1, PLACE to 201, MEMO to 1, MEMO_TAG to 1, TAG_LINK to 1, MEMO_PLACE to 1, PLACE_TAG to 1),
                )
            val failure = TestException(Arb.string().next())
            val placeRequestSizeList = context.recordPush(kindCase = kindCase(label = PLACE), failingRequestNumber = 2, failure = failure)

            val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

            actual.message shouldBe failure.message
            placeRequestSizeList shouldContainExactly listOf(100, 100)
            context.verifyPushCount(label = MEMO_PLACE, exactly = 0)
            context.verifyPushCount(label = PLACE_TAG, exactly = 0)
            listOf(TAG, MEMO, MEMO_TAG, TAG_LINK).forEach { label -> context.verifyPushCount(label = label, exactly = 1) }
        }

        listOf(
            WEB to listOf(MEMO_WEB, WEB_TAG),
            CONTACT to listOf(MEMO_CONTACT, CONTACT_TAG),
        ).forEach { (failingLabel, waitingLabelList) ->
            test("TC-98a227dd-770f-4c9a-9c31-1602b3c77614 $failingLabel 묶음이 실패하면 $failingLabel 을 기다리는 연결을 시도하지 않는다") {
                val context =
                    kindContext(
                        pendingCountMap = mapOf(TAG to 1, MEMO to 1, failingLabel to 201) + waitingLabelList.associateWith { 1 },
                    )
                val failure = TestException(Arb.string().next())
                val requestSizeList =
                    context.recordPush(kindCase = kindCase(label = failingLabel), failingRequestNumber = 2, failure = failure)

                val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

                actual.message shouldBe failure.message
                requestSizeList shouldContainExactly listOf(100, 100)
                waitingLabelList.forEach { label -> context.verifyPushCount(label = label, exactly = 0) }
                context.verifyPushCount(label = TAG, exactly = 1)
                context.verifyPushCount(label = MEMO, exactly = 1)
            }
        }

        test("TC-4883afb2-10a2-4f67-a825-933299a7197a TC-38d5d054-84c2-42b1-a9bf-75572a81a394 체크리스트 묶음이 실패하면 체크 항목과 체크리스트·태그 연결을 시도하지 않고 태그와 QR은 업로드한다") {
            val context = kindContext(pendingCountMap = mapOf(CHECKLIST to 201, CHECKLIST_ITEM to 1, CHECKLIST_TAG to 1, QR to 1, TAG to 1))
            val failure = TestException(Arb.string().next())
            val requestSizeList =
                context.recordPush(kindCase = kindCase(label = CHECKLIST), failingRequestNumber = 2, failure = failure)

            val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

            actual.message shouldBe failure.message
            requestSizeList shouldContainExactly listOf(100, 100)
            context.verifyPushCount(label = CHECKLIST_ITEM, exactly = 0)
            context.verifyPushCount(label = CHECKLIST_TAG, exactly = 0)
            context.verifyPushCount(label = QR, exactly = 1)
            context.verifyPushCount(label = TAG, exactly = 1)
            context.verifyNoPull()
        }

        listOf(
            MUSIC to listOf(MUSIC_TAG),
            QR to listOf(QR_TAG),
            DDAY to listOf(DDAY_TAG),
            ROUTINE to listOf(ROUTINE_TAG, ROUTINE_RECORD),
        ).forEach { (failingLabel, waitingLabelList) ->
            test("TC-bbb82d9b-1756-4aac-8be5-71f1e3903825 $failingLabel 묶음이 실패하면 $failingLabel 과 태그의 연결을 시도하지 않고 태그와 연락처는 업로드한다") {
                val context =
                    kindContext(
                        pendingCountMap = mapOf(TAG to 1, CONTACT to 1, failingLabel to 201) + waitingLabelList.associateWith { 1 },
                    )
                val failure = TestException(Arb.string().next())
                val requestSizeList =
                    context.recordPush(kindCase = kindCase(label = failingLabel), failingRequestNumber = 2, failure = failure)

                val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

                actual.message shouldBe failure.message
                requestSizeList shouldContainExactly listOf(100, 100)
                waitingLabelList.forEach { label -> context.verifyPushCount(label = label, exactly = 0) }
                context.verifyPushCount(label = TAG, exactly = 1)
                context.verifyPushCount(label = CONTACT, exactly = 1)
                context.verifyNoPull()
            }
        }

        listOf(
            PLACE to listOf(TAG),
            TAG to listOf(ROUTINE, ROUTINE_RECORD),
            ROUTINE to listOf(TAG, PLACE, WEB, CONTACT, MUSIC, QR, CHECKLIST, CHECKLIST_ITEM, DDAY),
            ROUTINE_RECORD to listOf(ROUTINE_TAG),
            ROUTINE_TAG to listOf(ROUTINE_RECORD),
            DDAY to listOf(TAG, PLACE, WEB, CONTACT, MUSIC, QR, CHECKLIST, CHECKLIST_ITEM),
            MUSIC to listOf(TAG, PLACE, WEB, CONTACT),
            MEMO_PLACE to listOf(MEMO_TAG),
            MEMO_WEB to listOf(MEMO_TAG, MEMO_PLACE),
            MEMO_CONTACT to listOf(MEMO_TAG, MEMO_PLACE, MEMO_WEB),
            MEMO to listOf(WEB_TAG, PLACE_TAG, CONTACT_TAG, CHECKLIST_TAG, MUSIC_TAG, QR_TAG, DDAY_TAG, ROUTINE_TAG),
            MEMO_CONTACT to listOf(CONTACT_TAG),
            CONTACT_TAG to listOf(MEMO_CONTACT),
            CHECKLIST_ITEM to listOf(CHECKLIST_TAG),
            CHECKLIST_TAG to listOf(CHECKLIST_ITEM),
            WEB_TAG to listOf(PLACE_TAG),
            PLACE_TAG to listOf(WEB_TAG),
            CONTACT_TAG to listOf(PLACE_TAG),
            CHECKLIST_TAG to listOf(PLACE_TAG),
            MUSIC_TAG to listOf(PLACE_TAG),
            QR_TAG to listOf(PLACE_TAG),
            DDAY_TAG to listOf(PLACE_TAG),
            ROUTINE_TAG to listOf(PLACE_TAG),
        ).forEach { (failingLabel, continuingLabelList) ->
            test("TC-38d5d054-84c2-42b1-a9bf-75572a81a394 $failingLabel 묶음이 실패해도 ${continuingLabelList.joinToString()} 은 끝까지 업로드한다") {
                val prerequisiteCountMap = mapOf(TAG to 1, PLACE to 1, WEB to 1, CONTACT to 1, MUSIC to 1, QR to 1, CHECKLIST to 1, DDAY to 1, ROUTINE to 1, MEMO to 1)
                val context =
                    kindContext(
                        pendingCountMap = prerequisiteCountMap + continuingLabelList.associateWith { 201 } + (failingLabel to 201),
                    )
                val failure = TestException(Arb.string().next())
                val failingRequestSizeList =
                    context.recordPush(kindCase = kindCase(label = failingLabel), failingRequestNumber = 2, failure = failure)

                val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

                actual.message shouldBe failure.message
                failingRequestSizeList shouldContainExactly listOf(100, 100)
                continuingLabelList.forEach { label -> context.verifyPushCount(label = label, exactly = 3) }
                context.verifyNoPull()
            }
        }

        test("TC-674eebce-610c-4b46-8dce-79aef5252327 체크 항목은 체크리스트 업로드가 모두 끝난 뒤에 업로드를 시작한다") {
            runTest {
                val context = kindContext(pendingCountMap = mapOf(CHECKLIST to 1, CHECKLIST_ITEM to 1))
                val eventList = mutableListOf<String>()
                coEvery { kindCase(label = CHECKLIST).push(this, context) } coAnswers {
                    delay(PUSH_DELAY)
                    eventList += "end:$CHECKLIST"
                }
                coEvery { kindCase(label = CHECKLIST_ITEM).push(this, context) } coAnswers {
                    eventList += "start:$CHECKLIST_ITEM"
                }

                context.subject.doWork()

                eventList shouldContainExactly listOf("end:$CHECKLIST", "start:$CHECKLIST_ITEM")
            }
        }

        test("TC-3902db0b-13a5-4b5c-9d0d-2953c81702eb 한 묶음이 실패해도 앞서 성공한 묶음의 대기 해제만 남고 되돌리지 않는다") {
            val tagList = tags(size = 201)
            val context = context(tagList = tagList)
            val failure = TestException(Arb.string().next())
            context.recordPush(kindCase = kindCase(label = TAG), failingRequestNumber = 2, failure = failure)

            shouldThrowExactly<TestException> { context.subject.doWork() }

            coVerify(exactly = 1) {
                context.accountTagSyncTransaction.clearPending(accountId = context.accountId, tagList = tagList.take(100))
            }
            confirmVerified(context.accountTagSyncTransaction)
        }

        test("TC-64fcf9ff-6061-4b06-b6df-c6c61179ac5d 메모 업로드가 성공하고 메모와 태그의 연결 업로드가 실패하면 메모의 대기 해제만 유지된다") {
            val tagId = Arb.kotlinUuid().next()
            val primaryTagMemo = memo().copy(primaryTagId = tagId)
            val memoTag = memoTag().copy(memoId = primaryTagMemo.id, tagId = tagId)
            val context = context(memoList = listOf(primaryTagMemo), memoTagList = listOf(memoTag))
            val failure = TestException(Arb.string().next())
            coEvery { context.memoTagRemoteDataSource.push(any()) } throws failure

            val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

            actual.message shouldBe failure.message
            coVerify(exactly = 1) {
                context.accountMemoSyncTransaction.clearPending(accountId = context.accountId, memoList = listOf(primaryTagMemo))
            }
            coVerify(exactly = 0) { context.accountMemoTagSyncTransaction.clearPending(any(), any()) }
            context.verifyNoPull()
        }

        test("TC-7b5ce34d-946d-4b44-996b-d3ecf46290d5 계정 확인이 실패해도 오류 보고는 남지 않는다") {
            val failure = TestException(Arb.string().next())
            val context =
                kindContext(pendingCountMap = mapOf(TAG to 1, MEMO to 1))
                    .copy(getAccountUseCase = accountFailureUseCase(failure = failure))
            val reportList = recordCrashlyticsLog()

            val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

            actual.message shouldBe failure.message
            reportList.shouldBeEmpty()
            kindCaseList.forEach { kindCase -> context.verifyPushCount(label = kindCase.label, exactly = 0) }
            context.verifyNoPull()
        }

        kindCaseList.forEach { kindCase ->
            test("TC-93f39ef0-82c2-433f-9711-df1f20a51b65 ${kindCase.label} 업로드가 실패하면 대기 해제와 내려받기 없이 동기화가 실패한다") {
                val context = kindContext(pendingCountMap = mapOf(kindCase.label to 1))
                val failure = TestException(Arb.string().next())
                coEvery { kindCase.push(this, context) } throws failure

                val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

                actual.message shouldBe failure.message
                coVerify(exactly = 0) { kindCase.clearPending(this, context) }
                coVerify(exactly = 0) { kindCase.upsert(this, context) }
                context.verifyNoPull()
            }

            test("TC-cce8783a-21bb-4316-bdb7-74d4d2fe8853 ${kindCase.label}의 기록된 순번이 없으면 가장 작은 내려받기 위치로 첫 묶음을 요청한다") {
                val context = kindContext(pendingCountMap = emptyMap())

                context.subject.doWork()

                coVerify(exactly = 1) { kindCase.pull(this, context, 0L) }
            }

            test("TC-c368908b-b191-4ceb-9b5d-e82025cf6da8 내려받은 ${kindCase.label}의 전체 상태와 서버 변경 순번을 기기 저장에 담는다") {
                val context = kindContext(pendingCountMap = emptyMap())
                val (pullList, localList) = kindCase.pulls(listOf(4L, 9L))
                val savedList = mutableListOf<Pair<List<Any>, Long>>()
                coEvery { kindCase.pull(this, context, 0L) } returns pullList
                coEvery { kindCase.pull(this, context, 9L) } returns emptyList()
                coEvery { kindCase.upsert(this, context) } coAnswers {
                    savedList += arg<List<Any>>(kindCase.listArgIndex) to arg<Long>(kindCase.listArgIndex + 1)
                }

                context.subject.doWork()

                savedList shouldContainExactly listOf(localList to 9L)
            }

            test("TC-d6ad6c31-e1e9-435a-ab90-64a6c654d457 ${kindCase.label} 내려받기가 지연되어도 업로드가 끝난 뒤 나머지 스물네 종류의 첫 내려받기를 먼저 시작한다") {
                runTest {
                    val context = kindContext(pendingCountMap = kindCaseList.associate { other -> other.label to 1 })
                    val eventList = mutableListOf<String>()
                    kindCaseList.forEach { other ->
                        coEvery { other.push(this, context) } coAnswers { eventList += "pushEnd:${other.label}" }
                        coEvery { other.pull(this, context, 0L) } coAnswers {
                            eventList += "pullStart:${other.label}"
                            if (other.label == kindCase.label) delay(PULL_DELAY)
                            eventList += "pullEnd:${other.label}"
                            emptyList()
                        }
                    }

                    context.subject.doWork()

                    val lastPushEndIndex = eventList.indexOfLast { event -> event.startsWith("pushEnd:") }
                    val firstPullStartIndex = eventList.indexOfFirst { event -> event.startsWith("pullStart:") }
                    (lastPushEndIndex < firstPullStartIndex) shouldBe true
                    val delayedEndIndex = eventList.indexOf("pullEnd:${kindCase.label}")
                    kindCaseList
                        .filterNot { other -> other.label == kindCase.label }
                        .forEach { other -> (eventList.indexOf("pullStart:${other.label}") in 0 until delayedEndIndex) shouldBe true }
                }
            }

            test("TC-319f896c-9872-4455-b4d1-a91dc09e1e9b ${kindCase.label} 내려받기가 실패해도 나머지 스물네 종류는 빈 응답까지 내려받아 반영하고 위치가 전진한다") {
                val context = kindContext(pendingCountMap = emptyMap())
                val failure = TestException(Arb.string().next())
                val otherKindCaseList = kindCaseList.filterNot { other -> other.label == kindCase.label }
                coEvery { kindCase.pull(this, context, any()) } throws failure
                val expectedSaveMap =
                    otherKindCaseList.associate { other ->
                        val (firstPullList, firstLocalList) = other.pulls(listOf(FIRST_PAGE_USN))
                        val (secondPullList, secondLocalList) = other.pulls(listOf(SECOND_PAGE_USN))
                        coEvery { other.pull(this, context, 0L) } returns firstPullList
                        coEvery { other.pull(this, context, FIRST_PAGE_USN) } returns secondPullList
                        coEvery { other.pull(this, context, SECOND_PAGE_USN) } returns emptyList()
                        other.label to listOf(firstLocalList to FIRST_PAGE_USN, secondLocalList to SECOND_PAGE_USN)
                    }
                val savedMap = otherKindCaseList.associate { other -> other.label to mutableListOf<Pair<List<Any>, Long>>() }
                otherKindCaseList.forEach { other ->
                    coEvery { other.upsert(this, context) } coAnswers {
                        savedMap.getValue(other.label) += arg<List<Any>>(other.listArgIndex) to arg<Long>(other.listArgIndex + 1)
                    }
                }

                shouldThrowExactly<TestException> { context.subject.doWork() }

                savedMap shouldBe expectedSaveMap
                coVerify(exactly = 0) { kindCase.upsert(this, context) }
            }

            test("TC-51b016e3-825d-4ef5-9968-ecbf31b4c8a4 ${kindCase.label} 내려받기가 실패하면 나머지 종류의 내려받기가 끝난 뒤 동기화가 실패한다") {
                val context = kindContext(pendingCountMap = emptyMap())
                val failure = TestException(Arb.string().next())
                coEvery { kindCase.pull(this, context, any()) } throws failure

                val actual = shouldThrowExactly<TestException> { context.subject.doWork() }

                actual.message shouldBe failure.message
                kindCaseList
                    .filterNot { other -> other.label == kindCase.label }
                    .forEach { other -> coVerify(exactly = 1) { other.pull(this, context, 0L) } }
            }
        }
    })

private fun accountFailureUseCase(failure: Throwable): GetAccountUseCase {
    val useCase = mockk<GetAccountUseCase>()
    every { useCase() } returns flowOf(Result.failure(failure))
    return useCase
}
