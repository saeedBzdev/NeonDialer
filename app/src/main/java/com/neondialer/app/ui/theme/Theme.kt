package com.neondialer.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.R
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.Surface
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.i18n.Strings
import java.io.File

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_bold, FontWeight.SemiBold),
)

/** Colors and surface rules of the current style (Liquid Glass, Neon or Material You Expressive). */
@Immutable
data class GlassColors(
    val dark: Boolean,
    val style: UiStyle = UiStyle.GLASS,
    val bgTop: Color,
    val bgBottom: Color,
    val blobs: List<Color>,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassFallback: Color,
    val rimTop: Color,
    val rimBottom: Color,
    val highlight: Color,
    val text: Color,
    val textDim: Color,
    val accent: Color,
    val accent2: Color,
    val green: Color,
    val red: Color,
    val shadow: Color,
    /** Opaque card colour (Expressive uses solid tonal surfaces instead of glass). */
    val container: Color = glassFallback,
    /** True: panels are solid tonal surfaces without backdrop blur (Material You Expressive). */
    val solid: Boolean = false,
    val surface: Surface = Surface.MATTE,
    /** Backdrop blur radius of glass panels (from the frost slider). */
    val blurRadius: Dp = 26.dp,
    /** 0..1 frost amount (more = whiter / more opaque glass). */
    val frost: Float = 0.55f,
    val cardCorner: Dp = 26.dp,
)

/** Accent choices per style. Index 0 is the default of each style. */
object Palettes {
    data class Accent(val light: Color, val dark: Color, val second: Color)

    val glass = listOf(
        Accent(Color(0xFF007AFF), Color(0xFF0A84FF), Color(0xFF5E5CE6)), // blue
        Accent(Color(0xFF5856D6), Color(0xFF5E5CE6), Color(0xFFAF52DE)), // indigo
        Accent(Color(0xFFAF52DE), Color(0xFFBF5AF2), Color(0xFFFF2D55)), // purple
        Accent(Color(0xFFFF2D55), Color(0xFFFF375F), Color(0xFFFF9500)), // pink
        Accent(Color(0xFFE67E00), Color(0xFFFF9F0A), Color(0xFFFF375F)), // orange
        Accent(Color(0xFF1FA346), Color(0xFF30D158), Color(0xFF0FB5AE)), // green
        Accent(Color(0xFF0A9AB5), Color(0xFF40C8E0), Color(0xFF007AFF)), // teal
    )
    val neon = listOf(
        Accent(Color(0xFF008FB0), Color(0xFF52E5FF), Color(0xFFB57BFF)), // cyan
        Accent(Color(0xFFD1149E), Color(0xFFFF4FD8), Color(0xFF52E5FF)), // magenta
        Accent(Color(0xFF4E9400), Color(0xFFB6FF3B), Color(0xFF00E0A4)), // lime
        Accent(Color(0xFFB87400), Color(0xFFFFC23D), Color(0xFFFF5E7A)), // amber
        Accent(Color(0xFF7A3CFF), Color(0xFFA77BFF), Color(0xFFFF4FD8)), // violet
    )
    /** Material You: index 0 = wallpaper (dynamic) colours on Android 12+, then seed palettes. */
    val expressive = listOf(
        Accent(Color(0xFF3D6A2E), Color(0xFFA3D58B), Color(0xFF55624C)), // dynamic (fallback: leaf)
        Accent(Color(0xFF3D6A2E), Color(0xFFA3D58B), Color(0xFF55624C)), // leaf green
        Accent(Color(0xFF2D5DA8), Color(0xFFAAC7FF), Color(0xFF545F71)), // ocean blue
        Accent(Color(0xFF9A405E), Color(0xFFFFB0C8), Color(0xFF74565F)), // rose
        Accent(Color(0xFF7D5800), Color(0xFFF9BC4C), Color(0xFF6B5D3F)), // amber
        Accent(Color(0xFF6750A4), Color(0xFFD0BCFF), Color(0xFF625B71)), // violet
    )

    fun of(style: UiStyle) = when (style) {
        UiStyle.GLASS -> glass
        UiStyle.NEON -> neon
        UiStyle.EXPRESSIVE -> expressive
    }
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Builds the colours for a style / brightness / accent / frost combination. */
fun glassColors(style: UiStyle, dark: Boolean, accentIndex: Int, surface: Surface, frost: Float, scheme: ColorScheme? = null): GlassColors {
    val list = Palettes.of(style)
    val acc = list[accentIndex.coerceIn(0, list.lastIndex)]
    val a = if (dark) acc.dark else acc.light
    val blur = lerp(8f, 44f, frost).dp
    val fillK = lerp(0.7f, 1.35f, frost)
    return when (style) {
        UiStyle.GLASS -> if (dark) GlassColors(
            dark = true, style = style,
            bgTop = Color(0xFF000000), bgBottom = Color(0xFF0B0B10),
            blobs = listOf(a, acc.second, Color(0xFF30D158), Color(0xFF5E5CE6)),
            glassFill = Color.White.copy(alpha = 0.10f * fillK), glassFillStrong = Color.White.copy(alpha = 0.16f * fillK),
            glassFallback = Color(0xE61C1C22), rimTop = Color(0x66FFFFFF), rimBottom = Color(0x14FFFFFF),
            highlight = Color(0x26FFFFFF), text = Color(0xFFF5F5F7), textDim = Color(0xFF9A9AA3),
            accent = a, accent2 = acc.second, green = Color(0xFF30D158), red = Color(0xFFFF453A),
            shadow = Color(0x66000000), container = Color(0xFF1C1C1E), surface = surface, blurRadius = blur, frost = frost,
        ) else GlassColors(
            dark = false, style = style,
            bgTop = Color(0xFFFFFFFF), bgBottom = Color(0xFFF5F6FA),
            blobs = listOf(a.copy(alpha = 0.55f), acc.second.copy(alpha = 0.5f), Color(0xFF7FE3D0), Color(0xFFFFB3D1)),
            glassFill = Color.White.copy(alpha = (0.55f * fillK).coerceAtMost(0.92f)),
            glassFillStrong = Color.White.copy(alpha = (0.68f * fillK).coerceAtMost(0.95f)),
            glassFallback = Color(0xF2FFFFFF), rimTop = Color(0xFFFFFFFF), rimBottom = Color(0x26000000),
            highlight = Color(0x80FFFFFF), text = Color(0xFF0A0A0F), textDim = Color(0xFF6E6E78),
            accent = a, accent2 = acc.second, green = Color(0xFF28C350), red = Color(0xFFFF3B30),
            shadow = Color(0x1F000000), container = Color(0xFFF2F2F7), surface = surface, blurRadius = blur, frost = frost,
        )
        UiStyle.NEON -> if (dark) GlassColors(
            dark = true, style = style,
            bgTop = Color(0xFF070B1E), bgBottom = Color(0xFF12061F),
            blobs = listOf(a, acc.second, Color(0xFF00C2D1), Color(0xFF6A2CFF)),
            glassFill = Color.White.copy(alpha = 0.12f * fillK), glassFillStrong = Color.White.copy(alpha = 0.20f * fillK),
            glassFallback = Color(0xB3161A33), rimTop = Color(0x80FFFFFF), rimBottom = Color(0x14FFFFFF),
            highlight = Color(0x40FFFFFF), text = Color(0xFFF4F6FF), textDim = Color(0xB3DCE2FF),
            accent = a, accent2 = acc.second, green = Color(0xFF2EDB7F), red = Color(0xFFFF4D67),
            shadow = Color(0x66000000), container = Color(0xFF171B33), surface = surface, blurRadius = blur, frost = frost, cardCorner = 22.dp,
        ) else GlassColors(
            dark = false, style = style,
            bgTop = Color(0xFFFDFDFF), bgBottom = Color(0xFFF7F2FF),
            blobs = listOf(acc.dark.copy(alpha = 0.7f), acc.second.copy(alpha = 0.6f), Color(0xFF6FF0E8), Color(0xFFB79CFF)),
            glassFill = Color.White.copy(alpha = (0.45f * fillK).coerceAtMost(0.9f)),
            glassFillStrong = Color.White.copy(alpha = (0.6f * fillK).coerceAtMost(0.94f)),
            glassFallback = Color(0xEBFFFFFF), rimTop = Color(0xF2FFFFFF), rimBottom = a.copy(alpha = 0.25f),
            highlight = Color(0x99FFFFFF), text = Color(0xFF141933), textDim = Color(0xFF59607E),
            accent = a, accent2 = acc.second, green = Color(0xFF14B866), red = Color(0xFFE8304B),
            shadow = a.copy(alpha = 0.18f), container = Color(0xFFF3F1FF), surface = surface, blurRadius = blur, frost = frost, cardCorner = 22.dp,
        )
        UiStyle.EXPRESSIVE -> {
            val s = scheme ?: expressiveScheme(dark, accentIndex)
            GlassColors(
                dark = dark, style = style,
                bgTop = s.surface, bgBottom = s.surfaceContainerLow,
                blobs = listOf(s.primaryContainer, s.tertiaryContainer, s.secondaryContainer, s.primaryContainer),
                glassFill = s.surfaceContainer, glassFillStrong = s.surfaceContainerHigh, glassFallback = s.surfaceContainer,
                rimTop = Color.Transparent, rimBottom = Color.Transparent, highlight = Color.Transparent,
                text = s.onSurface, textDim = s.onSurfaceVariant,
                accent = s.primary, accent2 = s.tertiary,
                green = if (dark) Color(0xFF7BDA8F) else Color(0xFF1E7A3C), red = s.error,
                shadow = Color(0x1A000000), container = s.surfaceContainerHigh, solid = true,
                surface = surface, blurRadius = blur, frost = frost, cardCorner = 30.dp,
            )
        }
    }
}

/** Hand-tuned Material 3 tonal schemes for the Expressive seed colours (dynamic colour uses the system's). */
fun expressiveScheme(dark: Boolean, accentIndex: Int): ColorScheme {
    val acc = Palettes.expressive[accentIndex.coerceIn(0, Palettes.expressive.lastIndex)]
    val p = if (dark) acc.dark else acc.light
    return if (dark) darkColorScheme(
        primary = p, onPrimary = Color(0xFF10200A), primaryContainer = p.copy(alpha = 0.32f).compositeOver(Color(0xFF15181A)),
        secondary = acc.second.copy(alpha = 0.9f).compositeOver(Color.White), tertiary = acc.second.copy(alpha = 0.7f).compositeOver(Color.White),
        tertiaryContainer = acc.second.copy(alpha = 0.4f).compositeOver(Color(0xFF15181A)),
        secondaryContainer = p.copy(alpha = 0.22f).compositeOver(Color(0xFF15181A)),
        surface = Color(0xFF121412), surfaceContainerLowest = Color(0xFF0D0F0D), surfaceContainerLow = Color(0xFF1A1C19),
        surfaceContainer = p.copy(alpha = 0.06f).compositeOver(Color(0xFF1E201D)), surfaceContainerHigh = p.copy(alpha = 0.08f).compositeOver(Color(0xFF282B27)),
        surfaceContainerHighest = Color(0xFF333631), onSurface = Color(0xFFE2E3DC), onSurfaceVariant = Color(0xFFC3C8BB),
        error = Color(0xFFFFB4AB), background = Color(0xFF121412), onBackground = Color(0xFFE2E3DC),
    ) else lightColorScheme(
        primary = p, onPrimary = Color.White, primaryContainer = p.copy(alpha = 0.18f).compositeOver(Color.White),
        secondary = acc.second, tertiary = acc.second.copy(alpha = 0.85f).compositeOver(p),
        tertiaryContainer = acc.second.copy(alpha = 0.16f).compositeOver(Color.White),
        secondaryContainer = p.copy(alpha = 0.12f).compositeOver(Color.White),
        surface = p.copy(alpha = 0.02f).compositeOver(Color(0xFFFCFDF7)), surfaceContainerLowest = Color.White,
        surfaceContainerLow = p.copy(alpha = 0.04f).compositeOver(Color(0xFFF7F8F1)),
        surfaceContainer = p.copy(alpha = 0.07f).compositeOver(Color(0xFFF1F2EB)),
        surfaceContainerHigh = p.copy(alpha = 0.09f).compositeOver(Color(0xFFEBECE5)),
        surfaceContainerHighest = Color(0xFFE5E6E0), onSurface = Color(0xFF1A1C18), onSurfaceVariant = Color(0xFF43483F),
        error = Color(0xFFBA1A1A), background = Color(0xFFFCFDF7), onBackground = Color(0xFF1A1C18),
    )
}

val LocalGlass = staticCompositionLocalOf { glassColors(UiStyle.GLASS, false, 0, Surface.MATTE, 0.55f) }

/** The current settings (for components that adapt to user preferences, e.g. button shape). */
val LocalSettings = staticCompositionLocalOf { SettingsState() }

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Font family for the current language / custom font. */
@Composable
fun rememberAppFont(settings: SettingsState): FontFamily {
    val path = settings.customFont
    val systemScript = settings.lang.usesSystemFont
    return remember(path, systemScript) {
        val custom = path?.let { p ->
            runCatching { File(p).takeIf { it.isFile }?.let { FontFamily(Font(it)) } }.getOrNull()
        }
        custom ?: if (systemScript) FontFamily.Default else Vazirmatn
    }
}

fun appTypography(family: FontFamily, scale: Float, color: Color, localeTag: String): Typography {
    val base = TextStyle(fontFamily = family, color = color, localeList = LocaleList(localeTag))
    fun st(size: Int, line: Int, w: FontWeight = FontWeight.Normal) =
        base.copy(fontSize = (size * scale).sp, lineHeight = (line * scale).sp, fontWeight = w)
    return Typography(
        displayLarge = st(40, 52, FontWeight.Medium),
        displayMedium = st(34, 44, FontWeight.Medium),
        headlineMedium = st(28, 38, FontWeight.Bold),
        headlineSmall = st(22, 32, FontWeight.Bold),
        titleLarge = st(20, 30, FontWeight.Bold),
        titleMedium = st(16, 26, FontWeight.Medium),
        titleSmall = st(14, 22, FontWeight.Medium),
        bodyLarge = st(16, 26),
        bodyMedium = st(14, 22),
        bodySmall = st(12, 18),
        labelLarge = st(14, 20, FontWeight.Medium),
        labelMedium = st(12, 18, FontWeight.Medium),
        labelSmall = st(10, 14, FontWeight.Medium),
    )
}

/** Theme from the full settings (style, accent, brightness, frost, font, language). */
@Composable
fun NeonTheme(settings: SettingsState, strings: Strings = settings.strings, forceDark: Boolean? = null, content: @Composable () -> Unit) {
    val dark = forceDark ?: isDark(settings.theme)
    val ctx = LocalContext.current
    val dynamic = settings.style == UiStyle.EXPRESSIVE && settings.accent == 0
    val scheme: ColorScheme? = when {
        dynamic && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        settings.style == UiStyle.EXPRESSIVE -> expressiveScheme(dark, settings.accent)
        else -> null
    }
    val g = remember(settings.style, dark, settings.accent, settings.surface, settings.frost, scheme) {
        glassColors(settings.style, dark, settings.accent, settings.surface, settings.frost, scheme)
    }
    val cs = scheme ?: if (dark) {
        darkColorScheme(
            primary = g.accent, secondary = g.accent2, background = g.bgTop, surface = g.container,
            onPrimary = Color.White, onBackground = g.text, onSurface = g.text, error = g.red,
            surfaceVariant = g.container, onSurfaceVariant = g.textDim,
        )
    } else {
        lightColorScheme(
            primary = g.accent, secondary = g.accent2, background = g.bgTop, surface = g.container,
            onPrimary = Color.White, onBackground = g.text, onSurface = g.text, error = g.red,
            surfaceVariant = g.container, onSurfaceVariant = g.textDim,
        )
    }
    val family = rememberAppFont(settings)
    val typography = remember(family, settings.fontSize, g.text, settings.lang) {
        appTypography(family, settings.fontSize.scale, g.text, settings.lang.tag)
    }
    CompositionLocalProvider(
        LocalGlass provides g,
        LocalSettings provides settings,
        LocalStrings provides strings,
        LocalLayoutDirection provides if (strings.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialTheme(colorScheme = cs, typography = typography, content = content)
    }
}
