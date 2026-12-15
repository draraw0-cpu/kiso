package com.example.data

import com.example.model.InstalledAppInfo
import com.example.model.SpotlightResult
import java.text.DecimalFormat
import java.text.Normalizer
import kotlin.math.pow

object SpotlightEngine {

    private val numberFormat = DecimalFormat("#,##0.####")

    private val quickCommands = listOf(
        SpotlightResult.QuickCommand("ai_organize_home", "AI Tự động Sắp xếp Home", "Kira AI gom nhóm thư mục & tối ưu thanh Dock"),
        SpotlightResult.QuickCommand("gamespace", "Không gian Trò chơi Pro", "Cảm biến nhiệt, RAM, Hz, Ping & thư viện game"),
        SpotlightResult.QuickCommand("customizer", "Cài đặt & Tùy biến Kira", "Gói Icon Pack, sao lưu đám mây, bố cục & ứng dụng ẩn"),
        SpotlightResult.QuickCommand("wallpaper", "Đổi hình nền hệ thống", "Mở bộ chọn hình nền & hình nền động gốc"),
        SpotlightResult.QuickCommand("toggle_dark", "Chuyển giao diện Sáng / Tối", "Đổi tức thì giữa nền sáng và OLED tối"),
        SpotlightResult.QuickCommand("default_home", "Đặt làm Launcher mặc định", "Chọn Kira làm màn hình chính hệ thống")
    )

    fun search(
        rawQuery: String,
        visibleApps: List<InstalledAppInfo>
    ): List<SpotlightResult> {
        val query = rawQuery.trim()
        if (query.isEmpty()) {
            return quickCommands
        }

        val results = mutableListOf<SpotlightResult>()

        evaluateMathExpression(query)?.let { answer ->
            results.add(SpotlightResult.MathAnswer(query, answer))
        }

        evaluateUnitConversion(query)?.let { converted ->
            results.add(SpotlightResult.UnitConversion(query, converted))
        }

        val normalizedQuery = normalizeText(query)
        val matchedApps = visibleApps
            .mapNotNull { app ->
                val normLabel = normalizeText(app.label)
                val normPkg = app.packageName.lowercase()
                val score = when {
                    normLabel == normalizedQuery -> 4
                    normLabel.startsWith(normalizedQuery) -> 3
                    normLabel.contains(normalizedQuery) -> 2
                    isSubsequence(normalizedQuery, normLabel) || normPkg.contains(normalizedQuery) -> 1
                    else -> 0
                }
                if (score > 0) score to app else null
            }
            .sortedWith(compareByDescending<Pair<Int, InstalledAppInfo>> { it.first }.thenBy { it.second.label.lowercase() })
            .take(8)
            .map { SpotlightResult.AppMatch(it.second) }

        results.addAll(matchedApps)

        val matchedCommands = quickCommands.filter {
            normalizeText(it.title).contains(normalizedQuery) ||
                normalizeText(it.subtitle).contains(normalizedQuery)
        }
        results.addAll(matchedCommands)

        results.add(SpotlightResult.WebSearch(query))
        return results
    }

    fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace("đ", "d")
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.length < 2) return false
        var ni = 0
        for (ch in haystack) {
            if (ni < needle.length && ch == needle[ni]) ni++
        }
        return ni == needle.length
    }

    fun evaluateUnitConversion(raw: String): String? {
        val trimmed = raw.trim()
        // Explicit "10 km to mi"
        val explicit = Regex("""^(-?\d+(?:\.\d+)?)\s*([a-zA-Z]+)\s+(?:to|sang|->|=)\s+([a-zA-Z]+)$""", RegexOption.IGNORE_CASE)
            .matchEntire(trimmed)
        if (explicit != null) {
            val value = explicit.groupValues[1].toDoubleOrNull() ?: return null
            val from = explicit.groupValues[2].lowercase()
            val to = explicit.groupValues[3].lowercase()
            return convertPair(value, from, to)
        }
        // Smart shorthand "12km", "50usd", "32c", "10kg"
        val shorthand = Regex("""^(-?\d+(?:\.\d+)?)\s*(km|mi|kg|lb|c|f|usd|gb)$""", RegexOption.IGNORE_CASE)
            .matchEntire(trimmed)
        if (shorthand != null) {
            val value = shorthand.groupValues[1].toDoubleOrNull() ?: return null
            val from = shorthand.groupValues[2].lowercase()
            val defaultTo = when (from) {
                "km" -> "mi"
                "mi" -> "km"
                "kg" -> "lb"
                "lb" -> "kg"
                "c" -> "f"
                "f" -> "c"
                "usd" -> "vnd"
                "gb" -> "mb"
                else -> return null
            }
            return convertPair(value, from, defaultTo)
        }
        return null
    }

    private fun convertPair(value: Double, from: String, to: String): String? {
        val converted: Double = when (from to to) {
            "km" to "mi" -> value * 0.621371
            "mi" to "km" -> value * 1.60934
            "m" to "ft" -> value * 3.28084
            "ft" to "m" -> value / 3.28084
            "cm" to "in" -> value / 2.54
            "in" to "cm" -> value * 2.54
            "kg" to "lb" -> value * 2.20462
            "lb" to "kg" -> value / 2.20462
            "c" to "f" -> (value * 9.0 / 5.0) + 32.0
            "f" to "c" -> (value - 32.0) * 5.0 / 9.0
            "gb" to "mb" -> value * 1024.0
            "mb" to "gb" -> value / 1024.0
            "usd" to "vnd" -> value * 25400.0
            "vnd" to "usd" -> value / 25400.0
            else -> return null
        }
        return "${numberFormat.format(converted)} ${to.uppercase()}"
    }

    fun evaluateMathExpression(expr: String): String? {
        val cleaned = expr.replace(" ", "").replace("×", "*").replace("÷", "/")
        if (cleaned.length < 3 || !cleaned.any { it in "+-*/^%" }) return null
        if (!cleaned.all { it.isDigit() || it in "+-*/^%.()" }) return null
        return runCatching {
            val parser = MathParser(cleaned)
            val value = parser.parseExpression()
            if (!parser.isAtEnd() || value.isNaN() || value.isInfinite()) null
            else numberFormat.format(value)
        }.getOrNull()
    }

    private class MathParser(private val s: String) {
        private var pos = 0
        fun isAtEnd(): Boolean = pos >= s.length

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                x = when (s[pos]) {
                    '+' -> { pos++; x + parseTerm() }
                    '-' -> { pos++; x - parseTerm() }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (pos < s.length) {
                x = when (s[pos]) {
                    '*' -> { pos++; x * parsePower() }
                    '/' -> { pos++; x / parsePower() }
                    '%' -> { pos++; x % parsePower() }
                    else -> return x
                }
            }
            return x
        }

        private fun parsePower(): Double {
            var x = parseFactor()
            if (pos < s.length && s[pos] == '^') {
                pos++
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseFactor() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseFactor() }
            val start = pos
            return if (pos < s.length && s[pos] == '(') {
                pos++
                val x = parseExpression()
                if (pos < s.length && s[pos] == ')') pos++ else error("Missing )")
                x
            } else {
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                if (start == pos) error("Unexpected char")
                s.substring(start, pos).toDouble()
            }
        }
    }
}
