package io.github.taetae98coding.diary.work.fileupload.report

import io.github.taetae98coding.diary.core.navigation.ScreenDeepLink
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.confirmVerified
import io.mockk.mockk
import io.mockk.verify
import java.util.Locale

class JvmFileUploadNotifierTest :
    BehaviorSpec({
        Given("데스크톱 앱에서 사용자 언어가 한국어다") {
            val name = Arb.nonBlankString().next()

            When("올리기가 테스트 데이터의 결과로 끝난다") {
                Then("TC-391c2679-3811-4605-beb3-aafbe3a470bd 결과 알림 하나만 보낸다") {
                    listOf(
                        FileUploadResult.Succeeded(name = name, fileId = Arb.kotlinUuid().next()) to FileUploadNotificationContent(title = "파일을 올렸습니다", body = name),
                        FileUploadResult.TooLarge to FileUploadNotificationContent(title = "파일을 올리지 못했습니다", body = "50MB 이하 파일만 올릴 수 있습니다."),
                        FileUploadResult.Failed(name = name) to FileUploadNotificationContent(title = "파일을 올리지 못했습니다", body = name),
                        FileUploadResult.Failed(name = "") to FileUploadNotificationContent(title = "파일을 올리지 못했습니다", body = ""),
                    ).forEach { (result, content) ->
                        val poster = mockk<FileUploadNotificationPoster>(relaxed = true)

                        withDefaultLocale(Locale.KOREA) { JvmFileUploadNotifier(poster = poster).notifyResult(result = result) }

                        verify(exactly = 1) {
                            poster.post(
                                identifier = FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER,
                                content = content,
                                userInfo = mapOf(ScreenDeepLink.NOTIFICATION_DATA_KEY to ScreenDeepLink.FILE_HOME),
                            )
                        }
                        confirmVerified(poster)
                    }
                }
            }
        }

        Given("데스크톱 앱에서 사용자 언어가 영어다") {
            When("올리기가 성공으로 끝난다") {
                Then("영어 문구로 결과 알림을 보낸다") {
                    val name = Arb.nonBlankString().next()
                    val poster = mockk<FileUploadNotificationPoster>(relaxed = true)

                    withDefaultLocale(Locale.US) {
                        JvmFileUploadNotifier(poster = poster).notifyResult(result = FileUploadResult.Succeeded(name = name, fileId = Arb.kotlinUuid().next()))
                    }

                    verify(exactly = 1) {
                        poster.post(
                            identifier = FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER,
                            content = FileUploadNotificationContent(title = "File uploaded", body = name),
                            userInfo = any(),
                        )
                    }
                }
            }
        }

        Given("앞선 올리기의 결과 알림을 보냈다") {
            When("다른 올리기가 끝난다") {
                Then("앞의 알림과 같은 식별자로 보낸다") {
                    val poster = mockk<FileUploadNotificationPoster>(relaxed = true)
                    val notifier = JvmFileUploadNotifier(poster = poster)

                    notifier.notifyResult(result = FileUploadResult.Failed(name = Arb.nonBlankString().next()))
                    notifier.notifyResult(result = FileUploadResult.Succeeded(name = Arb.nonBlankString().next(), fileId = Arb.kotlinUuid().next()))

                    verify(exactly = 2) { poster.post(identifier = FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER, content = any(), userInfo = any()) }
                    confirmVerified(poster)
                }
            }
        }
    })

private inline fun withDefaultLocale(
    locale: Locale,
    block: () -> Unit,
) {
    val previous = Locale.getDefault()

    Locale.setDefault(locale)
    try {
        block()
    } finally {
        Locale.setDefault(previous)
    }
}
