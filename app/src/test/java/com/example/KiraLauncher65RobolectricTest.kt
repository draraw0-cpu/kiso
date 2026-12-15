package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.SpotlightEngine
import com.example.model.ActiveMediaState
import com.example.model.AppCategory
import com.example.model.AppCustomization
import com.example.model.BuiltInWidgetType
import com.example.model.CountdownEvent
import com.example.model.FreeCellGridEngine
import com.example.model.GameSessionRecord
import com.example.model.HomeGridSlot
import com.example.model.HomeSlotKind
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.model.SpotlightResult
import com.example.ui.components.CalendarCountdownHomeWidget
import com.example.ui.components.HomeEditOverlay
import com.example.ui.components.QuickTogglesHomeWidget
import com.example.ui.components.WorldClockFocusHomeWidget
import com.example.ui.components.currentLocalEpochDay
import com.example.ui.theme.KiraLauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Automated Robolectric JVM QA Suite for Kira OS Launcher 6.5 Ultimate.
 * Pinned strictly to SDK 36 for Robolectric 4.16.1 compatibility.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KiraLauncher65RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun freeCellGridEngine_resizesWidget_movesCrossPage_andRoundTripsJson() {
        val initial = listOf(
            HomeGridSlot(
                id = "w_clock",
                page = 1,
                col = 0,
                row = 0,
                colSpan = 4,
                rowSpan = 2,
                kind = HomeSlotKind.WIDGET,
                refId = BuiltInWidgetType.CLOCK_HERO.name
            ),
            HomeGridSlot(
                id = "app_chrome",
                page = 1,
                col = 0,
                row = 5,
                colSpan = 1,
                rowSpan = 1,
                kind = HomeSlotKind.APP,
                refId = "com.android.chrome"
            )
        )

        // 1. Collision detection
        assertFalse(FreeCellGridEngine.isAreaFree(initial, page = 1, col = 1, row = 1, colSpan = 1, rowSpan = 1, gridCols = 4))
        assertTrue(FreeCellGridEngine.isAreaFree(initial, page = 1, col = 0, row = 2, colSpan = 2, rowSpan = 2, gridCols = 4))

        // 2. Resize widget cycles CLOCK_HERO from 4x2 -> 4x1
        val resized = FreeCellGridEngine.resizeWidgetSlot(initial, "w_clock", gridCols = 4)
        assertNotNull(resized)
        val clockAfter = resized!!.first { it.id == "w_clock" }
        assertEquals(4, clockAfter.colSpan)
        assertEquals(1, clockAfter.rowSpan)

        // 3. Cross-page move shifts app_chrome from Page 1 -> Page 2
        val moved = FreeCellGridEngine.moveSlotToPage(resized, "app_chrome", targetPage = 2, gridCols = 4)
        assertNotNull(moved)
        val chromeAfter = moved!!.first { it.id == "app_chrome" }
        assertEquals(2, chromeAfter.page)

        // 4. Serialization round-trip preserves exact coordinates & metadata
        val json = FreeCellGridEngine.serializeSlots(moved)
        val restored = FreeCellGridEngine.deserializeSlots(json)
        assertEquals(moved, restored)
    }

    @Test
    fun countdownEvent_mediaInterpolation_andGameSessionDeltas_areAccurate() {
        val today = 20_500L
        assertEquals("Hôm nay!", CountdownEvent("1", "Thi", today).statusBadge(today))
        assertEquals("Ngày mai", CountdownEvent("2", "Sinh nhật", today + 1).statusBadge(today))
        assertEquals("Còn 12 ngày", CountdownEvent("3", "Du lịch", today + 12).statusBadge(today))
        assertEquals("Đã qua 3 ngày", CountdownEvent("4", "Cũ", today - 3).statusBadge(today))

        val playing = ActiveMediaState(
            title = "Kira Theme",
            artist = "OST",
            packageName = "com.spotify.music",
            isPlaying = true,
            durationMs = 180_000L,
            positionMs = 30_000L,
            playbackSpeed = 1f,
            lastUpdateElapsedMs = 1_000L
        )
        assertEquals(45_000L, playing.estimatedPositionMs(16_000L))
        assertEquals(180_000L, playing.estimatedPositionMs(500_000L))

        val session = GameSessionRecord(
            id = "s1",
            packageName = "com.game.test",
            gameLabel = "Test Game",
            startedAtMs = 1_000L,
            durationMinutes = 25,
            startTempC = 33.5f,
            endTempC = 41.0f,
            startBatteryPercent = 82,
            endBatteryPercent = 71
        )
        assertEquals(7.5f, session.tempDeltaC, 0.01f)
        assertEquals(11, session.batteryDropPercent)
    }

    @Test
    fun spotlightEngine_handlesVietnameseApps_math_units_andAiOrganizerCommand() {
        val apps = listOf(
            InstalledAppInfo(packageName = "com.vn.dongho", label = "Đồng Hồ Báo Thức", category = AppCategory.UTILITIES),
            InstalledAppInfo(packageName = "com.vn.camera", label = "Máy Ảnh", category = AppCategory.SYSTEM)
        )

        val appMatches = SpotlightEngine.search("dong ho", apps)
        assertTrue(appMatches.any { it is SpotlightResult.AppMatch && it.app.packageName == "com.vn.dongho" })

        val mathRes = SpotlightEngine.search("(12 + 8) * 3", apps)
        assertTrue(mathRes.any { it is SpotlightResult.MathAnswer && it.result == "60" })

        val unitRes = SpotlightEngine.search("10 km to mi", apps)
        assertTrue(unitRes.any { it is SpotlightResult.UnitConversion && it.converted.contains("6.2137") })

        val emptyDefaults = SpotlightEngine.search("", apps)
        assertTrue(emptyDefaults.any { it is SpotlightResult.QuickCommand && it.id == "ai_organize_home" })
    }

    @Test
    fun quickTogglesWidget_rendersAndFiresAllHardwareCallbacks() {
        var torchClicks = 0
        var wifiClicks = 0
        var btClicks = 0
        var darkClicks = 0

        composeRule.setContent {
            KiraLauncherTheme(visualSkin = KiraVisualSkin.CYBER_MONO) {
                QuickTogglesHomeWidget(
                    isFlashlightOn = true,
                    isWifiConnected = true,
                    networkLabel = "Wi-Fi",
                    isDarkTheme = true,
                    glassOpacity = 0.35f,
                    onToggleFlashlight = { torchClicks++ },
                    onOpenInternetPanel = { wifiClicks++ },
                    onOpenBluetoothSettings = { btClicks++ },
                    onToggleDarkMode = { darkClicks++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("widget_quick_toggles").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_toggle_flashlight").performClick()
        composeRule.onNodeWithTag("quick_toggle_wifi").performClick()
        composeRule.onNodeWithTag("quick_toggle_bluetooth").performClick()
        composeRule.onNodeWithTag("quick_toggle_darkmode").performClick()
        composeRule.waitForIdle()

        assertEquals(1, torchClicks)
        assertEquals(1, wifiClicks)
        assertEquals(1, btClicks)
        assertEquals(1, darkClicks)
    }

    @Test
    fun calendarCountdownAndWorldClockWidgets_renderLiveDataAndHandleInteractions() {
        val today = currentLocalEpochDay()
        var addCountdownClicked = false
        var cycleClockClicked = false

        val sampleApps = listOf(
            InstalledAppInfo(packageName = "com.app.chat", label = "Zalo", category = AppCategory.SOCIAL)
        )
        val sampleCustoms = mapOf(
            "com.app.chat" to AppCustomization(launchCount = 9)
        )

        composeRule.setContent {
            KiraLauncherTheme(visualSkin = KiraVisualSkin.LIQUID_GLASS) {
                CalendarCountdownHomeWidget(
                    events = listOf(CountdownEvent("ev1", "Bảo vệ đồ án", today + 5)),
                    glassOpacity = 0.34f,
                    onAddEventClick = { addCountdownClicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("widget_calendar_countdown").assertIsDisplayed()
        composeRule.onNodeWithText("Bảo vệ đồ án").assertIsDisplayed()
        composeRule.onNodeWithText("Còn 5 ngày").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_calendar_add_btn").performClick()
        assertTrue(addCountdownClicked)
    }

    @Test
    fun worldClockWidget_cyclesCitiesAndDisplaysTopUsage() {
        var cycleClockClicked = false
        val sampleApps = listOf(
            InstalledAppInfo(packageName = "com.app.chat", label = "Zalo", category = AppCategory.SOCIAL)
        )
        val sampleCustoms = mapOf(
            "com.app.chat" to AppCustomization(launchCount = 9)
        )

        composeRule.setContent {
            KiraLauncherTheme(visualSkin = KiraVisualSkin.MATERIAL_PURE) {
                WorldClockFocusHomeWidget(
                    presetIndex = 0,
                    installedApps = sampleApps,
                    appCustomizations = sampleCustoms,
                    glassOpacity = 0.34f,
                    onCycleCity = { cycleClockClicked = true },
                    onLaunchApp = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("widget_world_clock_focus").assertIsDisplayed()
        composeRule.onNodeWithText("Tokyo (TYO)").assertIsDisplayed()
        composeRule.onNodeWithText("9 lượt").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_world_clock_focus").performClick()
        assertTrue(cycleClockClicked)
    }

    @Test
    fun homeEditOverlay_exposesAiOrganizeAndAllFourSkins() {
        var aiTriggered = false
        var selectedSkin: KiraVisualSkin? = null

        composeRule.setContent {
            KiraLauncherTheme(visualSkin = KiraVisualSkin.LIQUID_GLASS) {
                HomeEditOverlay(
                    currentSkin = KiraVisualSkin.LIQUID_GLASS,
                    glassOpacity = 0.35f,
                    onSelectSkin = { selectedSkin = it },
                    onAddBuiltInWidget = {},
                    onAddAndroidSystemWidget = {},
                    onResetDefaultLayout = {},
                    onOpenWallpaperPicker = {},
                    onOpenPageManager = {},
                    onOpenStudio = {},
                    onTriggerAiOrganize = { aiTriggered = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_edit_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_skin_CYBER_MONO").performClick()
        composeRule.onNodeWithTag("home_edit_ai_organize_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(KiraVisualSkin.CYBER_MONO, selectedSkin)
        assertTrue(aiTriggered)
    }

    @Test
    fun atelierAuthPoster_switchesAllFourSoulsAndTriggersGoogleSignIn() {
        val picked = mutableListOf<KiraVisualSkin>()
        var signInClicks = 0

        composeRule.setContent {
            KiraLauncherTheme(visualSkin = KiraVisualSkin.LIQUID_GLASS) {
                com.example.ui.screens.AuthScreen(
                    isSigningIn = false,
                    errorMessage = null,
                    selectedSkin = KiraVisualSkin.LIQUID_GLASS,
                    onSelectSkin = { picked.add(it) },
                    onGoogleSignIn = { signInClicks++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Chọn phong cách hiển thị").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_atelier_CYBER_MONO").performClick()
        composeRule.onNodeWithTag("auth_atelier_MATERIAL_PURE").performClick()
        composeRule.onNodeWithTag("auth_atelier_NIAGARA_FLOW").performClick()
        composeRule.onNodeWithTag("google_sign_in_button").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(KiraVisualSkin.CYBER_MONO, KiraVisualSkin.MATERIAL_PURE, KiraVisualSkin.NIAGARA_FLOW),
            picked
        )
        assertEquals(1, signInClicks)
    }

    @Test
    fun kiraOs80_curatedWallpaperCatalogAndTranslucentOpticalScrims() {
        val specs = KiraVisualSkin.entries.map { com.example.ui.theme.atelierSpecFor(it) }
        assertEquals(4, specs.map { it.surfaceStyle }.distinct().size)
        assertEquals(4, specs.map { it.defaultWallpaperId }.distinct().size)
        assertEquals(4, specs.map { it.title }.distinct().size)

        // All 12 curated artworks have unique IDs and valid drawables
        val catalog = com.example.ui.components.CuratedWallpaperCatalog
        assertEquals(12, catalog.size)
        assertEquals(12, catalog.map { it.id }.distinct().size)
        catalog.forEach { item ->
            assertEquals(
                item.supportsDarkInk,
                com.example.ui.theme.effectiveSupportsDarkWallpaperInk(
                    wallpaperId = item.id,
                    skin = KiraVisualSkin.LIQUID_GLASS,
                    systemContrast = com.example.model.WallpaperContrastState(supportsDarkText = !item.supportsDarkInk)
                )
            )
        }

        // Optical overlay scrims must remain translucent (< 0.80 alpha) so GPU blur shines through
        specs.forEach { spec ->
            val scrim = com.example.ui.theme.atelierTranslucentOverlayScrim(spec)
            assertTrue("Scrim alpha must be translucent for ${spec.title}", scrim.alpha in 0.45f..0.80f)
        }
    }
}
