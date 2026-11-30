package io.github.taetae98coding.diary.feature.qr.ui.scan

import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next

class QrScanReaderTest :
    FunSpec({
        test("TC-39760b0f-24f6-411f-b977-dcb1265c1a75 QR을 읽으면 읽은 값을 한 번 넘긴다") {
            val value = Arb.qrDetail().next().value
            val readList = mutableListOf<String>()
            val reader = QrScanReader()
            val onRead: (String) -> Unit = { read -> readList += read }

            reader.read(value = value, onRead = onRead)

            readList shouldBe listOf(value)
        }

        test("TC-ce9533b5-34ee-4d55-a07b-b4a000b5b802 담긴 값을 받을 수 없는 QR은 읽지 않은 것으로 보고 계속 스캔한다") {
            listOf("", "1".repeat(MAX_NUMERIC_LENGTH + 1)).forEach { rejectedValue ->
                val value = Arb.qrDetail().next().value
                val readList = mutableListOf<String>()
                val reader = QrScanReader()
                val onRead: (String) -> Unit = { read -> readList += read }

                reader.read(value = rejectedValue, onRead = onRead)
                reader.read(value = value, onRead = onRead)

                readList shouldBe listOf(value)
            }
        }

        test("TC-f682409d-7b77-4d7c-8df5-8fa2756ee460 QR을 하나 읽으면 그 뒤에 읽은 QR은 쓰지 않는다") {
            val firstValue = Arb.qrDetail().next().value
            val secondValue = Arb.qrDetail().next().value
            val readList = mutableListOf<String>()
            val reader = QrScanReader()
            val onRead: (String) -> Unit = { read -> readList += read }

            reader.read(value = firstValue, onRead = onRead)
            reader.read(value = secondValue, onRead = onRead)

            readList shouldBe listOf(firstValue)
        }

        test("같은 QR을 여러 번 읽어도 한 번만 넘긴다") {
            val value = Arb.qrDetail().next().value
            val readList = mutableListOf<String>()
            val reader = QrScanReader()
            val onRead: (String) -> Unit = { read -> readList += read }

            repeat(3) { reader.read(value = value, onRead = onRead) }

            readList shouldBe listOf(value)
        }
    }) {
    private companion object {
        const val MAX_NUMERIC_LENGTH = 7089
    }
}
