package com.aptledger.app.backup

import java.security.MessageDigest

object ChecksumUtils {
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    fun sha256Bytes(bytes: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(bytes)

    fun sha256Hex(bytes: ByteArray): String {
        val digest = sha256Bytes(bytes)
        val out = CharArray(digest.size * 2)
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    fun verifySha256ConstantTime(expectedHex: String, bytes: ByteArray): Boolean {
        val expectedBytes = decodeHexOrNull(expectedHex) ?: return false
        val actualBytes = sha256Bytes(bytes)
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    private fun decodeHexOrNull(hex: String): ByteArray? {
        if (hex.length != 64) return null
        val result = ByteArray(32)
        for (i in 0 until 32) {
            val hi = hexValue(hex[i * 2])
            val lo = hexValue(hex[i * 2 + 1])
            if (hi < 0 || lo < 0) return null
            result[i] = ((hi shl 4) or lo).toByte()
        }
        return result
    }

    private fun hexValue(ch: Char): Int = when (ch) {
        in '0'..'9' -> ch - '0'
        in 'a'..'f' -> ch - 'a' + 10
        in 'A'..'F' -> ch - 'A' + 10
        else -> -1
    }
}
