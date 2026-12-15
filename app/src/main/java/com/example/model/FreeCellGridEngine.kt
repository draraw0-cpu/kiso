package com.example.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-Kotlin Free-Cell Grid Engine powering Kira OS Launcher 6.5 Ultimate:
 * - Deterministic occupancy checks & placement search
 * - Skin-aware Widget Resize cycling with collision-free fallback
 * - Cross-page slot migration (Pages 1..4)
 * - Compact JSON serialization shared by DataStore & Firestore Cloud Backups
 */
object FreeCellGridEngine {

    const val DEFAULT_ROWS = 6
    const val MIN_PAGE = 1
    const val MAX_PAGE = 4

    fun supportedSpansFor(type: BuiltInWidgetType, gridCols: Int): List<Pair<Int, Int>> {
        val fullCols = gridCols.coerceIn(4, 5)
        return when (type) {
            BuiltInWidgetType.CLOCK_HERO -> listOf(fullCols to 2, fullCols to 1, 2 to 2)
            BuiltInWidgetType.BATTERY_RING -> listOf(2 to 2, fullCols to 1, fullCols to 2)
            BuiltInWidgetType.LIVE_MEDIA -> listOf(fullCols to 1, fullCols to 2)
            BuiltInWidgetType.QUICK_NOTES -> listOf(fullCols to 2, fullCols to 3, 2 to 2)
            BuiltInWidgetType.GAME_STRIP -> listOf(fullCols to 1, fullCols to 2)
            BuiltInWidgetType.CALENDAR_COUNTDOWN -> listOf(fullCols to 2, 2 to 2, fullCols to 1)
            BuiltInWidgetType.WORLD_CLOCK_FOCUS -> listOf(fullCols to 2, 2 to 2, fullCols to 1)
            BuiltInWidgetType.QUICK_TOGGLES -> listOf(fullCols to 1, 2 to 2)
        }
    }

    fun isAreaFree(
        slots: List<HomeGridSlot>,
        page: Int,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int,
        gridRows: Int = DEFAULT_ROWS,
        ignoreSlotId: String? = null
    ): Boolean {
        val safeCols = gridCols.coerceIn(4, 5)
        if (col < 0 || row < 0 || col + colSpan > safeCols || row + rowSpan > gridRows) {
            return false
        }
        return slots.none { other ->
            if (other.id == ignoreSlotId || other.page != page) return@none false
            val overlapX = col < (other.col + other.colSpan) && (col + colSpan) > other.col
            val overlapY = row < (other.row + other.rowSpan) && (row + rowSpan) > other.row
            overlapX && overlapY
        }
    }

    fun findFirstFreeCell(
        slots: List<HomeGridSlot>,
        page: Int,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int,
        gridRows: Int = DEFAULT_ROWS,
        ignoreSlotId: String? = null
    ): Pair<Int, Int>? {
        val safeCols = gridCols.coerceIn(4, 5)
        for (r in 0..(gridRows - rowSpan)) {
            for (c in 0..(safeCols - colSpan)) {
                if (isAreaFree(slots, page, c, r, colSpan, rowSpan, safeCols, gridRows, ignoreSlotId)) {
                    return c to r
                }
            }
        }
        return null
    }

    /**
     * Cycles a built-in widget through its supported dimensions on its current page.
     * Attempts in-place clamping first, then falls back to the nearest free cell on the same page.
     */
    fun resizeWidgetSlot(
        slots: List<HomeGridSlot>,
        slotId: String,
        gridCols: Int,
        gridRows: Int = DEFAULT_ROWS
    ): List<HomeGridSlot>? {
        val target = slots.firstOrNull { it.id == slotId && it.kind == HomeSlotKind.WIDGET } ?: return null
        val widgetType = safeEnumValueOf(target.refId, BuiltInWidgetType.CLOCK_HERO)
        val safeCols = gridCols.coerceIn(4, 5)
        val spans = supportedSpansFor(widgetType, safeCols)
        if (spans.size <= 1) return null

        val currentIdx = spans.indexOfFirst { (c, r) -> c == target.colSpan && r == target.rowSpan }
        val orderedCandidates = buildList {
            for (offset in 1..spans.size) {
                add(spans[(currentIdx.coerceAtLeast(0) + offset) % spans.size])
            }
        }

        for ((nextColSpan, nextRowSpan) in orderedCandidates) {
            if (nextColSpan == target.colSpan && nextRowSpan == target.rowSpan) continue
            val clampedCol = target.col.coerceIn(0, (safeCols - nextColSpan).coerceAtLeast(0))
            val clampedRow = target.row.coerceIn(0, (gridRows - nextRowSpan).coerceAtLeast(0))
            val placement = if (
                isAreaFree(slots, target.page, clampedCol, clampedRow, nextColSpan, nextRowSpan, safeCols, gridRows, target.id)
            ) {
                clampedCol to clampedRow
            } else {
                findFirstFreeCell(slots, target.page, nextColSpan, nextRowSpan, safeCols, gridRows, target.id)
            }
            if (placement != null) {
                return slots.map { slot ->
                    if (slot.id == target.id) {
                        slot.copy(
                            col = placement.first,
                            row = placement.second,
                            colSpan = nextColSpan,
                            rowSpan = nextRowSpan
                        )
                    } else {
                        slot
                    }
                }
            }
        }
        return null
    }

    /**
     * Moves any grid slot (app, folder, or widget) to [targetPage] (1..4), preserving its
     * coordinates if free or placing it into the first available cell on [targetPage].
     */
    fun moveSlotToPage(
        slots: List<HomeGridSlot>,
        slotId: String,
        targetPage: Int,
        gridCols: Int,
        gridRows: Int = DEFAULT_ROWS
    ): List<HomeGridSlot>? {
        val clampedPage = targetPage.coerceIn(MIN_PAGE, MAX_PAGE)
        val target = slots.firstOrNull { it.id == slotId } ?: return null
        if (target.page == clampedPage) return null

        val safeCols = gridCols.coerceIn(4, 5)
        val spanX = target.colSpan.coerceIn(1, safeCols)
        val spanY = target.rowSpan.coerceIn(1, gridRows)
        val preferredCol = target.col.coerceIn(0, (safeCols - spanX).coerceAtLeast(0))
        val preferredRow = target.row.coerceIn(0, (gridRows - spanY).coerceAtLeast(0))

        val dest = if (
            isAreaFree(slots, clampedPage, preferredCol, preferredRow, spanX, spanY, safeCols, gridRows, target.id)
        ) {
            preferredCol to preferredRow
        } else {
            findFirstFreeCell(slots, clampedPage, spanX, spanY, safeCols, gridRows, target.id)
        } ?: return null

        return slots.map { slot ->
            if (slot.id == target.id) {
                slot.copy(
                    page = clampedPage,
                    col = dest.first,
                    row = dest.second,
                    colSpan = spanX,
                    rowSpan = spanY
                )
            } else {
                slot
            }
        }
    }

    fun serializeSlots(slots: List<HomeGridSlot>): String {
        val arr = JSONArray()
        slots.forEach { s ->
            val obj = JSONObject()
            obj.put("id", s.id)
            obj.put("page", s.page)
            obj.put("col", s.col)
            obj.put("row", s.row)
            obj.put("cs", s.colSpan)
            obj.put("rs", s.rowSpan)
            obj.put("kind", s.kind.name)
            obj.put("refId", s.refId)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserializeSlots(raw: String): List<HomeGridSlot> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = ArrayList<HomeGridSlot>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifBlank { continue }
                val kind = HomeSlotKind.entries.firstOrNull { it.name == obj.optString("kind") } ?: continue
                val refId = obj.optString("refId", "").ifBlank { continue }
                result.add(
                    HomeGridSlot(
                        id = id,
                        page = obj.optInt("page", 1).coerceIn(MIN_PAGE, MAX_PAGE),
                        col = obj.optInt("col", 0).coerceIn(0, 4),
                        row = obj.optInt("row", 0).coerceIn(0, DEFAULT_ROWS - 1),
                        colSpan = obj.optInt("cs", 1).coerceIn(1, 5),
                        rowSpan = obj.optInt("rs", 1).coerceIn(1, 3),
                        kind = kind,
                        refId = refId
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }
}
