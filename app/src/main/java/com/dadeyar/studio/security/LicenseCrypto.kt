package com.dadeyar.studio.security

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class LicenseDuration(val code: Int, val days: Int, val titleFa: String) {
    ONE_MONTH(1, 30, "۱ ماهه"),
    THREE_MONTHS(2, 90, "۳ ماهه"),
    ONE_YEAR(3, 365, "۱ ساله"),
    LIFETIME(4, 0, "دائمی");

    companion object {
        fun fromCode(code: Int): LicenseDuration? = entries.firstOrNull { it.code == code }
    }
}

sealed interface VerificationResult {
    data class Valid(
        val duration: LicenseDuration,
        val sequenceNonce: Int,
        val codeHash: String,
        val matchedWindow: Long
    ) : VerificationResult

    data object AlreadyUsed : VerificationResult
    data object InvalidOrExpired : VerificationResult
}

/**
 * Shared offline Device-Bound One-Time TOTP protocol between Dadeyar Authenticator and Dadeyar Studio.
 * Token format: PN-XXXX-XXXX
 *  - P (1..4): LicenseDuration code
 *  - N (1..9): Rolling one-time sequence nonce
 *  - XXXXXXXX: 8-digit HMAC-SHA256 truncated OTP bound to normalized DeviceId + P + N + 300s time window
 */
object LicenseCrypto {

    const val WINDOW_SECONDS: Long = 300L
    const val DEVICE_ID_LENGTH: Int = 8

    private const val MASTER_SECRET = "DY_STUDIO_V1_9F4C2A7E8B1D6035_DADEYAR_AUTH_KEY_2026"
    private const val DEVICE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    fun normalizeDeviceId(raw: String): String =
        raw.uppercase()
            .filter { it in 'A'..'Z' || it in '0'..'9' }
            .take(DEVICE_ID_LENGTH)

    fun isValidDeviceId(raw: String): Boolean {
        val norm = normalizeDeviceId(raw)
        return norm.length == DEVICE_ID_LENGTH && norm.all { it in 'A'..'Z' || it in '0'..'9' }
    }

    fun formatDeviceId(raw: String): String {
        val norm = normalizeDeviceId(raw)
        return if (norm.length == DEVICE_ID_LENGTH) {
            "${norm.substring(0, 4)}-${norm.substring(4, 8)}"
        } else {
            norm
        }
    }

    fun deriveDeviceIdFromSeed(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("DY_DEV_SEED|$seed".toByteArray(StandardCharsets.UTF_8))
        val sb = StringBuilder(DEVICE_ID_LENGTH)
        for (i in 0 until DEVICE_ID_LENGTH) {
            val idx = (digest[i].toInt() and 0xFF) % DEVICE_ALPHABET.length
            sb.append(DEVICE_ALPHABET[idx])
        }
        return formatDeviceId(sb.toString())
    }

    fun remainingWindowSeconds(epochSeconds: Long): Long {
        val mod = ((epochSeconds % WINDOW_SECONDS) + WINDOW_SECONDS) % WINDOW_SECONDS
        return WINDOW_SECONDS - mod
    }

    fun currentWindow(epochSeconds: Long): Long = Math.floorDiv(epochSeconds, WINDOW_SECONDS)

    fun generateOneTimeCode(
        deviceId: String,
        duration: LicenseDuration,
        sequenceNonce: Int,
        epochSeconds: Long
    ): String {
        val normId = normalizeDeviceId(deviceId)
        require(normId.length == DEVICE_ID_LENGTH) { "شناسه دستگاه باید ۸ کاراکتر معتبر باشد." }
        require(sequenceNonce in 1..9) { "شمارنده یک‌بارمصرف باید بین ۱ تا ۹ باشد." }
        val window = currentWindow(epochSeconds)
        val digits = computeWindowDigits(normId, duration.code, sequenceNonce, window)
        return "${duration.code}$sequenceNonce-${digits.substring(0, 4)}-${digits.substring(4, 8)}"
    }

    fun verifyOneTimeCode(
        deviceId: String,
        rawCode: String,
        epochSeconds: Long,
        usedCodeHashes: Set<String>
    ): VerificationResult {
        val normId = normalizeDeviceId(deviceId)
        if (normId.length != DEVICE_ID_LENGTH) return VerificationResult.InvalidOrExpired

        val clean = rawCode.filter { it.isDigit() }
        if (clean.length != 10) return VerificationResult.InvalidOrExpired

        val planCode = clean[0].digitToIntOrNull() ?: return VerificationResult.InvalidOrExpired
        val nonce = clean[1].digitToIntOrNull() ?: return VerificationResult.InvalidOrExpired
        val duration = LicenseDuration.fromCode(planCode) ?: return VerificationResult.InvalidOrExpired
        if (nonce !in 1..9) return VerificationResult.InvalidOrExpired

        val digits = clean.substring(2, 10)
        val codeHash = sha256Hex("$normId|$planCode|$nonce|$digits")
        if (codeHash in usedCodeHashes) {
            return VerificationResult.AlreadyUsed
        }

        val curWin = currentWindow(epochSeconds)
        for (offset in -1L..1L) {
            val w = curWin + offset
            val expected = computeWindowDigits(normId, planCode, nonce, w)
            if (constantTimeEquals(expected, digits)) {
                return VerificationResult.Valid(
                    duration = duration,
                    sequenceNonce = nonce,
                    codeHash = codeHash,
                    matchedWindow = w
                )
            }
        }
        return VerificationResult.InvalidOrExpired
    }

    fun signLicenseState(deviceId: String, planCode: Int, activatedAtSec: Long, expiresAtSec: Long): String {
        val normId = normalizeDeviceId(deviceId)
        val mac = hmacSha256("$normId|STATE|$planCode|$activatedAtSec|$expiresAtSec")
        return mac.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun computeWindowDigits(normDeviceId: String, planCode: Int, nonce: Int, window: Long): String {
        val hash = hmacSha256("$normDeviceId|$planCode|$nonce|$window")
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = (binary.toLong() and 0x7FFFFFFFL) % 100_000_000L
        return otp.toString().padStart(8, '0')
    }

    private fun hmacSha256(message: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(MASTER_SECRET.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(message.toByteArray(StandardCharsets.UTF_8))
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
