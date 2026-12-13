package io.github.taetae98coding.diary.compose.core.share

import io.github.taetae98coding.diary.library.appkit.AppKitSharingItem
import io.github.taetae98coding.diary.library.appkit.AppKitSharingMenu
import io.github.taetae98coding.diary.library.appkit.AppKitSharingOutcome
import io.github.taetae98coding.diary.library.appkit.AppKitSharingSession
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.github.taetae98coding.diary.library.fixture.randomByteArray
import io.github.taetae98coding.diary.library.objc.AppKitRect
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.nio.file.Path
import kotlin.io.path.createFile
import kotlin.io.path.readBytes

class JvmContentSharerTest :
    FunSpec({
        test("TC-2a50a629-0a79-4440-adc6-43ddfa9ee424 데스크톱 글 공유는 글과 공유 제목을 담아 공유 메뉴를 연다") {
            runTest {
                val result = Arb.enum<ShareResult>().next()
                val presenter = mockk<SharePresenter>()
                coEvery { presenter.present(itemList = any(), subject = any()) } returns result
                val content = ShareContent.Text(text = Arb.nonBlankString().next(), title = Arb.nonBlankString().next())

                jvmContentSharer(presenter = presenter, shareDirectory = tempdir().toPath(), dispatcher = StandardTestDispatcher(testScheduler)).share(content = content) shouldBe result

                coVerify(exactly = 1) { presenter.present(itemList = listOf(AppKitSharingItem.Text(value = content.text)), subject = content.title) }
            }
        }

        test("TC-08b99c07-6609-4e0a-853d-7aa586a4bce1 데스크톱 파일 공유는 쓴 파일과 함께 넘길 글을 담아 공유 메뉴를 연다") {
            runTest {
                listOf(
                    ShareFileType.VCARD to ".vcf",
                    ShareFileType.CALENDAR to ".ics",
                    ShareFileType.PNG to ".png",
                ).forEach { (type, extension) ->
                    val itemList = slot<List<AppKitSharingItem>>()
                    val presenter = mockk<SharePresenter>()
                    coEvery { presenter.present(itemList = capture(itemList), subject = any()) } returns ShareResult.COMPLETED
                    val content =
                        ShareContent.File(
                            bytes = Arb.randomByteArray().next(),
                            name = Arb.alphanumericString(prefix = "Share").next(),
                            type = type,
                            text = Arb.nonBlankString().next(),
                            title = Arb.nonBlankString().next(),
                        )

                    jvmContentSharer(presenter = presenter, shareDirectory = tempdir().toPath(), dispatcher = StandardTestDispatcher(testScheduler)).share(content = content) shouldBe ShareResult.COMPLETED

                    itemList.captured shouldHaveSize 2
                    val file = Path.of(itemList.captured[0].shouldBeInstanceOf<AppKitSharingItem.File>().path)
                    file.fileName.toString() shouldBe "${content.name}$extension"
                    file.readBytes() shouldBe content.bytes
                    itemList.captured[1] shouldBe AppKitSharingItem.Text(value = content.text)
                    coVerify(exactly = 1) { presenter.present(itemList = any(), subject = content.title) }
                }
            }
        }

        test("TC-08b99c07-6609-4e0a-853d-7aa586a4bce1 함께 넘길 글이 비어 있으면 파일만 담는다") {
            runTest {
                val itemList = slot<List<AppKitSharingItem>>()
                val presenter = mockk<SharePresenter>()
                coEvery { presenter.present(itemList = capture(itemList), subject = any()) } returns ShareResult.COMPLETED
                val content = ShareContent.File(bytes = Arb.randomByteArray().next(), name = Arb.alphanumericString(prefix = "Share").next(), type = Arb.enum<ShareFileType>().next())

                jvmContentSharer(presenter = presenter, shareDirectory = tempdir().toPath(), dispatcher = StandardTestDispatcher(testScheduler)).share(content = content)

                itemList.captured shouldHaveSize 1
                itemList.captured.single().shouldBeInstanceOf<AppKitSharingItem.File>()
            }
        }

        test("TC-34403fd3-3843-4dde-ae8a-918585fa44a5 보낼 파일을 쓸 자리를 만들지 못하면 공유 메뉴를 열지 않는다") {
            runTest {
                val presenter = mockk<SharePresenter>()
                // 같은 이름의 파일이 이미 있으면 그 자리에 폴더를 만들 수 없다.
                val blockedDirectory =
                    tempdir()
                        .toPath()
                        .resolve(Arb.alphanumericString(prefix = "Blocked").next())
                        .createFile()
                        .resolve("share")
                val content = ShareContent.File(bytes = Arb.randomByteArray().next(), name = Arb.alphanumericString(prefix = "Blocked").next(), type = Arb.enum<ShareFileType>().next())

                jvmContentSharer(presenter = presenter, shareDirectory = blockedDirectory, dispatcher = StandardTestDispatcher(testScheduler)).share(content = content) shouldBe ShareResult.FAILED

                coVerify(exactly = 0) { presenter.present(itemList = any(), subject = any()) }
            }
        }

        test("TC-cf2d328a-4a10-41cd-aca2-88548e29c45e 공유 메뉴를 띄울 창이 없으면 공유하지 못한다") {
            runTest {
                AppKitSharePresenter(window = null, menu = mockk()).present(
                    itemList = listOf(AppKitSharingItem.Text(value = Arb.nonBlankString().next())),
                    subject = Arb.nonBlankString().next(),
                ) shouldBe ShareResult.FAILED
            }
        }

        test("TC-cf2d328a-4a10-41cd-aca2-88548e29c45e macOS가 공유 메뉴를 열지 못했다고 알리면 공유하지 못한다") {
            runTest {
                menuOutcomeOf(outcome = AppKitSharingOutcome.FAILED).awaitTestShare() shouldBe ShareResult.FAILED
            }
        }

        test("TC-acbb1600-c5ed-42c9-ae72-3051b7bc059f 메뉴를 닫으면 닫은 것으로, 앱을 고르면 마친 것으로 끝난다") {
            runTest {
                menuOutcomeOf(outcome = AppKitSharingOutcome.DISMISSED).awaitTestShare() shouldBe ShareResult.DISMISSED
                menuOutcomeOf(outcome = AppKitSharingOutcome.CHOSEN).awaitTestShare() shouldBe ShareResult.COMPLETED
            }
        }

        test("공유를 그만두면 열려 있는 공유 메뉴를 닫는다") {
            runTest {
                val session = mockk<AppKitSharingSession>(relaxed = true)
                val menu = mockk<AppKitSharingMenu>()
                every { menu.show(nsWindowHandle = any(), anchor = any(), itemList = any(), subject = any(), onFinish = any()) } returns session
                val job = launch { menu.awaitTestShare() }
                runCurrent()

                job.cancel()
                runCurrent()

                verify(exactly = 1) { session.close() }
            }
        }

        test("공유할 때마다 앞서 공유한 파일을 지운다") {
            runTest {
                val presenter = mockk<SharePresenter>()
                coEvery { presenter.present(itemList = any(), subject = any()) } returns ShareResult.COMPLETED
                val shareDirectory = tempdir().toPath()
                val sharer = jvmContentSharer(presenter = presenter, shareDirectory = shareDirectory, dispatcher = StandardTestDispatcher(testScheduler))
                val first = ShareContent.File(bytes = Arb.randomByteArray().next(), name = Arb.alphanumericString(prefix = "First").next(), type = Arb.enum<ShareFileType>().next())
                val second = ShareContent.File(bytes = Arb.randomByteArray().next(), name = Arb.alphanumericString(prefix = "Second").next(), type = Arb.enum<ShareFileType>().next())

                sharer.share(content = first)
                sharer.share(content = second)

                shareDirectory.toFile().list()?.toList() shouldBe listOf(second.fileName)
            }
        }
    })

private fun jvmContentSharer(
    presenter: SharePresenter,
    shareDirectory: Path,
    dispatcher: CoroutineDispatcher,
): JvmContentSharer = JvmContentSharer(presenter = presenter, shareDirectory = shareDirectory, dispatcher = dispatcher)

// 메뉴를 띄우자마자 macOS가 정해진 결과를 알리는 경계.
private fun menuOutcomeOf(outcome: AppKitSharingOutcome): AppKitSharingMenu {
    val onFinish = slot<(AppKitSharingOutcome) -> Unit>()
    val menu = mockk<AppKitSharingMenu>()
    every { menu.show(nsWindowHandle = any(), anchor = any(), itemList = any(), subject = any(), onFinish = capture(onFinish)) } answers {
        onFinish.captured(outcome)
        mockk<AppKitSharingSession>(relaxed = true)
    }
    return menu
}

private suspend fun AppKitSharingMenu.awaitTestShare(): ShareResult =
    awaitShare(
        nsWindowHandle = Arb.long().next(),
        anchor = AppKitRect.ZERO,
        itemList = listOf(AppKitSharingItem.Text(value = Arb.nonBlankString().next())),
        subject = Arb.nonBlankString().next(),
    )
