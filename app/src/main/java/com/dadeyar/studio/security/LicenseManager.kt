package com.dadeyar.studio.security

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import kotlin.math.ceil

@Serializable
data class PersistedLicenseState(
    val planCode: Int = 0,
    val activatedAtSec: Long = 0L,
    val expiresAtSec: Long = 0L,
    val lastSeenEpochSec: Long = 0L,
    val stateSignature: String = "",
    val usedCodeHashes: List<String> = emptyList(),
    val installFallbackSeed: String = ""
)

sealed interface LicenseStatus {
    data object Unactivated : LicenseStatus
    data class Active(
        val duration: LicenseDuration,
        val activatedAtSec: Long,
        val expiresAtSec: Long,
        val daysRemaining: Int
    ) : LicenseStatus

    data class Expired(val duration: LicenseDuration) : LicenseStatus
    data object ClockTampered : LicenseStatus
}

sealed interface ActivationOutcome {
    data class Success(val status: LicenseStatus.Active) : ActivationOutcome
    data class Failure(val messageFa: String) : ActivationOutcome
}

interface LicenseStateStore {
    fun load(): PersistedLicenseState
    fun save(state: PersistedLicenseState)
}

class FileLicenseStateStore(private val file: File) : LicenseStateStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    override fun load(): PersistedLicenseState {
        if (!file.exists()) return PersistedLicenseState()
        return runCatching {
            json.decodeFromString<PersistedLicenseState>(file.readText(Charsets.UTF_8))
        }.getOrDefault(PersistedLicenseState())
    }

    override fun save(state: PersistedLicenseState) {
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(state), Charsets.UTF_8)
    }
}

class LicenseManager(
    private val store: LicenseStateStore,
    private val rawDeviceSeedProvider: () -> String
) {
    constructor(context: Context) : this(
        store = FileLicenseStateStore(File(context.filesDir, "dadeyar_studio_license.json")),
        rawDeviceSeedProvider = { resolveAndroidDeviceSeed(context) }
    )

    fun getDeviceId(): String {
        val state = store.load()
        val seed = rawDeviceSeedProvider().ifBlank {
            state.installFallbackSeed.ifBlank {
                val created = UUID.randomUUID().toString()
                store.save(state.copy(installFallbackSeed = created))
                created
            }
        }
        return LicenseCrypto.deriveDeviceIdFromSeed(seed)
    }

    fun getLicenseStatus(nowEpochSec: Long = System.currentTimeMillis() / 1000L): LicenseStatus {
        val state = store.load()
        if (state.planCode == 0 || state.stateSignature.isBlank()) {
            return LicenseStatus.Unactivated
        }
        val duration = LicenseDuration.fromCode(state.planCode) ?: return LicenseStatus.Unactivated
        val deviceId = getDeviceId()
        val expectedSig = LicenseCrypto.signLicenseState(
            deviceId = deviceId,
            planCode = state.planCode,
            activatedAtSec = state.activatedAtSec,
            expiresAtSec = state.expiresAtSec
        )
        if (expectedSig != state.stateSignature) {
            return LicenseStatus.Unactivated
        }

        // Guard against clock rollback (> 2 hours backwards) for time-limited licenses
        if (duration != LicenseDuration.LIFETIME && state.lastSeenEpochSec > 0L && nowEpochSec + 7200L < state.lastSeenEpochSec) {
            return LicenseStatus.ClockTampered
        }

        if (nowEpochSec > state.lastSeenEpochSec) {
            store.save(state.copy(lastSeenEpochSec = nowEpochSec))
        }

        if (duration == LicenseDuration.LIFETIME) {
            return LicenseStatus.Active(
                duration = duration,
                activatedAtSec = state.activatedAtSec,
                expiresAtSec = 0L,
                daysRemaining = Int.MAX_VALUE
            )
        }

        if (nowEpochSec >= state.expiresAtSec) {
            return LicenseStatus.Expired(duration)
        }

        val remSec = (state.expiresAtSec - nowEpochSec).coerceAtLeast(0L)
        val daysRem = ceil(remSec / 86400.0).toInt().coerceAtLeast(1)
        return LicenseStatus.Active(
            duration = duration,
            activatedAtSec = state.activatedAtSec,
            expiresAtSec = state.expiresAtSec,
            daysRemaining = daysRem
        )
    }

    fun activateWithCode(rawCode: String, nowEpochSec: Long = System.currentTimeMillis() / 1000L): ActivationOutcome {
        val deviceId = getDeviceId()
        val state = store.load()
        val usedHashes = state.usedCodeHashes.toSet()

        return when (val res = LicenseCrypto.verifyOneTimeCode(deviceId, rawCode, nowEpochSec, usedHashes)) {
            is VerificationResult.AlreadyUsed -> {
                ActivationOutcome.Failure("این کد یک‌بارمصرف قبلاً استفاده شده است. لطفاً از داده‌یار آتنتیکیتور کد جدید بگیرید.")
            }
            is VerificationResult.InvalidOrExpired -> {
                ActivationOutcome.Failure("کد نامعتبر است، منقضی شده یا برای این دستگاه صادر نشده است.")
            }
            is VerificationResult.Valid -> {
                val expiresAt = if (res.duration == LicenseDuration.LIFETIME) {
                    0L
                } else {
                    nowEpochSec + res.duration.days * 86400L
                }
                val sig = LicenseCrypto.signLicenseState(
                    deviceId = deviceId,
                    planCode = res.duration.code,
                    activatedAtSec = nowEpochSec,
                    expiresAtSec = expiresAt
                )
                val updatedUsed = (state.usedCodeHashes + res.codeHash).takeLast(200)
                val nextState = state.copy(
                    planCode = res.duration.code,
                    activatedAtSec = nowEpochSec,
                    expiresAtSec = expiresAt,
                    lastSeenEpochSec = nowEpochSec,
                    stateSignature = sig,
                    usedCodeHashes = updatedUsed
                )
                store.save(nextState)
                val daysRem = if (res.duration == LicenseDuration.LIFETIME) Int.MAX_VALUE else res.duration.days
                ActivationOutcome.Success(
                    LicenseStatus.Active(
                        duration = res.duration,
                        activatedAtSec = nowEpochSec,
                        expiresAtSec = expiresAt,
                        daysRemaining = daysRem
                    )
                )
            }
        }
    }

    companion object {
        @SuppressLint("HardwareIds")
        private fun resolveAndroidDeviceSeed(context: Context): String {
            return runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
            }.getOrDefault("")
        }
    }
}
