package com.example.data

import android.util.Log
import com.example.model.AiSuggestedAction
import com.example.model.DeviceTelemetry
import com.example.model.GamingAiAdvice
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "KiraAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Firebase AI Logic Engine for Kira Launcher 5.0.
 * - Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover
 *   to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 * - Streams real tokens for Spotlight AI Q&A and parses structured Schema.obj JSON for Gaming Advisor.
 * - Never returns mock/hardcoded placeholder AI responses; surfaces real errors cleanly.
 */
class KiraAiEngine {

    private val spotlightInstruction = content {
        text(
            """
            Bạn là Kira AI — trợ lý siêu gọn nhẹ tích hợp trực tiếp trong màn hình chính Kira OS Launcher trên Android.
            Quy tắc trả lời:
            - Trả lời bằng tiếng Việt tự nhiên, ngắn gọn, rõ ràng, dễ đọc trong 2 đến 5 câu (trừ khi người dùng hỏi chi tiết).
            - Không dùng markdown quá rườm rà.
            - Nếu người dùng yêu cầu thực hiện một thao tác của Launcher, hãy thêm ĐÚNG 1 thẻ lệnh ở cuối câu trả lời từ danh sách sau:
              [[CMD:toggle_dark]] (chuyển chế độ sáng/tối)
              [[CMD:gamespace]] (mở Không gian Trò chơi)
              [[CMD:studio]] (mở Cài đặt & Tùy biến)
              [[CMD:flow_mode]] (bật chế độ 1 tay Dòng chảy)
              [[CMD:grid_mode]] (bật chế độ Lưới OS)
              [[CMD:wallpaper]] (đổi hình nền)
              [[CMD:default_home]] (đặt làm Launcher mặc định)
            Chỉ gắn thẻ lệnh khi ý định của người dùng thực sự khớp với lệnh đó.
            """.trimIndent()
        )
    }

    private fun createSpotlightModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = spotlightInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primarySpotlightModel by lazy {
        createSpotlightModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackSpotlightModel by lazy {
        createSpotlightModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val gamingAdviceSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Nhận định ngắn 1 câu về trạng thái nhiệt và RAM hiện tại bằng tiếng Việt"),
            "recommendedProfile" to Schema.enumeration(
                values = listOf("PRO_GAMER", "BALANCED", "BATTERY_SAVER"),
                description = "Hồ sơ hiệu năng khuyến nghị"
            ),
            "tips" to Schema.array(
                items = Schema.string(),
                description = "2 đến 3 mẹo tối ưu cụ thể, thực tế dựa trên thông số máy bằng tiếng Việt"
            )
        )
    )

    private fun createGamingAdvisorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = gamingAdviceSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryGamingModel by lazy {
        createGamingAdvisorModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackGamingModel by lazy {
        createGamingAdvisorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams real-time Spotlight AI answer chunks and parses optional OS quick action tags.
     */
    suspend fun askSpotlightStream(
        query: String,
        onChunk: (displayText: String) -> Unit
    ): Pair<String, AiSuggestedAction?> {
        val rawFull = runWithFallback(primarySpotlightModel, fallbackSpotlightModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(query).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(stripActionTags(buffer.toString()))
                }
            }
            buffer.toString()
        }
        val action = extractActionTag(rawFull)
        val cleanText = stripActionTags(rawFull).trim()
        return cleanText to action
    }

    /**
     * Requests structured JSON performance advice from real Android hardware telemetry.
     */
    suspend fun analyzeGamingTelemetry(
        telemetry: DeviceTelemetry,
        gameNames: List<String>
    ): GamingAiAdvice {
        val prompt = buildString {
            appendLine("Phân tích thông số phần cứng Android thực tế sau và đưa ra khuyến nghị tối ưu khi chơi game:")
            appendLine("- Nhiệt độ pin: ${telemetry.batteryTempC}°C (Mức nhiệt hệ thống: ${telemetry.thermalLevel.label})")
            appendLine("- Pin: ${telemetry.batteryPercent}% (${if (telemetry.charging) "Đang sạc" else "Không sạc"})")
            appendLine("- RAM: Còn trống ${telemetry.ramAvailableGb}GB / ${telemetry.ramTotalGb}GB (Đang dùng ${telemetry.ramUsedPercent}%)")
            appendLine("- Tần số quét màn hình: ${telemetry.refreshRateHz}Hz")
            appendLine("- Độ trễ mạng: ${if (telemetry.networkPingMs > 0) "${telemetry.networkPingMs}ms" else "Chưa đo"}")
            if (gameNames.isNotEmpty()) {
                appendLine("- Các trò chơi trên máy: ${gameNames.take(5).joinToString(", ")}")
            }
        }

        val jsonString = runWithFallback(primaryGamingModel, fallbackGamingModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val headline = json.getString("headline")
        val profile = json.optString("recommendedProfile", "BALANCED")
        val tipsArr = json.getJSONArray("tips")
        val tips = (0 until tipsArr.length()).map { tipsArr.getString(it) }
        return GamingAiAdvice(
            headline = headline,
            recommendedProfile = profile,
            tips = tips
        )
    }

    private fun stripActionTags(raw: String): String {
        return raw.replace(Regex("""\[\[CMD:[a-z_]+]]"""), "").trimEnd()
    }

    private fun extractActionTag(raw: String): AiSuggestedAction? {
        val match = Regex("""\[\[CMD:([a-z_]+)]]""").find(raw) ?: return null
        val cmdId = match.groupValues[1]
        val label = when (cmdId) {
            "toggle_dark" -> "Chuyển Sáng / Tối ngay"
            "gamespace" -> "Mở Không gian Trò chơi"
            "studio" -> "Mở Cài đặt & Tùy biến"
            "flow_mode" -> "Chuyển sang Chế độ 1 tay"
            "grid_mode" -> "Chuyển sang Lưới OS"
            "wallpaper" -> "Đổi hình nền ngay"
            "default_home" -> "Đặt làm Launcher mặc định"
            else -> return null
        }
        return AiSuggestedAction(commandId = cmdId, label = label)
    }
}
