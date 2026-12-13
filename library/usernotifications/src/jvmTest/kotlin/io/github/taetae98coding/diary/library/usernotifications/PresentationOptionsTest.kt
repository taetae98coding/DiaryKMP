package io.github.taetae98coding.diary.library.usernotifications

import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next

class PresentationOptionsTest :
    FunSpec({
        test("TC-636b8da4-9b4f-445d-8f54-e4b95e7adba6 목록에만 남길 알림은 앱이 앞에 있어도 배너 없이 목록에만 표시한다") {
            val identifier = Arb.nonBlankString().next()

            presentationOptions(requestIdentifier = identifier, listOnlyIdentifierSet = setOf(identifier)) shouldBe LIST_OPTION
        }

        test("그 밖의 알림은 앱이 앞에 있어도 배너와 목록에 표시한다") {
            val identifier = Arb.nonBlankString().next()

            presentationOptions(requestIdentifier = identifier, listOnlyIdentifierSet = setOf("$identifier-other")) shouldBe LIST_AND_BANNER_OPTION
            presentationOptions(requestIdentifier = "", listOnlyIdentifierSet = setOf(identifier)) shouldBe LIST_AND_BANNER_OPTION
        }
    }) {
    private companion object {
        // UNNotificationPresentationOptionList는 1 << 3, UNNotificationPresentationOptionBanner는 1 << 4다.
        const val LIST_OPTION = 8L
        const val LIST_AND_BANNER_OPTION = 24L
    }
}
