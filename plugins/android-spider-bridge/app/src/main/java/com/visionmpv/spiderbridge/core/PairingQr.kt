package com.visionmpv.spiderbridge.core

import com.google.gson.Gson
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Generates Vision T4 Bridge v1 pairing JSON payloads and pure-SVG QR codes
 * (works on Android and pure JVM unit tests without android.graphics.Bitmap).
 */
object PairingQr {
    private val gson = Gson()

    fun buildPayloadJson(origin: String, token: String): String {
        val clean = origin.trimEnd('/')
        return gson.toJson(
            linkedMapOf(
                "type" to "vision-t4-bridge",
                "version" to 1,
                "origin" to clean,
                "configUrl" to "$clean/config",
                "token" to token
            )
        )
    }

    fun generateSvg(content: String, quietZone: Int = 2): String {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to quietZone
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
        val w = matrix.width
        val h = matrix.height
        val sb = StringBuilder(w * h * 4)
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ")
            .append(w).append(' ').append(h)
            .append("\" shape-rendering=\"crispEdges\">")
            .append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>")
            .append("<path fill=\"#111827\" d=\"")
        for (y in 0 until h) {
            var x = 0
            while (x < w) {
                if (matrix.get(x, y)) {
                    var run = 1
                    while (x + run < w && matrix.get(x + run, y)) run++
                    sb.append('M').append(x).append(',').append(y)
                        .append('h').append(run).append("v1h-").append(run).append('z')
                    x += run
                } else {
                    x++
                }
            }
        }
        sb.append("\"/></svg>")
        return sb.toString()
    }
}
