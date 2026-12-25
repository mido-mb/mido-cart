package com.example.data.util

import android.net.Uri
import com.example.data.model.QrPayPayload
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale

object CardCryptoUtils {
    private val secureRandom = SecureRandom()

    private val avatarPalette = listOf(
        "#0EA5E9", "#0284C7", "#1D4ED8", "#0891B2", "#2563EB", "#0B3C7A"
    )

    fun generateSecretCardNumber(): String {
        // 15 digits starting with 5140 (MIDO virtual prefix) + Luhn check digit
        val prefix = StringBuilder("5140")
        repeat(11) {
            prefix.append(secureRandom.nextInt(10))
        }
        val checkDigit = computeLuhnCheckDigit(prefix.toString())
        prefix.append(checkDigit)
        return prefix.toString()
    }

    private fun computeLuhnCheckDigit(partial: String): Int {
        var sum = 0
        for (i in partial.indices.reversed()) {
            var digit = partial[i] - '0'
            val posFromRight = partial.length - i
            if (posFromRight % 2 == 1) {
                digit *= 2
                if (digit > 9) digit -= 9
            }
            sum += digit
        }
        return (10 - (sum % 10)) % 10
    }

    fun generateCvv(): String {
        val num = 100 + secureRandom.nextInt(900)
        return String.format(Locale.US, "%03d", num)
    }

    fun generateExpiry(): String {
        val cal = Calendar.getInstance()
        val month = 1 + cal.get(Calendar.MONTH)
        val year = (cal.get(Calendar.YEAR) + 4) % 100
        return String.format(Locale.US, "%02d/%02d", month, year)
    }

    fun randomAvatarColorHex(): String = avatarPalette[secureRandom.nextInt(avatarPalette.size)]

    fun formatCardNumber(raw: String, revealed: Boolean): String {
        if (!revealed) {
            val last4 = raw.takeLast(4).padStart(4, '•')
            return "••••  ••••  ••••  $last4"
        }
        val digits = raw.filter { it.isDigit() }.padEnd(16, '0').take(16)
        return digits.chunked(4).joinToString("  ")
    }

    fun encodePayQr(uid: String, displayName: String, cardLast4: String): String {
        // Strictly public transfer metadata — NEVER includes the secret card number or CVV!
        val safeName = displayName.trim().take(32)
        return Uri.Builder()
            .scheme("mido")
            .authority("pay")
            .appendQueryParameter("v", "1")
            .appendQueryParameter("uid", uid)
            .appendQueryParameter("last4", cardLast4.takeLast(4))
            .appendQueryParameter("name", safeName)
            .build()
            .toString()
    }

    fun decodePayQr(raw: String): QrPayPayload? {
        return try {
            val uri = Uri.parse(raw.trim())
            if (uri.scheme != "mido" || uri.authority != "pay") return null
            val uid = uri.getQueryParameter("uid")?.takeIf {
                it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))
            } ?: return null
            val last4 = uri.getQueryParameter("last4")?.takeIf {
                it.matches(Regex("^[0-9]{4}$"))
            } ?: "0000"
            val name = uri.getQueryParameter("name")?.trim()?.take(40).orEmpty()
                .ifBlank { "محفظة ميدو" }
            QrPayPayload(recipientUid = uid, displayName = name, cardLast4 = last4)
        } catch (_: Exception) {
            null
        }
    }

    fun currentUtcEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    fun formatMc(amount: Long): String {
        return String.format(Locale.US, "%,d", amount)
    }

    fun normalizeGiftCode(input: String): String =
        input.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_\\-]"), "")
}
