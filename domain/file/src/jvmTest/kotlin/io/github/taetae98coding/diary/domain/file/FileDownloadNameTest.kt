package io.github.taetae98coding.diary.domain.file

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

class FileDownloadNameTest :
    FunSpec({
        test("TC-f32cfd05-b47c-42da-b74c-0541b4e9d2ab 파일 이름에 쓸 수 없는 글자는 _로 바꾼다") {
            listOf(
                "report.pdf" to "report.pdf",
                "a/b\\c.txt" to "a_b_c.txt",
                "what?:*.txt" to "what___.txt",
                "\"x\"<y>|z.txt" to "_x__y__z.txt",
                "line1\nline2.txt" to "line1_line2.txt",
                "." to "_",
                ".." to "_",
            ).forEach { (name, expected) ->
                name.toDownloadFileName() shouldBe expected
            }
        }

        test("TC-3cba741f-7cd9-4390-90cc-c7baaa376f21 이름이 255바이트를 넘으면 확장자를 남기고 그 앞을 글자 단위로 줄인다") {
            listOf(
                "가".repeat(85) to "가".repeat(85),
                "가".repeat(100) + ".pdf" to "가".repeat(83) + ".pdf",
                "a".repeat(300) to "a".repeat(255),
                "😀".repeat(70) + ".txt" to "😀".repeat(62) + ".txt",
                "가/".repeat(80) + ".pdf" to "가_".repeat(80).take(n = 125) + ".pdf",
                "보고서." + "가".repeat(100) to "보고서." + "가".repeat(81),
                "." + "가".repeat(100) to "." + "가".repeat(84),
            ).forEach { (name, expected) ->
                val actual = name.toDownloadFileName()

                actual shouldBe expected
                actual.encodeToByteArray().size shouldBeLessThanOrEqual 255
            }
        }
    })
