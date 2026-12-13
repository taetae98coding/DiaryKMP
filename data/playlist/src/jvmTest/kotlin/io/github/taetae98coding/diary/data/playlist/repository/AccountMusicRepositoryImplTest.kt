package io.github.taetae98coding.diary.data.playlist.repository

import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.PagingSource
import io.github.taetae98coding.diary.core.data.testing.music.musicLocalEntity
import io.github.taetae98coding.diary.core.database.api.entitytag.entity.EntityTagLocalEntity
import io.github.taetae98coding.diary.core.database.api.list.entity.ListSortLocalEntity
import io.github.taetae98coding.diary.core.database.api.music.datasource.AccountMusicLocalDataSource
import io.github.taetae98coding.diary.core.database.api.music.entity.MusicLocalEntity
import io.github.taetae98coding.diary.core.database.api.music.transaction.AccountMusicTransaction
import io.github.taetae98coding.diary.core.model.account.Account
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.playlist.Music
import io.github.taetae98coding.diary.core.model.playlist.MusicDetail
import io.github.taetae98coding.diary.core.testing.account.accountUser
import io.github.taetae98coding.diary.core.testing.playlist.music
import io.github.taetae98coding.diary.core.testing.playlist.musicDetail
import io.github.taetae98coding.diary.data.playlist.mapper.toDomain
import io.github.taetae98coding.diary.data.playlist.mapper.toLocal
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

class AccountMusicRepositoryImplTest :
    FunSpec({
        test("TC-9e2caabc-7aa9-4a87-9a2e-56b004a54b92 TC-1bf49291-9657-4a44-827b-0aac90193924 고른 태그와의 연결을 새 곡과 같은 저장 작업에 담는다") {
            val account = Arb.accountUser().next()
            val music = music()
            val tagIdSet = List(2) { Arb.kotlinUuid().next() }.toSet()
            val transaction = mockk<AccountMusicTransaction>(relaxed = true)
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = mockk(), accountMusicTransaction = transaction)

            repository.upsert(account = account, music = music, tagIdSet = tagIdSet)

            val expected =
                tagIdSet.map { tagId ->
                    EntityTagLocalEntity(
                        entityId = music.id,
                        tagId = tagId,
                        isDeleted = false,
                        updatedAt = music.updatedAt,
                        createdAt = music.createdAt,
                    )
                }
            coVerify(exactly = 1) {
                transaction.upsert(accountId = account.id, musicList = listOf(music.toLocal()), musicTagList = expected)
            }
        }

        test("TC-ac78be66-5451-4c54-931a-4eea0f82ea47 곡을 현재 계정 식별자와 로컬 모델로 변환해 로컬 저장소에 저장한다") {
            val account = Arb.accountUser().next()
            val music = music()
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            coEvery { transaction.upsert(accountId = account.id, musicList = listOf(music.toLocal()), musicTagList = emptyList()) } just Runs
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            repository.upsert(account = account, music = music, tagIdSet = emptySet())

            coVerify(exactly = 1) {
                transaction.upsert(accountId = account.id, musicList = listOf(music.toLocal()), musicTagList = emptyList())
            }
        }

        test("TC-9ff7cfb6-4805-4bd7-b69a-f1f1539d8486 기기 저장이 실패하면 추가를 성공으로 다루지 않고 실패를 전달한다") {
            val account = Arb.accountUser().next()
            val music = music()
            val throwable = IllegalStateException(Arb.string().next())
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            coEvery { transaction.upsert(accountId = account.id, musicList = listOf(music.toLocal()), musicTagList = emptyList()) } throws throwable
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            shouldThrow<IllegalStateException> {
                repository.upsert(account = account, music = music, tagIdSet = emptySet())
            } shouldBeSameInstanceAs throwable
        }

        test("TC-1a847dc7-92fd-483a-a6bc-eeba8625c49c 곡 목록 페이지 조회는 현재 계정의 로컬 곡을 도메인 모델로 변환해 전달한다") {
            val account = Arb.accountUser().next()
            val localMusicList = List(2) { localMusic() }
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            every { localDataSource.page(accountId = account.id, sort = ListSortLocalEntity.TITLE) } returns pagingSource(localMusicList)
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            repository.page(account = account, sort = ListSort.TITLE).first().items() shouldBe localMusicList.map { local -> local.toDomain() }
        }

        test("TC-66ff67f8-7cbd-44e2-a629-4e277f6c8ff1 TC-4fe4f273-cd64-44e6-abba-86f8a48527c6 대상 곡 조회는 현재 계정 기준으로 로컬 저장소만 사용한다") {
            val account = Arb.accountUser().next()
            val localMusic = localMusic()
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            every { localDataSource.find(accountId = account.id, musicId = localMusic.id) } returns flowOf(localMusic)
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            repository.find(account = account, musicId = localMusic.id).first() shouldBe localMusic.toDomain()
        }

        test("TC-66ff67f8-7cbd-44e2-a629-4e277f6c8ff1 조회되는 로컬 곡이 없으면 없음을 전달한다") {
            val account = Arb.accountUser().next()
            val musicId = Uuid.random()
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            every { localDataSource.find(accountId = account.id, musicId = musicId) } returns flowOf(null)
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            repository.find(account = account, musicId = musicId).first() shouldBe null
        }

        test("TC-393c5421-cb22-450f-b102-c98a17e85378 수정은 현재 계정 식별자와 로컬 모델로 변환해 반영한다") {
            val account = Arb.accountUser().next()
            val musicId = Uuid.random()
            val detail = Arb.musicDetail().next()
            val updatedAt = Arb.secondPrecisionInstant().next()
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            coEvery {
                transaction.updateDetail(accountId = account.id, musicId = musicId, detail = detail.toLocal(), updatedAt = updatedAt)
            } returns 1
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            repository.updateDetail(account = account, musicId = musicId, detail = detail, updatedAt = updatedAt) shouldBe 1
        }

        test("TC-ada1aa84-9a6e-4ccb-b510-03a7a59bdf13 삭제는 삭제 여부와 수정 시각만 반영한다") {
            val account = Arb.accountUser().next()
            val musicId = Uuid.random()
            val updatedAt = Arb.secondPrecisionInstant().next()
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            coEvery {
                transaction.updateDeleted(accountId = account.id, musicId = musicId, isDeleted = true, updatedAt = updatedAt)
            } returns 1
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            repository.updateDeleted(account = account, musicId = musicId, isDeleted = true, updatedAt = updatedAt) shouldBe 1

            coVerify(exactly = 0) { transaction.upsert(accountId = any(), musicList = any(), musicTagList = any()) }
        }

        test("TC-f54d0402-0b9e-4aa6-973f-29ef980b4e07 로컬 수정이 실패하면 실패를 그대로 전파한다") {
            val account = Arb.accountUser().next()
            val throwable = IllegalStateException(Arb.string().next())
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            coEvery {
                transaction.updateDetail(accountId = any(), musicId = any(), detail = any(), updatedAt = any())
            } throws throwable
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            shouldThrow<IllegalStateException> {
                repository.updateDetail(
                    account = account,
                    musicId = Uuid.random(),
                    detail = Arb.musicDetail().next(),
                    updatedAt = Arb.secondPrecisionInstant().next(),
                )
            } shouldBeSameInstanceAs throwable
        }

        test("TC-bef95943-2950-4781-affc-6ac642c55d5e 선택한 정렬을 로컬 정렬로 변환해 조회한다") {
            val account = Arb.accountUser().next()
            val localMusicList = List(2) { localMusic() }
            val localDataSource = mockk<AccountMusicLocalDataSource>()
            val transaction = mockk<AccountMusicTransaction>()
            every {
                localDataSource.page(accountId = account.id, sort = ListSortLocalEntity.RECENTLY_UPDATED)
            } returns pagingSource(localMusicList)
            val repository = AccountMusicRepositoryImpl(accountMusicLocalDataSource = localDataSource, accountMusicTransaction = transaction)

            repository.page(account = account, sort = ListSort.RECENTLY_UPDATED).first().items() shouldBe
                localMusicList.map { local -> local.toDomain() }
        }
    }) {
    public companion object {
        private fun music(): Music =
            Arb
                .music()
                .next()
                .copy(
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun localMusic(): MusicLocalEntity =
            Arb
                .musicLocalEntity()
                .next()
                .copy(
                    updatedAt = Arb.secondPrecisionInstant().next(),
                    createdAt = Arb.secondPrecisionInstant().next(),
                )

        private fun pagingSource(musicList: List<MusicLocalEntity>): PagingSource<Int, MusicLocalEntity> =
            mockk(relaxed = true) {
                coEvery { load(any()) } returns
                    PagingSource.LoadResult.Page(
                        data = musicList,
                        prevKey = null,
                        nextKey = null,
                    )
            }

        private suspend fun <T : Any> PagingData<T>.items(): List<T> =
            coroutineScope {
                val presenter =
                    object : PagingDataPresenter<T>(mainContext = coroutineContext) {
                        override suspend fun presentPagingDataEvent(event: PagingDataEvent<T>) = Unit
                    }
                val collection = launch { presenter.collectFrom(this@items) }

                presenter.loadStateFlow
                    .filterNotNull()
                    .first { loadStates -> loadStates.refresh is LoadState.NotLoading }
                val result = presenter.snapshot().items

                collection.cancelAndJoin()
                result
            }
    }
}
