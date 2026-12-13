package io.github.taetae98coding.diary.library.usernotifications

import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next

// 테스트 JVM은 .app 번들 밖의 java 프로세스라 알림 센터를 쓸 수 없는 환경이다.
class UserNotificationCenterTest :
    FunSpec({
        test("앱 번들 밖의 프로세스에서는 알림 센터를 쓸 수 없다고 판정한다") {
            UserNotificationCenter.isAvailable shouldBe false
        }

        test("요청할 알림 방식을 헤더의 비트 값으로 합친다") {
            setOf(UNAuthorizationOption.ALERT).rawValue() shouldBe 4L
            UNAuthorizationOption.entries.toSet().rawValue() shouldBe 7L
            emptySet<UNAuthorizationOption>().rawValue() shouldBe 0L
        }

        test("알림 센터를 쓸 수 없으면 시스템을 부르지 않고 허용되지 않은 것으로 끝난다") {
            UserNotificationCenter.authorizationStatus() shouldBe UNAuthorizationStatus.DENIED
            val key = Arb.nonBlankString().next()

            UserNotificationCenter.requestAuthorization(options = setOf(UNAuthorizationOption.ALERT)) shouldBe false
            UserNotificationCenter.post(
                identifier = Arb.nonBlankString().next(),
                title = Arb.nonBlankString().next(),
                body = Arb.nonBlankString().next(),
                userInfo = mapOf(key to Arb.nonBlankString().next()),
            )
            UserNotificationOpenHandler.install(userInfoKey = key, listOnlyIdentifierSet = emptySet()) {}
        }
    })
