package io.github.taetae98coding.diary.domain.share

import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next

class ShareRequestTest :
    FunSpec({
        test("글은 원문과 공유 제목을 그대로 넘긴다") {
            val text = "  ${Arb.alphanumericString(prefix = "Text").next()}\n"
            val subject = "  ${Arb.alphanumericString(prefix = "Subject").next()}  "
            val request = ShareRequest(text = text, subject = subject, file = ShareFile.None)

            request.read(readFile = { error("파일을 읽지 않는다") }) shouldBe ShareReadResult.Read(content = ShareContent.Text(text = text, subject = subject))
        }

        test("TC-d0eb4e3b-73f9-47ad-976d-9c33ac0b12b1 빈 글은 열지 않는다") {
            ShareRequest(text = "", subject = Arb.alphanumericString(prefix = "Subject").next(), file = ShareFile.None).read(readFile = fileOf("")) shouldBe
                ShareReadResult.Unreadable
        }

        test("TC-b280acf1-29e3-44b8-8b9f-8960f3fa37c0 연락처 파일") {
            listOf("text/x-vcard", "text/vcard", "text/directory; profile=vCard", "TEXT/VCARD").forEach { mimeType ->
                val vCard = Arb.alphanumericString(prefix = "VCard").next()
                val request = ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = mimeType))

                request.read(readFile = fileOf(vCard)) shouldBe ShareReadResult.Read(content = ShareContent.Contact(vCard = vCard))
            }
        }

        test("TC-b280acf1-29e3-44b8-8b9f-8960f3fa37c0 일정 파일") {
            val iCalendar = Arb.alphanumericString(prefix = "ICalendar").next()
            val request = ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = "text/calendar"))

            request.read(readFile = fileOf(iCalendar)) shouldBe ShareReadResult.Read(content = ShareContent.Event(iCalendar = iCalendar))
        }

        test("TC-b280acf1-29e3-44b8-8b9f-8960f3fa37c0 그 밖의 파일") {
            listOf("application/pdf", "image/png").forEach { mimeType ->
                ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = mimeType))
                    .read(readFile = fileOf(Arb.alphanumericString(prefix = "File").next())) shouldBe ShareReadResult.Unreadable
            }
        }

        test("TC-088449f3-2488-4202-ae77-3a277c59b6d8 파일과 글이 함께 오면 파일을 쓴다") {
            val vCard = Arb.alphanumericString(prefix = "VCard").next()
            val request =
                ShareRequest(text = "https://example.com", subject = Arb.alphanumericString(prefix = "Subject").next(), file = ShareFile.Attached(mimeType = "text/x-vcard"))

            request.read(readFile = fileOf(vCard)) shouldBe ShareReadResult.Read(content = ShareContent.Contact(vCard = vCard))
        }

        test("TC-ec691cea-8626-42fe-b650-bff377ae5cea 받지 않는 파일은 글이 함께 와도 받지 않고 닫는다") {
            listOf("application/pdf", "image/png", "text/plain").forEach { mimeType ->
                ShareRequest(text = "https://example.com", subject = "", file = ShareFile.Attached(mimeType = mimeType))
                    .read(readFile = fileOf(Arb.alphanumericString(prefix = "File").next())) shouldBe ShareReadResult.Unreadable
            }
        }

        test("TC-d0eb4e3b-73f9-47ad-976d-9c33ac0b12b1 비었거나 읽지 못한 파일은 열지 않는다") {
            listOf("text/x-vcard", "text/calendar").forEach { mimeType ->
                ShareRequest(text = "https://example.com", subject = "", file = ShareFile.Attached(mimeType = mimeType)).read(readFile = fileOf("")) shouldBe
                    ShareReadResult.Unreadable
            }
        }

        test("TC-c0589900-2307-4f7d-bf06-7a5646ca17dc 한도를 넘는 공유는 너무 길다고 알린다") {
            val subject = "s"
            val limit = "a".repeat(MAX_SHARE_TEXT_BYTES - subject.length)

            ShareRequest(text = limit, subject = subject, file = ShareFile.None).read(readFile = fileOf("")) shouldBe
                ShareReadResult.Read(content = ShareContent.Text(text = limit, subject = subject))
            ShareRequest(text = limit + "a", subject = subject, file = ShareFile.None).read(readFile = fileOf("")) shouldBe ShareReadResult.TooLong
            ShareRequest(text = "가".repeat(MAX_SHARE_TEXT_BYTES / UTF8_BYTES_OF_HANGUL + 1), subject = "", file = ShareFile.None).read(readFile = fileOf("")) shouldBe ShareReadResult.TooLong
            ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = "text/x-vcard")).read(readFile = fileOf("a".repeat(MAX_SHARE_TEXT_BYTES))) shouldBe
                ShareReadResult.Read(content = ShareContent.Contact(vCard = "a".repeat(MAX_SHARE_TEXT_BYTES)))
            ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = "text/x-vcard")).read(readFile = fileOf("a".repeat(MAX_SHARE_TEXT_BYTES + 1))) shouldBe
                ShareReadResult.TooLong
        }

        test("TC-c0589900-2307-4f7d-bf06-7a5646ca17dc 연락처는 사진을 뺀 내용으로 한도를 잰다") {
            val photo = "PHOTO;ENCODING=b;TYPE=JPEG:${"A".repeat(MAX_SHARE_TEXT_BYTES)}\r\n"
            val head = "BEGIN:VCARD\r\nFN:김철수\r\n"
            val tail = "END:VCARD\r\n"
            val note = "NOTE:${"a".repeat(MAX_SHARE_TEXT_BYTES - head.utf8Size() - tail.utf8Size() - "NOTE:\r\n".length)}\r\n"
            val request = ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = "text/vcard"))

            request.read(readFile = fileOf(head + photo + note + tail)) shouldBe ShareReadResult.Read(content = ShareContent.Contact(vCard = head + note + tail))
            request.read(readFile = fileOf(head + photo + note + "a" + tail)) shouldBe ShareReadResult.TooLong
        }

        test("TC-5ed4c81a-7e1d-475c-a140-e6563257c668 연락처 사진은 빼고 넘긴다") {
            val kept =
                listOf(
                    "BEGIN:VCARD\r\n",
                    "FN:김철수\r\n",
                    "TEL:010-1111-2222\r\n",
                    "NOTE:PHOTO:사진\r\n",
                    " 이어짐\r\n",
                    "END:VCARD\r\n",
                )
            val vCard =
                listOf(
                    kept[0],
                    kept[1],
                    "PHOTO;ENCODING=b;TYPE=JPEG:AAAA\r\n",
                    " BBBB\r\n",
                    "\tCCCC\r\n",
                    kept[2],
                    "item1.photo:https://example.com/a.jpg\r\n",
                    kept[3],
                    kept[4],
                    kept[5],
                ).joinToString("")
            val request = ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = "text/x-vcard"))

            request.read(readFile = fileOf(vCard)) shouldBe ShareReadResult.Read(content = ShareContent.Contact(vCard = kept.joinToString("")))
            request.read(readFile = fileOf(vCard, pieceLength = 3)) shouldBe ShareReadResult.Read(content = ShareContent.Contact(vCard = kept.joinToString("")))
        }

        test("일정 파일의 PHOTO 속성은 빼지 않는다") {
            val iCalendar = listOf("BEGIN:VCALENDAR", "PHOTO:AAAA", "END:VCALENDAR").joinToString(separator = "\n", postfix = "\n")
            val request = ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = "text/calendar"))

            request.read(readFile = fileOf(iCalendar)) shouldBe ShareReadResult.Read(content = ShareContent.Event(iCalendar = iCalendar))
        }

        test("한도를 넘으면 파일을 끝까지 읽지 않는다") {
            listOf("text/x-vcard", "text/calendar").forEach { mimeType ->
                val request = ShareRequest(text = "", subject = "", file = ShareFile.Attached(mimeType = mimeType))

                request.read(readFile = { consume -> consume(generateSequence { "NOTE:a\n" }) }) shouldBe ShareReadResult.TooLong
            }
        }
    })

// 파일 읽기와 같이 줄바꿈 바로 뒤와 pieceLength마다 조각을 나눠 넘긴다.
private fun fileOf(
    text: String,
    pieceLength: Int = Int.MAX_VALUE,
): suspend ((Sequence<String>) -> String) -> String =
    { consume ->
        consume(
            text
                .split('\n')
                .mapIndexed { index, line -> if (index < text.count { it == '\n' }) "$line\n" else line }
                .filter { it.isNotEmpty() }
                .flatMap { line -> line.chunked(pieceLength) }
                .asSequence(),
        )
    }

private fun String.utf8Size(): Int = encodeToByteArray().size

private const val UTF8_BYTES_OF_HANGUL = 3
