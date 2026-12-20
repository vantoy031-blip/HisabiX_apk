package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyFormatter {
    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val bnIdx = BENGALI_DIGITS.indexOf(ch)
            if (bnIdx >= 0) {
                sb.append(('0' + bnIdx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Format an amount in Poisha (1 BDT = 100 Poisha) using Bangladeshi/South Asian grouping (e.g., ১,২৫,০০০).
     */
    fun formatPoisha(
        poisha: Long,
        showSymbol: Boolean = true,
        showSign: Boolean = false,
        useBengaliDigits: Boolean = true,
        forceDecimals: Boolean = false
    ): String {
        val negative = poisha < 0
        val absPoisha = if (negative) {
            if (poisha == Long.MIN_VALUE) Long.MAX_VALUE else -poisha
        } else poisha

        val taka = absPoisha / 100L
        val remPoisha = absPoisha % 100L

        val groupedTaka = formatSouthAsianGrouping(taka)
        val rawNumber = if (remPoisha != 0L || forceDecimals) {
            val frac = remPoisha.toString().padStart(2, '0')
            "$groupedTaka.$frac"
        } else {
            groupedTaka
        }

        val localized = if (useBengaliDigits) toBengaliDigits(rawNumber) else rawNumber
        val prefix = when {
            negative -> "-"
            showSign && poisha > 0 -> "+"
            else -> ""
        }
        val symbol = if (showSymbol) "৳" else ""
        return "$prefix$symbol$localized"
    }

    /**
     * Format Poisha compactly for chart axis labels (e.g. ৫হ, ১.২ল, ৫০ক).
     */
    fun formatCompactPoisha(poisha: Long, useBengaliDigits: Boolean = true): String {
        val absTaka = kotlin.math.abs(poisha) / 100.0
        val sign = if (poisha < 0) "-" else ""
        val raw = when {
            absTaka >= 10_000_000 -> "${trimZero(absTaka / 10_000_000.0)}কো"
            absTaka >= 100_000 -> "${trimZero(absTaka / 100_000.0)}ল"
            absTaka >= 1_000 -> "${trimZero(absTaka / 1_000.0)}হা"
            else -> absTaka.toLong().toString()
        }
        val localized = if (useBengaliDigits) toBengaliDigits(raw) else raw
        return "$sign৳$localized"
    }

    private fun trimZero(value: Double): String {
        val bd = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP)
        val str = bd.toPlainString()
        return if (str.endsWith(".0")) str.dropLast(2) else str
    }

    private fun formatSouthAsianGrouping(number: Long): String {
        val s = number.toString()
        if (s.length <= 3) return s
        val lastThree = s.substring(s.length - 3)
        val rest = s.substring(0, s.length - 3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count % 2 == 0 && i != 0) {
                sb.append(',')
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    /**
     * Parse user-typed BDT amount (accepts English or Bengali digits, commas, up to 2 decimal places)
     * into exact Poisha (Long). Returns null if invalid or <= 0 (unless allowZero = true).
     */
    fun parseTakaToPoisha(input: String, allowZero: Boolean = false): Long? {
        val cleaned = toEnglishDigits(input)
            .replace(",", "")
            .replace("৳", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        if (!cleaned.matches(Regex("^\\d+(\\.\\d{0,2})?$"))) return null
        return try {
            val bd = BigDecimal(cleaned)
            val poisha = bd.multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (allowZero) {
                if (poisha >= 0) poisha else null
            } else {
                if (poisha > 0) poisha else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun formatCount(count: Int, useBengaliDigits: Boolean = true): String {
        val raw = count.toString()
        return if (useBengaliDigits) toBengaliDigits(raw) else raw
    }

    /**
     * Extract the first complete Unicode grapheme cluster so Bengali vowel signs (kar)
     * and conjuncts are never split awkwardly inside avatar circles.
     */
    fun firstGrapheme(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "?"
        val it = java.text.BreakIterator.getCharacterInstance()
        it.setText(trimmed)
        val end = it.next()
        return if (end != java.text.BreakIterator.DONE && end > 0) {
            trimmed.substring(0, end)
        } else {
            trimmed.first().toString()
        }
    }

    fun poishaToInputString(poisha: Long): String {
        if (poisha == 0L) return ""
        val taka = poisha / 100L
        val rem = kotlin.math.abs(poisha % 100L)
        return if (rem == 0L) {
            taka.toString()
        } else {
            "$taka.${rem.toString().padStart(2, '0')}"
        }
    }
}
