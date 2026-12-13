package io.github.taetae98coding.diary.domain.qr

import io.github.alexzhirkevich.qrose.matrix.qr.QrEncoder
import io.github.alexzhirkevich.qrose.matrix.qr.QrErrorCorrection

public val QrValueErrorCorrection: QrErrorCorrection = QrErrorCorrection.L

private val qrValueEncoder = QrEncoder(errorCorrectionLevel = QrValueErrorCorrection)

// 인코더는 담을 수 없는 길이를 판정하는 API를 따로 두지 않고, 가장 큰 QR에도 넘치면 예외를 던진다.
public fun String.fitsInQrCode(): Boolean =
    try {
        qrValueEncoder.encode(this)
        true
    } catch (_: IllegalArgumentException) {
        false
    }
