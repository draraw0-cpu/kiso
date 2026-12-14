package com.example.data

import com.example.model.InstalledAppInfo
import com.example.model.SpotlightResult
import java.text.DecimalFormat
import java.text.Normalizer
import kotlin.math.pow

object SpotlightEngine {

    private val numberFormat = DecimalFormat("#,##0.####")

    private val quickCommands = listOf(
        SpotlightResult.QuickCommand("gamespace", "Mở Không gian Trò chơi", "Tối ưu RAM, theo dõi °C/Hz & thư viện game"),
        SpotlightResult.QuickCommand("edge_panel", "Mở Bảng công cụ nhanh", "Đèn pin, âm lượng, Wi-Fi, Bluetooth & gần đây"),
        SpotlightResult.QuickCommand("presets", "Mở Studio Preset 1 Chạm", "Đổi toàn bộ theme, hình nền & widget"),
        SpotlightResult.QuickCommand("customizer", "Tùy biến Kira Launcher", "Lưới, kiểu icon, cử chỉ & Material You"),
        SpotlightResult.QuickCommand("vault", "Mở Két Ẩn Ứng Dụng", "Bảo vệ ứng dụng riêng tư bằng mã PIN"),
        SpotlightResult.QuickCommand("toggle_dark", "Chuyển Sáng / Tối", "Đổi chế độ nền nhanh tức thì"),
        SpotlightResult.QuickCommand("default_home", "Đặt làm Launcher mặc định", "Mở cài đặt Home Android 14+")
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

        // 1. Live math expression evaluation
        evaluateMathExpression(query)?.let { answer ->
            results.add(SpotlightResult.MathAnswer(query, answer))
        }

        // 2. Unit conversion (e.g. "10 km to mi", "32 c to f", "50 kg to lb")
        evaluateUnitConversion(query)?.let { converted ->
            results.add(SpotlightResult.UnitConversion(query, converted))
        }

        // 3. Fuzzy / diacritic-insensitive app matches
        val normalizedQuery = normalizeText(query)
        val matchedApps = visibleApps
            .mapNotNull { app ->
                val normLabel = normalizeText(app.label)
                val normPkg = app.packageName.lowercase()
                val score = when {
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

        // 4. Matching quick commands
        val matchedCommands = quickCommands.filter {
            normalizeText(it.title).contains(normalizedQuery) ||
                normalizeText(it.subtitle).contains(normalizedQuery)
        }
        results.addAll(matchedCommands)

        // 5. Web search fallback
        results.add(SpotlightResult.WebSearch(query))

        return results
    }

    private fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").replace("đ", "d")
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
        val match = Regex("""^(-?\d+(?:\.\d+)?)\s*([a-zA-Z]+)\s+(?:to|sang|->|=)\s+([a-zA-Z]+)$""", RegexOption.IGNORE_CASE)
            .matchEntire(raw.trim()) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = match.groupValues[2].lowercase()
        val to = match.groupValues[3].lowercase()
        val converted: Double? = when (from to to) {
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
            else -> null
        }
        return converted?.let { "${numberFormat.format(it)} ${to.uppercase()}" }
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
