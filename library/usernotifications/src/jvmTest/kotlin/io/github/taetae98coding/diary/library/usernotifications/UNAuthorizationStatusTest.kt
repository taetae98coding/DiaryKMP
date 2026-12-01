package io.github.taetae98coding.diary.library.usernotifications

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class UNAuthorizationStatusTest :
    FunSpec({
        test("UNAuthorizationStatus의 NSInteger 값을 같은 의미의 상태로 옮긴다") {
            mapOf(
                0L to UNAuthorizationStatus.NOT_DETERMINED,
                1L to UNAuthorizationStatus.DENIED,
                2L to UNAuthorizationStatus.AUTHORIZED,
            ).forEach { (rawValue, status) ->
                unAuthorizationStatus(rawValue) shouldBe status
            }
        }

        test("묻지 않고 임시로 허용한 상태는 허용으로 본다") {
            listOf(3L, 4L).forEach { rawValue ->
                unAuthorizationStatus(rawValue) shouldBe UNAuthorizationStatus.AUTHORIZED
            }
        }

        test("알 수 없는 값은 알림이 보이지 않는 거부로 본다") {
            listOf(-1L, 5L, Long.MAX_VALUE).forEach { rawValue ->
                unAuthorizationStatus(rawValue) shouldBe UNAuthorizationStatus.DENIED
            }
        }
    })
