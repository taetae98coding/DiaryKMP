package io.github.taetae98coding.diary.feature.web.ui.detail.page

import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.positiveLong

class WebViewOtherAppUrlTest :
    FunSpec({
        test("TC-7656a37a-0e76-4e42-a64b-9374d0177224 웹 주소와 웹 표시 수단이 문서를 그리려고 여는 주소는 다른 앱으로 넘기지 않는다") {
            val path = Arb.alphanumericString(prefix = "Path").next()

            listOf(
                "http://example.com/$path",
                "https://example.com/$path",
                "about:blank",
                "data:text/html,$path",
                "blob:https://example.com/$path",
                "javascript:void(0)",
            ).forEach { url ->
                url.opensInOtherApp() shouldBe false
            }
        }

        test("TC-7656a37a-0e76-4e42-a64b-9374d0177224 전화·메일·문자, 다른 앱의 주소와 Android 앱을 여는 주소는 다른 앱으로 넘긴다") {
            val number = Arb.positiveLong().next()
            val path = Arb.alphanumericString(prefix = "Path").next()

            listOf(
                "tel:+$number",
                "mailto:user-$path@example.com",
                "sms:$number",
                "diaryapp$number://open/$path",
                "intent://open/$path#Intent;scheme=diaryapp;package=com.example.app;end",
            ).forEach { url ->
                url.opensInOtherApp() shouldBe true
            }
        }
    })
