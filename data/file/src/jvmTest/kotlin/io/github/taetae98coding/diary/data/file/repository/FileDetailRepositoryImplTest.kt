@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.data.file.repository

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.data.testing.file.fileRemoteEntity
import io.github.taetae98coding.diary.core.datastore.api.setting.datasource.LegacyFileDownloadSettingLocalDataSource
import io.github.taetae98coding.diary.core.file.api.datasource.FileDownloadLocalDataSource
import io.github.taetae98coding.diary.core.model.file.DiaryFileDetail
import io.github.taetae98coding.diary.core.network.api.file.datasource.FileRemoteDataSource
import io.github.taetae98coding.diary.core.network.api.file.entity.FileRemoteEntity
import io.github.taetae98coding.diary.core.network.api.file.exception.FileNotFoundRemoteException
import io.github.taetae98coding.diary.core.testing.file.diaryFile
import io.github.taetae98coding.diary.core.testing.file.diaryFileDetail
import io.github.taetae98coding.diary.core.testing.file.downloadedFile
import io.github.taetae98coding.diary.data.file.update.FileUpdateHolder
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.RawSink
import kotlin.uuid.Uuid

class FileDetailRepositoryImplTest :
    FunSpec({
        test("TC-2209b4c9-9d1b-41ca-a863-6c755564b60c 파일 정보를 식별자로 한 번 요청하고 받은 정보를 쓰며, 실패하면 다시 요청하지 않는다") {
            val id = Arb.kotlinUuid().next()
            val remoteFile = Arb.fileRemoteEntity().next()
            val fileRemoteDataSource = mockk<FileRemoteDataSource>()
            coEvery { fileRemoteDataSource.read(id = id) } returns remoteFile
            val repository = repository(fileRemoteDataSource = fileRemoteDataSource)

            val file = repository.fetch(id = id)

            file.id shouldBe remoteFile.id
            file.name shouldBe remoteFile.name
            file.title shouldBe remoteFile.title
            file.description shouldBe remoteFile.description
            file.mimeType shouldBe remoteFile.mimeType
            file.size shouldBe remoteFile.size
            file.createdAt shouldBe remoteFile.createdAt

            listOf(FileNotFoundRemoteException(), IllegalStateException("server")).forEach { exception ->
                val failingDataSource = mockk<FileRemoteDataSource>()
                coEvery { failingDataSource.read(id = id) } throws exception

                shouldThrow<Exception> { repository(fileRemoteDataSource = failingDataSource).fetch(id = id) }
                coVerify(exactly = 1) { failingDataSource.read(id = id) }
            }
        }

        test("TC-cd6be59f-06d7-4587-ab0a-6668ae6dd1f4 정보 고치기는 식별자와 세 값을 함께 보내고, 실패해도 다시 요청하지 않는다") {
            val id = Arb.kotlinUuid().next()
            val detail = Arb.diaryFileDetail().next()
            val remoteFile = Arb.fileRemoteEntity().next()
            val fileRemoteDataSource = mockk<FileRemoteDataSource>()
            coEvery { fileRemoteDataSource.update(id = id, name = detail.name, title = detail.title, description = detail.description) } returns remoteFile

            repository(fileRemoteDataSource = fileRemoteDataSource).updateDetail(id = id, detail = detail).title shouldBe remoteFile.title

            listOf(FileNotFoundRemoteException(), IllegalStateException("bad request")).forEach { exception ->
                val failingDataSource = mockk<FileRemoteDataSource>()
                coEvery { failingDataSource.update(id = any(), name = any(), title = any(), description = any()) } throws exception
                val updateHolder = FileUpdateHolder()

                shouldThrow<Exception> { repository(fileRemoteDataSource = failingDataSource, fileUpdateHolder = updateHolder).updateDetail(id = id, detail = detail) }::class shouldBe exception::class
                coVerify(exactly = 1) { failingDataSource.update(id = any(), name = any(), title = any(), description = any()) }
                updateHolder.updated.test { awaitItem().shouldBeEmpty() }
            }
        }

        test("TC-a0caa690-b9a5-4d42-b816-abe69de1e0a4 TC-7062b208-3784-4e82-b622-75fc8ac830db 고친 정보는 목록을 다시 요청하지 않고 같은 파일에만 덧씌워진다") {
            runTest {
                val fileA = Arb.fileRemoteEntity().next()
                val fileB = Arb.fileRemoteEntity().next()
                val newTitle = Arb.nonBlankString().next()
                val newName = Arb.nonBlankString().next()
                val updatedA = fileA.copy(title = newTitle, name = newName)
                val fileRemoteDataSource = mockk<FileRemoteDataSource>()
                coEvery { fileRemoteDataSource.readList(cursor = null, size = 20) } returns listOf(fileA, fileB)
                coEvery { fileRemoteDataSource.update(id = fileA.id, name = any(), title = any(), description = any()) } returns updatedA
                val updateHolder = FileUpdateHolder()
                val repository = repository(fileRemoteDataSource = fileRemoteDataSource, fileUpdateHolder = updateHolder)
                val listRepository = listRepository(fileRemoteDataSource = fileRemoteDataSource, fileUpdateHolder = updateHolder)

                listRepository.page().asSnapshot()
                repository.updateDetail(id = fileA.id, detail = DiaryFileDetail(name = newName, title = newTitle, description = fileA.description))

                repository.getUpdated().test {
                    val updated = awaitItem()

                    updated.keys shouldBe setOf(fileA.id)
                    updated.getValue(fileA.id).title shouldBe newTitle
                    updated.getValue(fileA.id).name shouldBe newName
                }
                coVerify(exactly = 1) { fileRemoteDataSource.readList(cursor = any(), size = any()) }
            }
        }

        test("TC-44fcf1ca-d962-4253-9a4a-e633d0d1588c 고친 뒤 목록을 처음부터 다시 불러오면 서버가 돌려준 값을 쓴다") {
            runTest {
                val file = Arb.fileRemoteEntity().next()
                val editedTitle = Arb.nonBlankString().next()
                val fromOtherDevice = file.copy(title = editedTitle + Arb.nonBlankString().next())
                val fileRemoteDataSource = mockk<FileRemoteDataSource>()
                coEvery { fileRemoteDataSource.readList(cursor = null, size = 20) } returns listOf(file) andThen listOf(fromOtherDevice)
                coEvery { fileRemoteDataSource.update(id = file.id, name = any(), title = any(), description = any()) } returns file.copy(title = editedTitle)
                val updateHolder = FileUpdateHolder()
                val repository = repository(fileRemoteDataSource = fileRemoteDataSource, fileUpdateHolder = updateHolder)
                val listRepository = listRepository(fileRemoteDataSource = fileRemoteDataSource, fileUpdateHolder = updateHolder)

                val snapshot =
                    listRepository.page().asSnapshot {
                        repository.updateDetail(id = file.id, detail = DiaryFileDetail(name = file.name, title = editedTitle, description = file.description))
                        refresh()
                    }

                snapshot.single().title shouldBe fromOtherDevice.title
                repository.getUpdated().test { awaitItem().shouldBeEmpty() }
            }
        }

        test("TC-ffb0da50-6a2d-44a0-968e-5fcea114d1b9 결과를 받기 전에 그만둔 수정은 목록에 덧씌워지지 않는다") {
            runTest {
                val file = Arb.fileRemoteEntity().next()
                val response = CompletableDeferred<FileRemoteEntity>()
                val fileRemoteDataSource = mockk<FileRemoteDataSource>()
                coEvery { fileRemoteDataSource.update(id = file.id, name = any(), title = any(), description = any()) } coAnswers { response.await() }
                val repository = repository(fileRemoteDataSource = fileRemoteDataSource)

                val job = launch { repository.updateDetail(id = file.id, detail = Arb.diaryFileDetail().next()) }
                runCurrent()
                job.cancelAndJoin()
                response.complete(file.copy(title = Arb.nonBlankString().next(), name = Arb.nonBlankString().next()))
                runCurrent()

                coVerify(exactly = 1) { fileRemoteDataSource.update(id = file.id, name = any(), title = any(), description = any()) }
                repository.getUpdated().test { awaitItem().shouldBeEmpty() }
            }
        }

        test("고치기 전에 시작한 불러오기가 그 파일을 받아 와도 고친 정보를 걷지 않는다") {
            val holder = FileUpdateHolder()
            val file = Arb.diaryFile().next()
            val loadStartVersion = holder.currentVersion()

            holder.put(file = file)
            holder.onLoaded(idSet = setOf(file.id), loadStartVersion = loadStartVersion)

            holder.updated.test { awaitItem().keys shouldBe setOf(file.id) }
        }

        test("TC-c8dace87-717c-4c9c-a6af-7c9edef184b1 내려받기는 그 파일의 식별자로 받는 내용을 요청해 앱 임시 공간에 쓴다") {
            val id = Arb.kotlinUuid().next()
            val downloaded = Arb.downloadedFile().next()
            val name = downloaded.name
            val sink = mockk<RawSink>()
            val fileRemoteDataSource = mockk<FileRemoteDataSource>(relaxUnitFun = true)
            val fileDownloadLocalDataSource = mockk<FileDownloadLocalDataSource>(relaxUnitFun = true)
            val write = slot<suspend (RawSink) -> Unit>()
            coEvery { fileDownloadLocalDataSource.saveTemporary(name = name, write = capture(write)) } coAnswers {
                write.captured(sink)
                downloaded
            }
            val repository = repository(fileRemoteDataSource = fileRemoteDataSource, fileDownloadLocalDataSource = fileDownloadLocalDataSource)

            repository.download(id = id, name = name) shouldBe downloaded
            coVerify(exactly = 1) { fileRemoteDataSource.download(id = id, sink = sink) }
        }

        test("TC-c40f1e1c-ff6c-4862-89b6-b6f3cf0121ae TC-2466fab5-57fd-4c44-8264-f754b5ee9bed 내려받기를 시작하면 받기 전에 남은 임시 파일과 이전 버전의 다운로드 위치 설정을 지운다") {
            val fileDownloadLocalDataSource = mockk<FileDownloadLocalDataSource>(relaxUnitFun = true)
            coEvery { fileDownloadLocalDataSource.saveTemporary(name = any(), write = any()) } returns Arb.downloadedFile().next()
            val legacyFileDownloadSettingLocalDataSource = mockk<LegacyFileDownloadSettingLocalDataSource>(relaxUnitFun = true)
            val repository =
                repository(
                    fileRemoteDataSource = mockk(),
                    fileDownloadLocalDataSource = fileDownloadLocalDataSource,
                    legacyFileDownloadSettingLocalDataSource = legacyFileDownloadSettingLocalDataSource,
                )

            val _ = repository.download(id = Arb.kotlinUuid().next(), name = Arb.nonBlankString().next())

            coVerifyOrder {
                fileDownloadLocalDataSource.clearLeftovers()
                legacyFileDownloadSettingLocalDataSource.delete()
                fileDownloadLocalDataSource.saveTemporary(name = any(), write = any())
            }
        }

        test("TC-eff813ca-20ff-4336-a492-fa49b3a3374e TC-bd547743-fcaa-4315-bc47-4e245b504ba3 서버에서 받지 못하면 그 실패를 그대로 알리고 다시 요청하지 않는다") {
            listOf(FileNotFoundRemoteException(), IllegalStateException("connection")).forEach { exception ->
                val fileRemoteDataSource = mockk<FileRemoteDataSource>()
                coEvery { fileRemoteDataSource.download(id = any(), sink = any()) } throws exception
                val fileDownloadLocalDataSource = mockk<FileDownloadLocalDataSource>(relaxUnitFun = true)
                val write = slot<suspend (RawSink) -> Unit>()
                coEvery { fileDownloadLocalDataSource.saveTemporary(name = any(), write = capture(write)) } coAnswers {
                    write.captured(mockk())
                    Arb.downloadedFile().next()
                }
                val repository = repository(fileRemoteDataSource = fileRemoteDataSource, fileDownloadLocalDataSource = fileDownloadLocalDataSource)

                shouldThrow<Exception> { repository.download(id = Arb.kotlinUuid().next(), name = Arb.nonBlankString().next()) }::class shouldBe exception::class
                coVerify(exactly = 1) { fileRemoteDataSource.download(id = any(), sink = any()) }
            }
        }

        test("TC-d77245dc-0e8e-45b6-87c3-c54b29860c5b TC-272920b8-5136-4bce-acd7-0d380baf9213 받은 파일을 고른 곳에 쓰고, 쓰지 못하면 그 실패를 그대로 알린다") {
            val file = Arb.downloadedFile().next()
            val destination = Arb.nonBlankString().next()
            val fileDownloadLocalDataSource = mockk<FileDownloadLocalDataSource>(relaxUnitFun = true)
            val repository = repository(fileRemoteDataSource = mockk(), fileDownloadLocalDataSource = fileDownloadLocalDataSource)

            repository.upsertDownloaded(file = file, destination = destination)
            coVerify(exactly = 1) { fileDownloadLocalDataSource.copyTemporary(file = file, destination = destination) }

            val exception = IllegalStateException("write")
            coEvery { fileDownloadLocalDataSource.copyTemporary(file = any(), destination = any()) } throws exception

            shouldThrow<IllegalStateException> { repository.upsertDownloaded(file = file, destination = destination) } shouldBe exception
        }

        test("TC-ec0039e1-410e-4183-b31f-39ed1bc37a35 받은 임시 파일 지우기를 앱 임시 공간에 넘긴다") {
            val file = Arb.downloadedFile().next()
            val fileDownloadLocalDataSource = mockk<FileDownloadLocalDataSource>(relaxUnitFun = true)

            repository(fileRemoteDataSource = mockk(), fileDownloadLocalDataSource = fileDownloadLocalDataSource).deleteDownloaded(file = file)

            coVerify(exactly = 1) { fileDownloadLocalDataSource.deleteTemporary(file = file) }
        }
    })

private fun repository(
    fileRemoteDataSource: FileRemoteDataSource,
    fileUpdateHolder: FileUpdateHolder = FileUpdateHolder(),
    fileDownloadLocalDataSource: FileDownloadLocalDataSource = mockk(),
    legacyFileDownloadSettingLocalDataSource: LegacyFileDownloadSettingLocalDataSource = mockk(relaxUnitFun = true),
): FileDetailRepositoryImpl =
    FileDetailRepositoryImpl(
        fileRemoteDataSource = fileRemoteDataSource,
        fileUpdateHolder = fileUpdateHolder,
        fileDownloadLocalDataSource = fileDownloadLocalDataSource,
        legacyFileDownloadSettingLocalDataSource = legacyFileDownloadSettingLocalDataSource,
    )

private fun listRepository(
    fileRemoteDataSource: FileRemoteDataSource,
    fileUpdateHolder: FileUpdateHolder,
): FileRepositoryImpl =
    FileRepositoryImpl(
        fileLocalDataSource = mockk(),
        fileRemoteDataSource = fileRemoteDataSource,
        fileUpdateHolder = fileUpdateHolder,
    )
