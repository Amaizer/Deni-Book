package com.example.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

object MoneyUtils {

    /**
     * Parses a user-entered KSh amount string into positive cents.
     * Returns null if empty, malformed, zero, or negative.
     */
    fun parsePositiveAmountCents(raw: String): Long? {
        val cleaned = raw.trim()
            .replace(",", "")
            .replace(" ", "")
            .replace("KSh", "", ignoreCase = true)
            .replace("Ksh", "", ignoreCase = true)
            .replace("KES", "", ignoreCase = true)
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0) return null
        val cents = (value * 100.0).roundToLong()
        return if (cents > 0L) cents else null
    }

    /**
     * Formats cents as KSh string, e.g., "KSh 1,250" or "KSh 1,250.50".
     */
    fun formatKsh(cents: Long, includeCurrency: Boolean = true): String {
        val safeCents = cents
        val absCents = if (safeCents < 0L) -safeCents else safeCents
        val whole = absCents / 100L
        val frac = absCents % 100L
        val intFormatter = NumberFormat.getIntegerInstance(Locale.US)
        val formattedWhole = intFormatter.format(whole)
        val number = if (frac == 0L) {
            formattedWhole
        } else {
            val fracStr = frac.toString().padStart(2, '0')
            "$formattedWhole.$fracStr"
        }
        val sign = if (safeCents < 0L) "-" else ""
        return if (includeCurrency) "${sign}KSh $number" else "$sign$number"
    }

    /**
     * Converts cents to a plain editable numeric input string (no commas).
     */
    fun toPlainInput(cents: Long): String {
        if (cents <= 0L) return ""
        val whole = cents / 100L
        val frac = cents % 100L
        return if (frac == 0L) {
            whole.toString()
        } else {
            "$whole.${frac.toString().padStart(2, '0')}"
        }
    }
}

object PhoneUtils {

    /**
     * Converts Kenyan phone numbers (07..., 01..., 7..., 1..., +254..., 254..., 00254...)
     * to international E.164 format with leading '+', e.g., "+254712345678".
     * Returns null if input is blank or does not contain enough digits.
     */
    fun normalizeForWhatsAppDisplay(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val hasLeadingPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length < 7) return null

        val e164Digits = when {
            // 00254XXXXXXXXX
            digits.startsWith("00254") && digits.length >= 14 -> digits.removePrefix("00")
            // +25407... or 25407... (common typo with extra 0 after country code)
            digits.startsWith("2540") && (digits.length == 13) -> "254" + digits.substring(4)
            // +2547... or +2541...
            digits.startsWith("254") && digits.length == 12 -> digits
            // Local Kenyan 07XXXXXXXX or 01XXXXXXXX (10 digits)
            (digits.startsWith("07") || digits.startsWith("01")) && digits.length == 10 ->
                "254" + digits.substring(1)
            // Local Kenyan without leading 0: 7XXXXXXXX or 1XXXXXXXX (9 digits)
            (digits.startsWith("7") || digits.startsWith("1")) && digits.length == 9 ->
                "254$digits"
            // Fallback for any other leading 0 local Kenyan number (10 digits)
            digits.startsWith("0") && digits.length == 10 ->
                "254" + digits.substring(1)
            // Other international numbers explicitly prefixed with +
            hasLeadingPlus -> digits
            else -> digits
        }

        return "+$e164Digits"
    }

    /**
     * Returns digits-only international number suitable for https://wa.me/<digits> links.
     */
    fun toWhatsAppWaMeDigits(raw: String): String? {
        return normalizeForWhatsAppDisplay(raw)?.removePrefix("+")
    }

    /**
     * Cleans phone number for SMS smsto: intent.
     */
    fun toSmsAddress(raw: String): String? {
        return normalizeForWhatsAppDisplay(raw)
    }
}
