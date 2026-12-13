package io.github.taetae98coding.diary.compose.qr

import io.github.alexzhirkevich.qrose.matrix.qr.QrEncoder
import io.github.alexzhirkevich.qrose.matrix.qr.QrErrorCorrection
import io.github.alexzhirkevich.qrose.options.QrErrorCorrectionLevel
import io.github.taetae98coding.diary.domain.qr.QrValueErrorCorrection

// 담을 수 있는지 판정한 오류 복원 수준과 같은 수준으로 그려야 판정을 통과한 값을 모두 그릴 수 있다.
internal val QrCodeErrorCorrectionLevel: QrErrorCorrectionLevel =
    when (QrValueErrorCorrection) {
        QrErrorCorrection.L -> QrErrorCorrectionLevel.Low
        QrErrorCorrection.M -> QrErrorCorrectionLevel.Medium
        QrErrorCorrection.Q -> QrErrorCorrectionLevel.MediumHigh
        QrErrorCorrection.H -> QrErrorCorrectionLevel.High
    }

internal val qrCodeEncoder = QrEncoder(errorCorrectionLevel = QrValueErrorCorrection)
