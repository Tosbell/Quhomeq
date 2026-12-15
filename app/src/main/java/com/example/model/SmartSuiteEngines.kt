package com.example.model

import kotlin.math.abs

/**
 * Pure, zero-dependency mathematical expression evaluator and universal search helper
 * powering QuHome's instant calculator and cross-app search bar.
 */
object UniversalSearchEngine {

    /**
     * Evaluates basic arithmetic expressions like "245*18", "(120 + 45) / 3", "15% of 200", or "99.5 - 14.2".
     * Returns a cleanly formatted result string, or null if the query is not a math expression.
     */
    fun evaluateMathQuery(rawQuery: String): String? {
        val cleaned = rawQuery.trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
        if (cleaned.length < 3) return null
        // Must contain at least one operator and only math characters
        if (!cleaned.any { it in "+-*/%^" }) return null
        if (!cleaned.any { it.isDigit() }) return null

        // Handle "X% of Y" shorthand
        val pctOfMatch = Regex("""^\s*(\d+(?:\.\d+)?)\s*%\s*(?:of\s+)?(\d+(?:\.\d+)?)\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(cleaned)
        if (pctOfMatch != null) {
            val pct = pctOfMatch.groupValues[1].toDoubleOrNull() ?: return null
            val base = pctOfMatch.groupValues[2].toDoubleOrNull() ?: return null
            return formatNumber((pct / 100.0) * base)
        }

        if (!cleaned.all { it.isDigit() || it in "+-*/().% " }) return null

        return try {
            val parser = ExprParser(cleaned.replace(" ", ""))
            val value = parser.parseExpression()
            if (!parser.isAtEnd() || value.isNaN() || value.isInfinite()) null
            else formatNumber(value)
        } catch (_: Exception) {
            null
        }
    }

    private fun formatNumber(value: Double): String {
        val rounded = kotlin.math.round(value)
        return if (abs(value - rounded) < 1e-9 && abs(rounded) < 1e15) {
            rounded.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value)
                .trimEnd('0')
                .trimEnd('.')
        }
    }

    private class ExprParser(private val s: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        fun parseExpression(): Double {
            var left = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; left += parseTerm() }
                    '-' -> { pos++; left -= parseTerm() }
                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; left *= parseFactor() }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        if (abs(divisor) < 1e-12) return Double.NaN
                        left /= divisor
                    }
                    '%' -> {
                        pos++
                        val rhs = parseFactor()
                        left = (left / 100.0) * rhs
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseFactor(): Double {
            if (pos >= s.length) throw IllegalArgumentException("Unexpected end")
            if (s[pos] == '+') { pos++; return parseFactor() }
            if (s[pos] == '-') { pos++; return -parseFactor() }
            if (s[pos] == '(') {
                pos++
                val v = parseExpression()
                if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("Unclosed paren")
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("Expected number")
            var num = s.substring(start, pos).toDouble()
            if (pos < s.length && s[pos] == '%' && (pos + 1 >= s.length || !s[pos + 1].isDigit())) {
                pos++
                num /= 100.0
            }
            return num
        }
    }
}

/**
 * T9 Smart Dialer matcher: converts typed keypad digits (2–9) into name matches
 * as well as direct phone number substring matches.
 */
object T9DialerEngine {
    private fun charToT9Digit(c: Char): Char? = when (c.uppercaseChar()) {
        'A', 'B', 'C' -> '2'
        'D', 'E', 'F' -> '3'
        'G', 'H', 'I' -> '4'
        'J', 'K', 'L' -> '5'
        'M', 'N', 'O' -> '6'
        'P', 'Q', 'R', 'S' -> '7'
        'T', 'U', 'V' -> '8'
        'W', 'X', 'Y', 'Z' -> '9'
        in '0'..'9' -> c
        else -> null
    }

    fun toT9Digits(text: String): String = buildString(text.length) {
        for (c in text) {
            charToT9Digit(c)?.let { append(it) }
        }
    }

    fun matchContacts(rawDigits: String, contacts: List<ContactRecord>, limit: Int = 5): List<ContactRecord> {
        val digits = rawDigits.filter { it.isDigit() }
        if (digits.isEmpty()) return emptyList()

        val scored = contacts.mapNotNull { contact ->
            val phoneDigits = contact.phoneNumber.filter { it.isDigit() }
            val nameT9 = toT9Digits(contact.name)
            val wordStartsT9 = contact.name
                .split(' ', '-', '_')
                .filter { it.isNotBlank() }
                .map { toT9Digits(it) }

            val score = when {
                phoneDigits.startsWith(digits) -> 100
                nameT9.startsWith(digits) -> 95
                wordStartsT9.any { it.startsWith(digits) } -> 90
                phoneDigits.contains(digits) -> 80
                nameT9.contains(digits) -> 70
                else -> 0
            }
            if (score > 0) (score + if (contact.isFavorite) 5 else 0) to contact else null
        }

        return scored
            .sortedWith(compareByDescending<Pair<Int, ContactRecord>> { it.first }.thenBy { it.second.name.lowercase() })
            .take(limit)
            .map { it.second }
    }
}

/**
 * Extracts 4-to-8-digit verification / OTP codes from incoming SMS messages for 1-tap copy.
 */
object OtpExtractor {
    private val contextKeywords = listOf(
        "otp", "code", "verify", "verification", "passcode", "pin", "login", "auth", "2fa", "security", "token", "confirm"
    )
    private val explicitCodeRegex = Regex(
        """(?:code|otp|pin|passcode|token|verify|verification)[^0-9A-Za-z]{0,12}(\d{4,8})\b""",
        RegexOption.IGNORE_CASE
    )
    private val standaloneDigitsRegex = Regex("""\b(\d{4,8})\b""")

    fun extractOtp(messageBody: String): String? {
        if (messageBody.length > 360) return null
        val lower = messageBody.lowercase()
        val explicit = explicitCodeRegex.find(messageBody)?.groupValues?.getOrNull(1)
        if (!explicit.isNullOrBlank()) return explicit

        if (contextKeywords.none { lower.contains(it) }) return null
        // Avoid picking obvious years like 2025/2026 unless no other candidate exists
        val candidates = standaloneDigitsRegex.findAll(messageBody)
            .map { it.groupValues[1] }
            .filterNot { it.length == 4 && (it.startsWith("19") || it.startsWith("20")) }
            .toList()
        return candidates.firstOrNull()
    }
}
