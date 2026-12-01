package com.teragram.core.telegram

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** A square QR module grid; `true` is a dark module. Drawn by the UI at any size. */
class QrMatrix(val size: Int, private val cells: BooleanArray) {
    operator fun get(x: Int, y: Int): Boolean = cells[y * size + x]
}

/** Encodes a `tg://login?token=…` link for QR sign-in. */
fun encodeQr(text: String): QrMatrix {
    val bits = QRCodeWriter().encode(
        text, BarcodeFormat.QR_CODE, 0, 0,
        mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 0),
    )
    val n = bits.width
    return QrMatrix(n, BooleanArray(n * n) { bits[it % n, it / n] })
}
