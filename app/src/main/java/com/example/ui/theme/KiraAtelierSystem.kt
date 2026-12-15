package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.KiraVisualSkin
import com.example.model.WallpaperContrastState

/**
 * Kira Atelier 7.0 — Unified 4-Soul Design Language Core.
 * Eliminates generic dark-glass AI slop by defining 4 genuinely distinct architectural material worlds:
 *  1. Tactile Industrial (CYBER_MONO)   — Anodized matte titanium, signal orange, mechanical detents
 *  2. Editorial Depth    (LIQUID_GLASS) — Sculpted magazine serif, luminous optical refraction glass
 *  3. Warm Zen Ceramic   (MATERIAL_PURE)— Kyoto handmade washi cream, hinoki charcoal ink, vermilion seal
 *  4. Pure Monolith      (NIAGARA_FLOW) — Swiss obsidian minimalism, razor hairlines, 1-hand typography
 */
enum class AtelierSurfaceStyle {
    MACHINED_MATTE,
    LUMINOUS_GLASS,
    WARM_WASHI,
    RAZOR_MONOLITH
}

@Immutable
data class KiraAtelierSpec(
    val skin: KiraVisualSkin,
    val title: String,
    val subtitle: String,
    val editionStamp: String,
    val surfaceStyle: AtelierSurfaceStyle,
    val isLightPalette: Boolean,
    val defaultWallpaperId: String,
    val canvasBg: Color,
    val surfacePrimary: Color,
    val surfaceElevated: Color,
    val surfaceRecessed: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val ledActive: Color,
    val cardRadiusDp: Int,
    val dockRadiusDp: Int,
    val pillRadiusDp: Int
)

private val IndustrialAtelierSpec = KiraAtelierSpec(
    skin = KiraVisualSkin.CYBER_MONO,
    title = "Cơ khí",
    subtitle = "Titan nhám • Đồng hồ kim",
    editionStamp = "Cơ khí",
    surfaceStyle = AtelierSurfaceStyle.MACHINED_MATTE,
    isLightPalette = false,
    defaultWallpaperId = "wp_sunlit_concrete",
    canvasBg = Color(0xFF0E0F11),
    surfacePrimary = Color(0xFF16171A),
    surfaceElevated = Color(0xFF1F2126),
    surfaceRecessed = Color(0xFF0B0C0E),
    hairline = Color(0xFFFFFFFF).copy(alpha = 0.13f),
    hairlineStrong = Color(0xFFFFFFFF).copy(alpha = 0.24f),
    inkPrimary = Color(0xFFF3F1EB),
    inkSecondary = Color(0xFFB5B2A8),
    inkMuted = Color(0xFF7B7870),
    accent = Color(0xFFFF4D1A),          // Cam tín hiệu
    accentSecondary = Color(0xFF22C55E), // Đèn báo xanh lục
    onAccent = Color(0xFFFFFFFF),
    ledActive = Color(0xFFFF4D1A),
    cardRadiusDp = 18,
    dockRadiusDp = 24,
    pillRadiusDp = 14
)

private val EditorialAtelierSpec = KiraAtelierSpec(
    skin = KiraVisualSkin.LIQUID_GLASS,
    title = "Kính mờ",
    subtitle = "Kính quang học • Chiều sâu",
    editionStamp = "Kính mờ",
    surfaceStyle = AtelierSurfaceStyle.LUMINOUS_GLASS,
    isLightPalette = false,
    defaultWallpaperId = "wp_amber_silk",
    canvasBg = Color(0xFF0A0E17),
    surfacePrimary = Color(0xFF141B29),
    surfaceElevated = Color(0xFF1D263A),
    surfaceRecessed = Color(0xFF090D15),
    hairline = Color(0xFFF8F4EC).copy(alpha = 0.22f),
    hairlineStrong = Color(0xFFF8F4EC).copy(alpha = 0.40f),
    inkPrimary = Color(0xFFFAF7F2),
    inkSecondary = Color(0xFFD6CEC2),
    inkMuted = Color(0xFF999289),
    accent = Color(0xFFE6C79C),          // Vàng sâm panh ấm
    accentSecondary = Color(0xFF93C5FD), // Xanh sương đêm
    onAccent = Color(0xFF19140E),
    ledActive = Color(0xFFE6C79C),
    cardRadiusDp = 28,
    dockRadiusDp = 32,
    pillRadiusDp = 50
)

private val WarmZenAtelierSpec = KiraAtelierSpec(
    skin = KiraVisualSkin.MATERIAL_PURE,
    title = "Giấy ấm",
    subtitle = "Sáng dịu • Mực trầm",
    editionStamp = "Giấy ấm",
    surfaceStyle = AtelierSurfaceStyle.WARM_WASHI,
    isLightPalette = true,
    defaultWallpaperId = "wp_warm_dunes",
    canvasBg = Color(0xFFF3EDE1),
    surfacePrimary = Color(0xFFF8F3EA),
    surfaceElevated = Color(0xFFFFFCF7),
    surfaceRecessed = Color(0xFFE7DFD0),
    hairline = Color(0xFF2B241C).copy(alpha = 0.14f),
    hairlineStrong = Color(0xFF2B241C).copy(alpha = 0.26f),
    inkPrimary = Color(0xFF1F1C18),      // Than trầm
    inkSecondary = Color(0xFF5C5347),
    inkMuted = Color(0xFF8C8275),
    accent = Color(0xFFC84B31),          // Đỏ son
    accentSecondary = Color(0xFF4A6B53), // Xanh rêu trầm
    onAccent = Color(0xFFFFFBF7),
    ledActive = Color(0xFFC84B31),
    cardRadiusDp = 24,
    dockRadiusDp = 28,
    pillRadiusDp = 50
)

private val MonolithAtelierSpec = KiraAtelierSpec(
    skin = KiraVisualSkin.NIAGARA_FLOW,
    title = "Thuần khiết",
    subtitle = "Đen OLED • Một tay",
    editionStamp = "Một tay",
    surfaceStyle = AtelierSurfaceStyle.RAZOR_MONOLITH,
    isLightPalette = false,
    defaultWallpaperId = "wp_night_horizon",
    canvasBg = Color(0xFF050608),
    surfacePrimary = Color(0xFF0C0D10),
    surfaceElevated = Color(0xFF14161B),
    surfaceRecessed = Color(0xFF040506),
    hairline = Color(0xFFFFFFFF).copy(alpha = 0.14f),
    hairlineStrong = Color(0xFFFFFFFF).copy(alpha = 0.30f),
    inkPrimary = Color(0xFFF7F7F5),
    inkSecondary = Color(0xFFA7ABB2),
    inkMuted = Color(0xFF6B7078),
    accent = Color(0xFFF5F7FA),          // Bạc sáng
    accentSecondary = Color(0xFF7DD3FC), // Ánh chân trời
    onAccent = Color(0xFF07080A),
    ledActive = Color(0xFF7DD3FC),
    cardRadiusDp = 16,
    dockRadiusDp = 20,
    pillRadiusDp = 12
)

fun atelierSpecFor(skin: KiraVisualSkin): KiraAtelierSpec = when (skin) {
    KiraVisualSkin.CYBER_MONO -> IndustrialAtelierSpec
    KiraVisualSkin.LIQUID_GLASS -> EditorialAtelierSpec
    KiraVisualSkin.MATERIAL_PURE -> WarmZenAtelierSpec
    KiraVisualSkin.NIAGARA_FLOW -> MonolithAtelierSpec
}

val LocalKiraAtelier = staticCompositionLocalOf { EditorialAtelierSpec }

/**
 * Translucent optical scrim for OS overlays (App Drawer, Spotlight, Folder, Page Manager)
 * so the real Android 12+ GPU RenderEffect backdrop blur shines through cleanly like iOS/HyperOS.
 */
fun atelierTranslucentOverlayScrim(spec: KiraAtelierSpec): Color = when (spec.surfaceStyle) {
    AtelierSurfaceStyle.LUMINOUS_GLASS -> Color(0xFF0B111E).copy(alpha = 0.56f)
    AtelierSurfaceStyle.MACHINED_MATTE -> Color(0xFF101114).copy(alpha = 0.68f)
    AtelierSurfaceStyle.WARM_WASHI -> Color(0xFFF5EFE4).copy(alpha = 0.76f)
    AtelierSurfaceStyle.RAZOR_MONOLITH -> Color(0xFF040507).copy(alpha = 0.72f)
}

/**
 * Material 3 ColorSchemes engineered specifically for each Atelier mode —
 * guarantees zero leftover generic purple/pink defaults in dialogs, sliders, sheets, or inputs.
 */
fun atelierColorSchemeFor(skin: KiraVisualSkin): ColorScheme = when (skin) {
    KiraVisualSkin.CYBER_MONO -> darkColorScheme(
        primary = Color(0xFFFF4D1A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF3A1A11),
        onPrimaryContainer = Color(0xFFFFD8CC),
        secondary = Color(0xFFEAE7DF),
        onSecondary = Color(0xFF16171A),
        secondaryContainer = Color(0xFF24262B),
        onSecondaryContainer = Color(0xFFF3F1EB),
        tertiary = Color(0xFF22C55E),
        onTertiary = Color(0xFF052E16),
        background = Color(0xFF0E0F11),
        onBackground = Color(0xFFF3F1EB),
        surface = Color(0xFF141518),
        onSurface = Color(0xFFF3F1EB),
        surfaceVariant = Color(0xFF1F2126),
        onSurfaceVariant = Color(0xFFB5B2A8),
        surfaceContainerLowest = Color(0xFF0A0B0D),
        surfaceContainerLow = Color(0xFF131417),
        surfaceContainer = Color(0xFF191B1F),
        surfaceContainerHigh = Color(0xFF21242A),
        surfaceContainerHighest = Color(0xFF2B2E36),
        outline = Color(0xFF52555E),
        outlineVariant = Color(0xFF2A2C33)
    )
    KiraVisualSkin.LIQUID_GLASS -> darkColorScheme(
        primary = Color(0xFFE6C79C),
        onPrimary = Color(0xFF1E170F),
        primaryContainer = Color(0xFF332B21),
        onPrimaryContainer = Color(0xFFF8E7CE),
        secondary = Color(0xFF93C5FD),
        onSecondary = Color(0xFF0B1F38),
        secondaryContainer = Color(0xFF1D2C44),
        onSecondaryContainer = Color(0xFFDBEAFE),
        tertiary = Color(0xFFF4D0A4),
        onTertiary = Color(0xFF291D0F),
        background = Color(0xFF0A0E17),
        onBackground = Color(0xFFFAF7F2),
        surface = Color(0xFF111723),
        onSurface = Color(0xFFFAF7F2),
        surfaceVariant = Color(0xFF1E273B),
        onSurfaceVariant = Color(0xFFD6CEC2),
        surfaceContainerLowest = Color(0xFF080B12),
        surfaceContainerLow = Color(0xFF121826),
        surfaceContainer = Color(0xFF182031),
        surfaceContainerHigh = Color(0xFF202A3E),
        surfaceContainerHighest = Color(0xFF2A364F),
        outline = Color(0xFF6B7280),
        outlineVariant = Color(0xFF2C374F)
    )
    KiraVisualSkin.MATERIAL_PURE -> lightColorScheme(
        primary = Color(0xFFC84B31),
        onPrimary = Color(0xFFFFFBF7),
        primaryContainer = Color(0xFFF4DBD3),
        onPrimaryContainer = Color(0xFF421208),
        secondary = Color(0xFF4A6B53),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDE8DF),
        onSecondaryContainer = Color(0xFF142A1B),
        tertiary = Color(0xFF8C6D46),
        onTertiary = Color(0xFFFFFFFF),
        background = Color(0xFFF3EDE1),
        onBackground = Color(0xFF1F1C18),
        surface = Color(0xFFF6F0E6),
        onSurface = Color(0xFF1F1C18),
        surfaceVariant = Color(0xFFEAE2D3),
        onSurfaceVariant = Color(0xFF5C5347),
        surfaceContainerLowest = Color(0xFFFFFCF7),
        surfaceContainerLow = Color(0xFFF8F3EA),
        surfaceContainer = Color(0xFFF1EADF),
        surfaceContainerHigh = Color(0xFFE9E0D2),
        surfaceContainerHighest = Color(0xFFE0D6C5),
        outline = Color(0xFF9C9182),
        outlineVariant = Color(0xFFD5CBB9)
    )
    KiraVisualSkin.NIAGARA_FLOW -> darkColorScheme(
        primary = Color(0xFFF5F7FA),
        onPrimary = Color(0xFF07080A),
        primaryContainer = Color(0xFF1E2126),
        onPrimaryContainer = Color(0xFFF5F7FA),
        secondary = Color(0xFF7DD3FC),
        onSecondary = Color(0xFF06202E),
        secondaryContainer = Color(0xFF141B22),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = Color(0xFFA7ABB2),
        onTertiary = Color(0xFF111316),
        background = Color(0xFF050608),
        onBackground = Color(0xFFF7F7F5),
        surface = Color(0xFF0B0C0E),
        onSurface = Color(0xFFF7F7F5),
        surfaceVariant = Color(0xFF16181D),
        onSurfaceVariant = Color(0xFFA7ABB2),
        surfaceContainerLowest = Color(0xFF040405),
        surfaceContainerLow = Color(0xFF0C0D10),
        surfaceContainer = Color(0xFF121418),
        surfaceContainerHigh = Color(0xFF1A1D22),
        surfaceContainerHighest = Color(0xFF23272E),
        outline = Color(0xFF52565F),
        outlineVariant = Color(0xFF262A31)
    )
}

/**
 * Determines crisp bare-wallpaper text & system status bar polarity across all 12 curated artworks,
 * custom photos & native Android system wallpapers.
 */
fun effectiveSupportsDarkWallpaperInk(
    wallpaperId: String,
    skin: KiraVisualSkin,
    systemContrast: WallpaperContrastState
): Boolean = when (wallpaperId) {
    "wp_warm_dunes",
    "wp_sunlit_concrete",
    "wp_mist_peaks",
    "atelier_zen",
    "atelier_industrial",
    "matcha" -> true
    "wp_amber_silk",
    "wp_night_horizon",
    "atelier_editorial",
    "atelier_monolith",
    "sakura",
    "cyber" -> false
    "system" -> systemContrast.supportsDarkText
    else -> skin == KiraVisualSkin.MATERIAL_PURE
}

/**
 * Bespoke Atelier Material Surface Modifier.
 * Replaces generic muddy black glass with 4 genuinely distinct architectural material finishes.
 */
fun Modifier.atelierSurface(
    spec: KiraAtelierSpec,
    cornerRadiusDp: Int = spec.cardRadiusDp,
    glassOpacity: Float = 0.34f,
    elevated: Boolean = false
): Modifier {
    val shape: Shape = RoundedCornerShape(cornerRadiusDp.dp)
    val safeGlass = glassOpacity.coerceIn(0.18f, 0.78f)
    return when (spec.surfaceStyle) {
        AtelierSurfaceStyle.MACHINED_MATTE -> {
            val topColor = if (elevated) Color(0xFF23252A) else Color(0xFF1A1B1F)
            val botColor = if (elevated) Color(0xFF191B1F) else Color(0xFF121316)
            this
                .shadow(elevation = if (elevated) 10.dp else 4.dp, shape = shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.45f))
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        0.0f to topColor.copy(alpha = 0.96f),
                        0.5f to botColor.copy(alpha = 0.96f),
                        1.0f to Color(0xFF0E0F12).copy(alpha = 0.98f)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.22f),
                        0.35f to Color.White.copy(alpha = 0.08f),
                        1.0f to Color.Black.copy(alpha = 0.55f)
                    ),
                    shape = shape
                )
        }

        AtelierSurfaceStyle.LUMINOUS_GLASS -> {
            val baseA = (safeGlass + if (elevated) 0.14f else 0.04f).coerceIn(0.24f, 0.78f)
            this
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        0.0f to Color(0xFF1E293B).copy(alpha = baseA),
                        0.55f to Color(0xFF0F172A).copy(alpha = (baseA + 0.08f).coerceAtMost(0.84f)),
                        1.0f to Color(0xFF1B1917).copy(alpha = baseA)
                    )
                )
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFFFFF8EE).copy(alpha = 0.18f),
                        0.38f to Color(0xFFFFF8EE).copy(alpha = 0.04f),
                        1.0f to Color.Transparent
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFFFFF8EE).copy(alpha = 0.44f),
                            Color(0xFFFFF8EE).copy(alpha = 0.10f),
                            Color(0xFFE6C79C).copy(alpha = 0.26f)
                        )
                    ),
                    shape = shape
                )
        }

        AtelierSurfaceStyle.WARM_WASHI -> {
            val paperAlpha = if (elevated) 0.95f else 0.88f
            this
                .shadow(elevation = if (elevated) 8.dp else 2.dp, shape = shape, clip = false, ambientColor = Color(0xFF3E3021).copy(alpha = 0.14f), spotColor = Color(0xFF3E3021).copy(alpha = 0.14f))
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFFFFFCF6).copy(alpha = paperAlpha),
                        1.0f to Color(0xFFF3EBDD).copy(alpha = paperAlpha)
                    )
                )
                .border(
                    width = 0.85.dp,
                    color = Color(0xFF2B241C).copy(alpha = 0.15f),
                    shape = shape
                )
        }

        AtelierSurfaceStyle.RAZOR_MONOLITH -> {
            val monoAlpha = if (elevated) 0.96f else 0.88f
            this
                .clip(shape)
                .background(Color(0xFF0A0B0D).copy(alpha = monoAlpha))
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.24f),
                        1.0f to Color.White.copy(alpha = 0.10f)
                    ),
                    shape = shape
                )
        }
    }
}

/**
 * Tactile physical micro-depression press feedback (spring physics, never stiff/flat).
 */
fun Modifier.tactilePressScale(pressed: Boolean, pressedScale: Float = 0.94f): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "tactile_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
