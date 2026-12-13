package io.github.taetae98coding.diary.core.file.impl.datasource

import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.randomByteArray
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.next
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSink
import java.io.File
import java.nio.file.Files

class FileDownloadLocalDataSourceImplTest :
    FunSpec({
        test("TC-c8dace87-717c-4c9c-a6af-7c9edef184b1 받은 내용을 그대로 앱 임시 공간에 쓰고, 같은 이름을 다시 받아도 그 이름을 그대로 쓴다") {
            runTest {
                val bytes = Arb.randomByteArray().next()
                val root = Files.createTempDirectory("download").toFile()
                val dataSource = dataSource(temporaryDirectory = root)

                val name = Arb.alphanumericString(prefix = "file-").next()
                val first = dataSource.saveTemporary(name = name) { sink -> sink.writeBytes(bytes) }
                val second = dataSource.saveTemporary(name = name) { sink -> sink.writeBytes(bytes) }

                first.name shouldBe name
                second.name shouldBe name
                File(first.path).name shouldBe name
                File(first.path).readBytes() shouldBe bytes
                File(first.path).startsWith(root) shouldBe true
                first.path shouldNotBe second.path
            }
        }

        test("TC-3cba741f-7cd9-4390-90cc-c7baaa376f21 UTF-8로 255바이트인 이름 그대로 앱 임시 공간에 받은 파일을 만든다") {
            runTest {
                val bytes = Arb.randomByteArray().next()
                val name = "가".repeat(MAX_NAME_KOREAN_LENGTH)
                val dataSource = dataSource(temporaryDirectory = Files.createTempDirectory("download").toFile())

                val downloaded = dataSource.saveTemporary(name = name) { sink -> sink.writeBytes(bytes) }

                downloaded.name shouldBe name
                File(downloaded.path).name shouldBe name
                File(downloaded.path).readBytes() shouldBe bytes
            }
        }

        test("TC-c23b3f37-81ef-42d6-bcf3-5563583e7157 받는 도중 실패하면 쓰던 파일을 앱 임시 공간에 남기지 않는다") {
            runTest {
                val root = Files.createTempDirectory("download").toFile()
                val dataSource = dataSource(temporaryDirectory = root)

                shouldThrow<IOException> {
                    dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink ->
                        sink.writeBytes(Arb.randomByteArray().next())
                        throw IOException("connection")
                    }
                }

                root
                    .listFiles()
                    .orEmpty()
                    .toList()
                    .shouldBeEmpty()
            }
        }

        test("TC-c23b3f37-81ef-42d6-bcf3-5563583e7157 받는 도중 멈추면 쓰던 파일을 앱 임시 공간에 남기지 않는다") {
            runTest {
                val root = Files.createTempDirectory("download").toFile()
                val dataSource = dataSource(temporaryDirectory = root)
                val written = CompletableDeferred<Unit>()

                val job =
                    launch {
                        val _ =
                            dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink ->
                                sink.writeBytes(Arb.randomByteArray().next())
                                written.complete(Unit)
                                CompletableDeferred<Unit>().await()
                            }
                    }
                written.await()
                job.cancelAndJoin()
                runCurrent()

                root
                    .listFiles()
                    .orEmpty()
                    .toList()
                    .shouldBeEmpty()
            }
        }

        test("TC-d77245dc-0e8e-45b6-87c3-c54b29860c5b 받은 파일을 고른 곳에 그대로 쓴다") {
            runTest {
                val bytes = Arb.randomByteArray().next()
                val dataSource = dataSource(temporaryDirectory = Files.createTempDirectory("download").toFile())
                val downloaded = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(bytes) }
                val destination = Files.createTempDirectory("chosen").toFile().resolve(Arb.alphanumericString(prefix = "file-").next())

                dataSource.copyTemporary(file = downloaded, destination = destination.absolutePath)

                destination.readBytes() shouldBe bytes
            }
        }

        test("TC-272920b8-5136-4bce-acd7-0d380baf9213 고른 곳에 쓸 수 없으면 실패를 알린다") {
            runTest {
                val dataSource = dataSource(temporaryDirectory = Files.createTempDirectory("download").toFile())
                val downloaded = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(Arb.randomByteArray().next()) }
                val destination =
                    Files
                        .createTempDirectory("chosen")
                        .toFile()
                        .resolve("missing")
                        .resolve(Arb.alphanumericString(prefix = "file-").next())

                shouldThrow<IOException> { dataSource.copyTemporary(file = downloaded, destination = destination.absolutePath) }
                destination.exists() shouldBe false
            }
        }

        test("TC-09c8a7c5-093d-4f17-87f7-52d9dcba7c00 고른 곳에 쓰다 실패하면 쓰다 만 파일을 지우고 실패를 알린다") {
            runTest {
                val destination = Files.createTempDirectory("chosen").toFile().resolve(Arb.alphanumericString(prefix = "file-").next())
                val downloadDestination = spyk(JvmDownloadDestination())
                every { downloadDestination.openSink(destination = destination.absolutePath) } answers {
                    val sink = callOriginal()

                    mockk<RawSink> {
                        every { write(source = any(), byteCount = any()) } answers {
                            sink.write(source = firstArg(), byteCount = secondArg())
                            sink.flush()
                            throw IOException("disk")
                        }
                        every { flush() } answers { sink.flush() }
                        every { close() } answers { sink.close() }
                    }
                }
                val dataSource = dataSource(temporaryDirectory = Files.createTempDirectory("download").toFile(), downloadDestination = downloadDestination)
                val bytes = Arb.randomByteArray().filter { bytes -> bytes.isNotEmpty() }.next()
                val downloaded = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(bytes) }

                shouldThrow<IOException> { dataSource.copyTemporary(file = downloaded, destination = destination.absolutePath) }
                destination.exists() shouldBe false
            }
        }

        test("TC-db31b2c6-d08a-4a90-952b-70b9764976a8 고른 곳에 쓰는 동안 부르던 쪽이 멈춰도 끝까지 써서 받은 내용과 같은 파일을 남긴다") {
            runTest {
                val bytes = Arb.randomByteArray().filter { bytes -> bytes.isNotEmpty() }.next()
                val destination = Files.createTempDirectory("chosen").toFile().resolve(Arb.alphanumericString(prefix = "file-").next())
                lateinit var job: Job
                val downloadDestination = spyk(JvmDownloadDestination())
                every { downloadDestination.openSink(destination = destination.absolutePath) } answers {
                    val sink = callOriginal()

                    mockk<RawSink> {
                        every { write(source = any(), byteCount = any()) } answers {
                            job.cancel()
                            sink.write(source = firstArg(), byteCount = secondArg())
                        }
                        every { flush() } answers { sink.flush() }
                        every { close() } answers { sink.close() }
                    }
                }
                val dataSource = dataSource(temporaryDirectory = Files.createTempDirectory("download").toFile(), downloadDestination = downloadDestination)
                val downloaded = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(bytes) }

                job = launch { dataSource.copyTemporary(file = downloaded, destination = destination.absolutePath) }
                job.join()

                job.isCancelled shouldBe true
                destination.readBytes() shouldBe bytes
            }
        }

        test("TC-40e8064d-8036-4c51-8421-ad8797a463b8 고른 곳의 파일을 쓰려고 열지 못하면 그 파일을 지우지 않고 실패를 알린다") {
            runTest {
                val bytes = Arb.randomByteArray().next()
                val destination = Files.createTempDirectory("chosen").toFile().resolve(Arb.alphanumericString(prefix = "file-").next())
                destination.writeBytes(bytes)
                destination.setWritable(false) shouldBe true
                val dataSource = dataSource(temporaryDirectory = Files.createTempDirectory("download").toFile())
                val downloaded = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(Arb.randomByteArray().next()) }

                shouldThrow<IOException> { dataSource.copyTemporary(file = downloaded, destination = destination.absolutePath) }
                destination.readBytes() shouldBe bytes
            }
        }

        test("TC-ec0039e1-410e-4183-b31f-39ed1bc37a35 받은 임시 파일을 지우면 그 파일만 앱 임시 공간에서 사라진다") {
            runTest {
                val root = Files.createTempDirectory("download").toFile()
                val dataSource = dataSource(temporaryDirectory = root)
                val deleted = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(Arb.randomByteArray().next()) }
                val kept = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(Arb.randomByteArray().next()) }

                dataSource.deleteTemporary(file = deleted)

                File(deleted.path).parentFile.exists() shouldBe false
                File(kept.path).exists() shouldBe true
            }
        }

        test("TC-c40f1e1c-ff6c-4862-89b6-b6f3cf0121ae TC-2466fab5-57fd-4c44-8264-f754b5ee9bed 남은 임시 파일을 모두 지우고 이전 버전의 폴더 허락을 돌려준다") {
            runTest {
                val root = Files.createTempDirectory("download").toFile()
                val release = mockk<LegacyDownloadDirectoryRelease>(relaxUnitFun = true)
                val dataSource = dataSource(temporaryDirectory = root, legacyDownloadDirectoryRelease = release)
                repeat(2) { val _ = dataSource.saveTemporary(name = Arb.alphanumericString(prefix = "file-").next()) { sink -> sink.writeBytes(Arb.randomByteArray().next()) } }

                dataSource.clearLeftovers()

                root
                    .listFiles()
                    .orEmpty()
                    .toList()
                    .shouldBeEmpty()
                coVerify(exactly = 1) { release.release() }
            }
        }

        test("앱 임시 공간이 아직 없어도 남은 임시 파일 지우기가 실패하지 않는다") {
            runTest {
                val root = Files.createTempDirectory("download").toFile().resolve("DownloadTemporary")

                dataSource(temporaryDirectory = root).clearLeftovers()

                root.exists() shouldBe false
            }
        }
    })

private fun TestScope.dataSource(
    temporaryDirectory: File,
    legacyDownloadDirectoryRelease: LegacyDownloadDirectoryRelease = mockk(relaxUnitFun = true),
    downloadDestination: DownloadDestination = JvmDownloadDestination(),
): FileDownloadLocalDataSourceImpl =
    FileDownloadLocalDataSourceImpl(
        dispatcher = StandardTestDispatcher(testScheduler),
        temporaryDirectory = temporaryDirectory.absolutePath,
        legacyDownloadDirectoryRelease = legacyDownloadDirectoryRelease,
        downloadDestination = downloadDestination,
    )

private fun RawSink.writeBytes(bytes: ByteArray) {
    val buffer = Buffer().apply { write(bytes) }

    write(buffer, buffer.size)
    flush()
}

private const val MAX_NAME_KOREAN_LENGTH = 85
