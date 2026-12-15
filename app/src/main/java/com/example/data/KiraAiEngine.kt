package com.example.data

import android.util.Log
import com.example.model.AiHomeOrganizationPlan
import com.example.model.AiProposedFolder
import com.example.model.AiSuggestedAction
import com.example.model.AppCustomization
import com.example.model.DeviceTelemetry
import com.example.model.GameSessionRecord
import com.example.model.GamingAiAdvice
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.model.SmartShelfBriefing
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
 * Kira Intelligence AI 2.0 (Firebase AI Logic — gemini-4-hydrogen + gemini-3.5-flash-lite failover).
 * - Multi-intent Spotlight AI: 4-Skin switching, 5 Built-in Widget placement, OS commands & Semantic App matching.
 * - Smart Shelf Contextual Briefing (structured Schema.obj JSON).
 * - Game Space Pro 3.0 Thermal & Session History Advisor (structured Schema.obj JSON).
 */
class KiraAiEngine {

    private val spotlightInstruction = content {
        text(
            """
            Bạn là Kira AI 2.0 — trợ lý thông minh tích hợp sâu trong Kira OS Launcher 6.0 trên Android.
            Quy tắc trả lời:
            - Trả lời bằng tiếng Việt tự nhiên, ngắn gọn, rõ ràng trong 2 đến 4 câu.
            - Không dùng markdown rườm rà.
            - Nếu yêu cầu khớp một hành động của Launcher, gắn ĐÚNG 1 thẻ ở cuối câu trả lời từ danh sách:
              [[CMD:skin_liquid]] (chuyển Skin Liquid Glass HyperOS/iOS)
              [[CMD:skin_material]] (chuyển Skin Material You Pure chuẩn Pixel)
              [[CMD:skin_cyber]] (chuyển Skin Cyber Mono chuẩn Nothing OS)
              [[CMD:skin_niagara]] (chuyển Skin Niagara Flow 1 tay)
              [[CMD:add_widget_clock]] (thêm Widget Đồng hồ Flagship lên Home)
              [[CMD:add_widget_battery]] (thêm Widget Vòng Pin & Thiết bị lên Home)
              [[CMD:add_widget_media]] (thêm Widget Điều khiển Nhạc lên Home)
              [[CMD:add_widget_notes]] (thêm Widget Ghi chú Đám mây lên Home)
              [[CMD:add_widget_game]] (thêm Widget Khởi chạy Game nhanh lên Home)
              [[CMD:add_widget_calendar]] (thêm Widget Lịch & Đếm ngược sự kiện lên Home)
              [[CMD:add_widget_worldclock]] (thêm Widget Đồng hồ Thế giới & Thống kê lên Home)
              [[CMD:add_widget_toggles]] (thêm Thanh Bật/Tắt nhanh Đèn pin/Wi-Fi/Bluetooth lên Home)
              [[CMD:ai_organize_home]] (AI tự động gom nhóm thư mục và sắp xếp Màn hình chính)
              [[CMD:toggle_dark]] (chuyển chế độ sáng/tối)
              [[CMD:gamespace]] (mở Không gian Trò chơi)
              [[CMD:studio]] (mở Cài đặt & Tùy biến)
              [[CMD:wallpaper]] (đổi hình nền)
              [[CMD:page_manager]] (mở Quản lý trang Home)
              [[CMD:default_home]] (đặt Kira làm Launcher mặc định)
            - Nếu người dùng mô tả công dụng để tìm một ứng dụng có trong danh sách ứng dụng cài trên máy được cung cấp, hãy gắn đúng 1 thẻ ở cuối: [[APP:package.name.chinh.xac]] (chỉ chọn packageName có thật trong danh sách).
            Chỉ gắn thẻ khi ý định thực sự khớp.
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

    private val briefingSchema = Schema.obj(
        properties = mapOf(
            "greeting" to Schema.string(description = "Lời chào ngữ cảnh siêu ngắn gọn theo khung giờ bằng tiếng Việt"),
            "summary" to Schema.string(description = "1-2 câu tóm tắt tình trạng máy, pin/nhiệt độ, thông báo hoặc ghi chú cần ưu tiên"),
            "actionCommandId" to Schema.enumeration(
                values = listOf("none", "gamespace", "studio", "toggle_dark", "wallpaper", "add_widget_battery", "add_widget_notes"),
                description = "Hành động gợi ý phù hợp nhất hoặc none"
            ),
            "actionLabel" to Schema.string(description = "Nhãn nút hành động ngắn gọn bằng tiếng Việt (rỗng nếu none)")
        )
    )

    private fun createBriefingModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = briefingSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryBriefingModel by lazy {
        createBriefingModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackBriefingModel by lazy {
        createBriefingModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val gamingAdviceSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Nhận định ngắn 1 câu về trạng thái nhiệt, RAM và lịch sử chơi game bằng tiếng Việt"),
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

    private val homeOrganizerSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "1-2 câu mô tả ngắn bằng tiếng Việt về chiến lược gom nhóm bố cục gọn gàng"),
            "dockPackages" to Schema.array(
                items = Schema.string(),
                description = "Đúng 4 đến 5 packageName thiết yếu nhất để đặt trên thanh Dock (chỉ lấy từ danh sách đã cài)"
            ),
            "folders" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Tên thư mục ngắn 1-2 từ bằng tiếng Việt (VD: Kết nối, Công việc, Giải trí, Công cụ)"),
                        "packages" to Schema.array(
                            items = Schema.string(),
                            description = "Danh sách 2 đến 8 packageName thuộc thư mục này (chỉ lấy từ danh sách đã cài)"
                        )
                    )
                ),
                description = "3 đến 5 thư mục chủ đề gọn gàng cho Màn hình chính"
            )
        )
    )

    private fun createOrganizerModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = homeOrganizerSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryOrganizerModel by lazy {
        createOrganizerModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackOrganizerModel by lazy {
        createOrganizerModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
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
     * Streams Spotlight AI 2.0 responses with Skin switching, Widget placement & Semantic App Finder.
     */
    suspend fun askSpotlightStream(
        query: String,
        installedApps: List<InstalledAppInfo>,
        activeSkin: KiraVisualSkin,
        onChunk: (displayText: String) -> Unit
    ): Pair<String, AiSuggestedAction?> {
        val appCatalog = installedApps.take(45).joinToString(", ") { "${it.label}=${it.packageName}" }
        val enrichedPrompt = buildString {
            appendLine("Skin hiện tại: ${activeSkin.displayName}")
            if (appCatalog.isNotEmpty()) {
                appendLine("Danh sách ứng dụng đã cài (Tên=packageName): $appCatalog")
            }
            appendLine("Yêu cầu người dùng: $query")
        }

        val rawFull = runWithFallback(primarySpotlightModel, fallbackSpotlightModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(stripActionTags(buffer.toString()))
                }
            }
            buffer.toString()
        }
        val action = extractActionTag(rawFull, installedApps)
        val cleanText = stripActionTags(rawFull).trim()
        return cleanText to action
    }

    /**
     * Generates a contextual Smart Shelf AI Briefing card from live device telemetry, unread notifications & notes.
     */
    suspend fun generateSmartShelfBriefing(
        telemetry: DeviceTelemetry,
        unreadNotifications: Int,
        pendingNotesCount: Int,
        activeSkin: KiraVisualSkin
    ): SmartShelfBriefing {
        val prompt = buildString {
            appendLine("Tạo thẻ tóm tắt ngữ cảnh siêu gọn cho màn hình Kệ thông minh Kira OS Launcher:")
            appendLine("- Thời gian: ${telemetry.timeText}, ${telemetry.dateText} (giờ: ${telemetry.hourOfDay}h)")
            appendLine("- Pin: ${telemetry.batteryPercent}% (${if (telemetry.charging) "đang sạc" else "chưa sạc"}), nhiệt độ: ${telemetry.batteryTempC.toInt()}°C")
            appendLine("- RAM trống: ${telemetry.ramAvailableGb}GB (đang dùng ${telemetry.ramUsedPercent}%)")
            appendLine("- Thông báo chưa đọc: $unreadNotifications")
            appendLine("- Ghi chú chưa hoàn thành: $pendingNotesCount")
            appendLine("- Skin hiện tại: ${activeSkin.displayName}")
        }

        val jsonString = runWithFallback(primaryBriefingModel, fallbackBriefingModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val cmd = json.optString("actionCommandId", "none")
        val label = json.optString("actionLabel", "")
        return SmartShelfBriefing(
            greeting = json.getString("greeting"),
            summary = json.getString("summary"),
            actionCommandId = if (cmd == "none") "" else cmd,
            actionLabel = if (cmd == "none") "" else label
        )
    }

    /**
     * Requests structured JSON performance advice from real hardware telemetry + real Game Session history.
     */
    suspend fun analyzeGamingTelemetry(
        telemetry: DeviceTelemetry,
        gameNames: List<String>,
        recentSessions: List<GameSessionRecord> = emptyList()
    ): GamingAiAdvice {
        val prompt = buildString {
            appendLine("Phân tích thông số phần cứng Android thực tế và nhật ký phiên chơi để đưa ra khuyến nghị tối ưu:")
            appendLine("- Nhiệt độ pin: ${telemetry.batteryTempC}°C (Mức nhiệt hệ thống: ${telemetry.thermalLevel.label})")
            appendLine("- Pin: ${telemetry.batteryPercent}% (${if (telemetry.charging) "Đang sạc" else "Không sạc"})")
            appendLine("- RAM: Còn trống ${telemetry.ramAvailableGb}GB / ${telemetry.ramTotalGb}GB (Đang dùng ${telemetry.ramUsedPercent}%)")
            appendLine("- Tần số quét màn hình: ${telemetry.refreshRateHz}Hz")
            appendLine("- Độ trễ mạng: ${if (telemetry.networkPingMs > 0) "${telemetry.networkPingMs}ms" else "Chưa đo"}")
            if (gameNames.isNotEmpty()) {
                appendLine("- Các trò chơi trên máy: ${gameNames.take(5).joinToString(", ")}")
            }
            if (recentSessions.isNotEmpty()) {
                appendLine("- Nhật ký phiên chơi thực tế gần đây:")
                recentSessions.take(4).forEach { s ->
                    val sign = if (s.tempDeltaC >= 0f) "+" else ""
                    appendLine("  * ${s.gameLabel}: ${s.durationMinutes} phút, nhiệt $sign${String.format("%.1f", s.tempDeltaC)}°C, hao ${s.batteryDropPercent}% pin")
                }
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

    /**
     * Kira 6.5 Ultimate: Analyzes real installed apps + launch counts to propose thematic Vietnamese
     * Home folders and an ergonomic 4–5 app Dock. Strictly validates packages against installed apps.
     */
    suspend fun organizeHomeLayout(
        installedApps: List<InstalledAppInfo>,
        customizations: Map<String, AppCustomization>
    ): AiHomeOrganizationPlan {
        val validPkgSet = installedApps.map { it.packageName }.toHashSet()
        val catalogLines = installedApps.take(55).joinToString("\n") { app ->
            val count = customizations[app.packageName]?.launchCount ?: 0
            "- ${app.label} | ${app.packageName} | ${app.category.displayName} | mở ${count} lần"
        }
        val prompt = buildString {
            appendLine("Bạn là chuyên gia sắp xếp màn hình chính Kira OS Launcher.")
            appendLine("Hãy phân tích danh sách ứng dụng thật trên máy dưới đây và đề xuất:")
            appendLine("1) Thanh Dock tối ưu gồm 4-5 ứng dụng thiết yếu hoặc dùng nhiều nhất.")
            appendLine("2) 3 đến 5 thư mục gọn gàng theo chủ đề bằng tiếng Việt (tên ngắn gọn 1-2 từ), không trùng lặp ứng dụng với Dock.")
            appendLine("QUAN TRỌNG: Chỉ sử dụng đúng packageName có thật trong danh sách sau:")
            appendLine(catalogLines)
        }

        val jsonString = runWithFallback(primaryOrganizerModel, fallbackOrganizerModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val summary = json.optString("summary", "Đã sắp xếp gọn gàng theo thói quen sử dụng của bạn.").trim()
        val dockArr = json.optJSONArray("dockPackages")
        val dock = mutableListOf<String>()
        if (dockArr != null) {
            for (i in 0 until dockArr.length()) {
                val pkg = dockArr.optString(i).trim()
                if (pkg in validPkgSet && pkg !in dock && dock.size < 5) {
                    dock.add(pkg)
                }
            }
        }
        val dockSet = dock.toHashSet()
        val usedInFolders = HashSet<String>()
        val folders = mutableListOf<AiProposedFolder>()
        val foldersArr = json.optJSONArray("folders")
        if (foldersArr != null) {
            for (i in 0 until foldersArr.length()) {
                val obj = foldersArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim().take(24)
                val pkgArr = obj.optJSONArray("packages") ?: continue
                val pkgs = mutableListOf<String>()
                for (j in 0 until pkgArr.length()) {
                    val pkg = pkgArr.optString(j).trim()
                    if (pkg in validPkgSet && pkg !in dockSet && pkg !in usedInFolders && pkgs.size < 12) {
                        pkgs.add(pkg)
                        usedInFolders.add(pkg)
                    }
                }
                if (name.isNotEmpty() && pkgs.isNotEmpty() && folders.size < 6) {
                    folders.add(AiProposedFolder(name = name, packages = pkgs))
                }
            }
        }
        if (dock.isEmpty() && folders.isEmpty()) {
            throw IllegalStateException("Kira AI chưa tạo được phương án khớp với danh sách ứng dụng. Hãy thử lại.")
        }
        return AiHomeOrganizationPlan(
            summary = summary,
            dockPackages = dock,
            folders = folders
        )
    }

    private fun stripActionTags(raw: String): String {
        return raw
            .replace(Regex("""\[\[(?:CMD|APP):[^\]]+]]"""), "")
            .trimEnd()
    }

    private fun extractActionTag(raw: String, installedApps: List<InstalledAppInfo>): AiSuggestedAction? {
        val appMatch = Regex("""\[\[APP:([a-zA-Z0-9._-]+)]]""").find(raw)
        if (appMatch != null) {
            val pkg = appMatch.groupValues[1]
            val found = installedApps.firstOrNull { it.packageName == pkg }
            if (found != null) {
                return AiSuggestedAction(
                    commandId = "open_app:${found.packageName}",
                    label = "Mở ${found.label} ngay"
                )
            }
        }

        val match = Regex("""\[\[CMD:([a-z0-9_]+)]]""").find(raw) ?: return null
        val cmdId = match.groupValues[1]
        val label = when (cmdId) {
            "skin_liquid" -> "Chuyển Skin Liquid Glass"
            "skin_material" -> "Chuyển Skin Material You Pure"
            "skin_cyber" -> "Chuyển Skin Cyber Mono"
            "skin_niagara" -> "Chuyển Skin Niagara Flow"
            "add_widget_clock" -> "Thêm Widget Đồng hồ"
            "add_widget_battery" -> "Thêm Widget Vòng Pin"
            "add_widget_media" -> "Thêm Widget Nhạc"
            "add_widget_notes" -> "Thêm Widget Ghi chú"
            "add_widget_game" -> "Thêm Widget Game nhanh"
            "add_widget_calendar" -> "Thêm Widget Lịch & Đếm ngược"
            "add_widget_worldclock" -> "Thêm Widget Giờ Thế giới"
            "add_widget_toggles" -> "Thêm Thanh Bật/Tắt nhanh"
            "ai_organize_home" -> "Mở AI Sắp xếp Màn hình chính"
            "toggle_dark" -> "Chuyển Sáng / Tối ngay"
            "gamespace" -> "Mở Không gian Trò chơi"
            "studio" -> "Mở Cài đặt & Tùy biến"
            "flow_mode" -> "Chuyển sang Chế độ 1 tay"
            "grid_mode" -> "Chuyển sang Lưới Tự do"
            "wallpaper" -> "Đổi hình nền ngay"
            "page_manager" -> "Mở Quản lý trang Home"
            "default_home" -> "Đặt làm Launcher mặc định"
            else -> return null
        }
        return AiSuggestedAction(commandId = cmdId, label = label)
    }
}
