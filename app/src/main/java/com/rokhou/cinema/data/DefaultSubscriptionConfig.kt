package com.rokhou.cinema.data

import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionStatus
import com.rokhou.cinema.model.SubscriptionType
import java.util.Base64

/**
 * Isolated holder for the default built-in SilverVPN Stalker / MAG Portal subscription.
 *
 * Security note: Any portal URL or MAC address embedded inside a client APK (even
 * XOR/Base64 masked) can be recovered via reverse engineering. Long-term production
 * protection requires moving provider access behind a secured backend proxy.
 */
object DefaultSubscriptionConfig {
    const val DEFAULT_SUB_ID = "rokhou_default_silvervpn"
    const val DEFAULT_SUB_NAME = "SilverVPN"
    const val LEGACY_XTREAM_DEFAULT_ID = "rokhou_default_xtream"
    const val CURRENT_DEFAULT_VERSION = 2

    private val mask = byteArrayOf(0x52, 0x4B, 0x43, 0x69, 0x6E, 0x65, 0x6D, 0x61)

    // Pre-encoded Base64(XOR(UTF-8)) values for SilverVPN Stalker / MAG Portal
    private val encodedPortalUrl = "Oj83GVRKQjI7JzUMHBMdD3wmJlNWVQ=="
    private val encodedMacAddress = "Ynt5WC9fWlhoDnpTWSNXU2o="

    private fun decode(b64: String): String {
        val raw = Base64.getDecoder().decode(b64)
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            out[i] = (raw[i].toInt() xor mask[i % mask.size].toInt()).toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    internal fun encodeForMask(plain: String): String {
        val raw = plain.toByteArray(Charsets.UTF_8)
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            out[i] = (raw[i].toInt() xor mask[i % mask.size].toInt()).toByte()
        }
        return Base64.getEncoder().encodeToString(out)
    }

    fun createDefaultSubscription(): Subscription = Subscription(
        id = DEFAULT_SUB_ID,
        name = DEFAULT_SUB_NAME,
        type = SubscriptionType.STALKER,
        serverUrl = decode(encodedPortalUrl).trimEnd('/'),
        username = "",
        password = "",
        macAddress = decode(encodedMacAddress).uppercase(),
        isActive = true,
        status = SubscriptionStatus.ACTIVE,
        isBuiltIn = true,
    )

    /**
     * Strips sensitive credentials, MAC addresses, and full stream/portal URLs from
     * any error message before showing it in the UI or storing it in subscription metadata.
     */
    fun redactSensitive(message: String, subscription: Subscription? = null): String {
        var clean = message
        val urlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
        clean = urlRegex.replace(clean) { match ->
            val scheme = match.value.substringBefore("://", "http")
            "$scheme://[redacted]"
        }
        // Redact any MAC address pattern (XX:XX:XX:XX:XX:XX)
        val macRegex = Regex("""([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}""")
        clean = macRegex.replace(clean, "**:**:**:**:**:**")

        if (subscription != null) {
            val secrets = listOf(subscription.password, subscription.username, subscription.macAddress)
                .map { it.trim() }
                .filter { it.length >= 3 }
            for (s in secrets) {
                clean = clean.replace(s, "***", ignoreCase = true)
            }
            val base = subscription.normalizedBaseUrl()
            if (base.length >= 8) {
                clean = clean.replace(base, "[server]", ignoreCase = true)
            }
            val hostOnly = base.substringAfter("://", "").substringBefore('/').substringBefore(':')
            if (hostOnly.length >= 4) {
                clean = clean.replace(hostOnly, "[server]", ignoreCase = true)
            }
        }
        clean = clean.replace(Regex("""(password|pass|username|user|token|mac)=[^&\s]+""", RegexOption.IGNORE_CASE)) {
            "${it.groupValues[1]}=***"
        }
        return clean.take(180)
    }
}
