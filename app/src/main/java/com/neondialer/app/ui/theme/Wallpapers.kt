package com.neondialer.app.ui.theme

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.neondialer.app.data.WallpaperStore
import com.neondialer.app.data.CallBg
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.WALLPAPER_CUSTOM
import com.neondialer.app.i18n.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

/**
 * Bundled in-call wallpapers. They are generated with Canvas gradients and shapes at draw time
 * (original artwork, no image files, no copyrighted pictures) so they are sharp at any size.
 */
object Wallpapers {
    const val COUNT = 7

    /** The iOS 27 warm brown frosted backdrop (default call background). */
    const val IOS27 = com.neondialer.app.data.WALLPAPER_IOS27

    fun name(i: Int, s: Strings) = when (i) {
        0 -> s.wpAurora
        1 -> s.wpWaves
        2 -> s.wpSunset
        3 -> s.wpOcean
        4 -> s.wpMint
        5 -> s.wpMidnight
        else -> s.wpIos27
    }

    fun draw(scope: DrawScope, i: Int) = with(scope) {
        val w = size.width
        val h = size.height
        val r = maxOf(w, h)
        when (i) {
            0 -> { // Aurora: navy night with green/teal/violet curtains
                drawRect(Brush.verticalGradient(listOf(Color(0xFF020814), Color(0xFF071A2E), Color(0xFF0B0F24))))
                listOf(Triple(0.25f, Color(0xFF2CFFB0), 0.55f), Triple(0.55f, Color(0xFF18C4FF), 0.45f), Triple(0.8f, Color(0xFFA05CFF), 0.5f)).forEach { (cx, c, a) ->
                    val path = Path()
                    path.moveTo(w * (cx - 0.35f), h * 0.05f)
                    for (k in 0..20) {
                        val t = k / 20f
                        path.lineTo(w * (cx - 0.35f + 0.7f * t), h * (0.18f + 0.1f * sin(t * PI.toFloat() * 2f + cx * 5f)))
                    }
                    path.lineTo(w * (cx + 0.35f), h * 0.75f)
                    path.lineTo(w * (cx - 0.35f), h * 0.75f)
                    path.close()
                    drawPath(path, Brush.verticalGradient(listOf(c.copy(alpha = 0f), c.copy(alpha = a), c.copy(alpha = 0f)), startY = h * 0.08f, endY = h * 0.72f))
                }
                stars(0xA11CE, 70)
            }
            1 -> { // Glass waves: blue-violet with layered translucent waves
                drawRect(Brush.linearGradient(listOf(Color(0xFF2E5BFF), Color(0xFF6A3CFF), Color(0xFFB04CFF)), Offset.Zero, Offset(w, h)))
                for (layer in 0..4) {
                    val y0 = h * (0.35f + layer * 0.13f)
                    val path = Path().apply {
                        moveTo(0f, y0)
                        for (k in 0..24) {
                            val t = k / 24f
                            lineTo(w * t, y0 + h * 0.05f * sin(t * PI.toFloat() * 2.4f + layer * 1.3f))
                        }
                        lineTo(w, h); lineTo(0f, h); close()
                    }
                    drawPath(path, Color.White.copy(alpha = 0.07f + layer * 0.02f))
                    drawPath(path, Color.White.copy(alpha = 0.35f), style = Stroke(1.2.dp.toPx()))
                }
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), Offset(w * 0.8f, h * 0.15f), r * 0.35f), r * 0.35f, Offset(w * 0.8f, h * 0.15f))
            }
            2 -> { // Sunset: warm gradient, soft sun and a glass disc
                drawRect(Brush.verticalGradient(listOf(Color(0xFFFF9A3C), Color(0xFFFF5E7E), Color(0xFF8A3FD1), Color(0xFF2A1857))))
                val sun = Offset(w * 0.5f, h * 0.42f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1C2), Color(0xFFFFB36B).copy(alpha = 0.6f), Color.Transparent), sun, r * 0.32f), r * 0.32f, sun)
                drawCircle(Color.White.copy(alpha = 0.12f), w * 0.36f, Offset(w * 0.5f, h * 0.62f))
                drawCircle(Color.White.copy(alpha = 0.45f), w * 0.36f, Offset(w * 0.5f, h * 0.62f), style = Stroke(1.5.dp.toPx()))
            }
            3 -> { // Ocean: deep teal with glass bubbles
                drawRect(Brush.verticalGradient(listOf(Color(0xFF00B4D8), Color(0xFF0077B6), Color(0xFF03045E))))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF90E0EF).copy(alpha = 0.6f), Color.Transparent), Offset(w * 0.2f, h * 0.1f), r * 0.5f), r * 0.5f, Offset(w * 0.2f, h * 0.1f))
                val rnd = java.util.Random(0x0CEA)
                repeat(14) {
                    val c = Offset(rnd.nextFloat() * w, h * (0.3f + rnd.nextFloat() * 0.7f))
                    val rr = w * (0.03f + rnd.nextFloat() * 0.11f)
                    drawCircle(Color.White.copy(alpha = 0.08f), rr, c)
                    drawCircle(Color.White.copy(alpha = 0.35f), rr, c, style = Stroke(1.dp.toPx()))
                    drawCircle(Color.White.copy(alpha = 0.5f), rr * 0.18f, c + Offset(-rr * 0.4f, -rr * 0.4f))
                }
            }
            4 -> { // Mint: pastel mint/teal with soft glass rings
                drawRect(Brush.linearGradient(listOf(Color(0xFFB8F5E0), Color(0xFF5FD3C0), Color(0xFF2A8C8C)), Offset(0f, 0f), Offset(w * 0.4f, h)))
                listOf(Triple(0.2f, 0.25f, 0.28f), Triple(0.85f, 0.5f, 0.35f), Triple(0.35f, 0.85f, 0.3f)).forEach { (x, y, rad) ->
                    val c = Offset(w * x, h * y)
                    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f)), c, w * rad), w * rad, c)
                    drawCircle(Color.White.copy(alpha = 0.6f), w * rad, c, style = Stroke(1.2.dp.toPx()))
                }
            }
            5 -> { // Midnight neon: black with glowing magenta / cyan rings
                drawRect(Color(0xFF05050A))
                val c = Offset(w * 0.5f, h * 0.45f)
                listOf(Color(0xFFFF2BD6) to 0.42f, Color(0xFF00E5FF) to 0.32f, Color(0xFF7C4DFF) to 0.22f).forEach { (col, rad) ->
                    for (gl in 0..3) drawCircle(col.copy(alpha = 0.10f), w * rad, c, style = Stroke((10 - gl * 2.5f).dp.toPx()))
                    drawCircle(col, w * rad, c, style = Stroke(1.6.dp.toPx()))
                }
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF05050A)), startY = h * 0.6f, endY = h))
                stars(0x5EED, 40)
            }
            else -> { // iOS 27 liquid-glass backdrop: warm golden brown up top, a milky haze
                // drifting through the middle, cooling into slate-violet at the bottom - the
                // out-of-focus warmth of the reference call screen (original gradient artwork).
                drawRect(
                    Brush.verticalGradient(
                        0f to Color(0xFF664A2D), 0.30f to Color(0xFF6A513A), 0.52f to Color(0xFF67544D),
                        0.72f to Color(0xFF4F434C), 0.88f to Color(0xFF3D3A48), 1f to Color(0xFF34323E),
                    ),
                )
                // warm on the left, cooler mauve on the right
                drawRect(
                    Brush.horizontalGradient(
                        0f to Color(0xFF73522A).copy(alpha = 0.34f), 0.50f to Color(0xFF60482F).copy(alpha = 0.0f),
                        0.62f to Color(0xFF56526E).copy(alpha = 0.0f), 1f to Color(0xFF56526E).copy(alpha = 0.30f),
                    ),
                )
                // golden light pooling in the upper left
                val gold = Offset(w * 0.20f, h * 0.22f)
                drawCircle(
                    Brush.radialGradient(
                        0f to Color(0xFF96693A).copy(alpha = 0.34f), 0.55f to Color(0xFF8A6034).copy(alpha = 0.14f),
                        1f to Color(0xFF8A6034).copy(alpha = 0f), center = gold, radius = w * 0.62f,
                    ),
                    w * 0.62f, gold,
                )
                // milky warm haze across the middle (a little right of centre)
                val haze = Offset(w * 0.60f, h * 0.56f)
                drawCircle(
                    Brush.radialGradient(
                        0f to Color(0xFFB49D95).copy(alpha = 0.42f), 0.5f to Color(0xFFA08A82).copy(alpha = 0.18f),
                        1f to Color(0xFFA08A82).copy(alpha = 0f), center = haze, radius = w * 0.55f,
                    ),
                    w * 0.55f, haze,
                )
                val haze2 = Offset(w * 0.34f, h * 0.50f)
                drawCircle(
                    Brush.radialGradient(
                        0f to Color(0xFFA38C82).copy(alpha = 0.12f), 1f to Color(0xFFA38C82).copy(alpha = 0f),
                        center = haze2, radius = w * 0.36f,
                    ),
                    w * 0.36f, haze2,
                )
                // cool slate-violet pooling toward the bottom right
                val violet = Offset(w * 0.82f, h * 0.86f)
                drawCircle(
                    Brush.radialGradient(
                        0f to Color(0xFF53516F).copy(alpha = 0.36f), 1f to Color(0xFF53516F).copy(alpha = 0f),
                        center = violet, radius = w * 0.60f,
                    ),
                    w * 0.60f, violet,
                )
                // light fall-off at the very top and a deeper shade at the foot
                drawRect(Brush.verticalGradient(listOf(Color(0xFF241C14).copy(alpha = 0.16f), Color.Transparent), startY = 0f, endY = h * 0.10f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF1F1D28).copy(alpha = 0.34f)), startY = h * 0.76f, endY = h))
            }
        }
    }

    private fun DrawScope.stars(seed: Long, n: Int) {
        val rnd = java.util.Random(seed)
        repeat(n) {
            drawCircle(Color.White.copy(alpha = 0.25f + rnd.nextFloat() * 0.6f), (0.6f + rnd.nextFloat() * 1.4f).dp.toPx(), Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height * 0.7f))
        }
    }
}

/** One wallpaper thumbnail / full-screen drawing. */
@Composable
fun WallpaperCanvas(index: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) { Wallpapers.draw(this, index) }
}

/** Result of loading the user's own wallpaper file. */
sealed interface WallpaperLoad {
    data object Loading : WallpaperLoad
    data object Failed : WallpaperLoad
    data class Ready(val image: ImageBitmap) : WallpaperLoad
}

private val wallpaperCache = android.util.LruCache<String, ImageBitmap>(3)

/**
 * Loads a stored wallpaper file off the main thread, sampled to [maxLongSidePx] (0 = screen size).
 * Never throws: any failure (missing file, old content:// value, corrupt image, out of memory) is
 * reported as [WallpaperLoad.Failed] so callers can fall back to the matte background.
 */
@Composable
fun rememberWallpaperFile(path: String?, maxLongSidePx: Int = 0): WallpaperLoad {
    val ctx = LocalContext.current.applicationContext
    val cacheKey = "$path@$maxLongSidePx"
    var result by remember(cacheKey) {
        mutableStateOf(wallpaperCache.get(cacheKey)?.let { WallpaperLoad.Ready(it) } ?: if (path == null) WallpaperLoad.Failed else WallpaperLoad.Loading)
    }
    LaunchedEffect(cacheKey) {
        if (result != WallpaperLoad.Loading) return@LaunchedEffect
        result = withContext(Dispatchers.IO) {
            val bmp = WallpaperStore.load(ctx, path, if (maxLongSidePx > 0) maxLongSidePx else WallpaperStore.targetLongSide(ctx))
            if (bmp == null) WallpaperLoad.Failed
            else runCatching { bmp.prepareToDraw(); bmp.asImageBitmap() }.getOrNull()
                ?.also { wallpaperCache.put(cacheKey, it) }?.let { WallpaperLoad.Ready(it) } ?: WallpaperLoad.Failed
        }
    }
    return result
}

/**
 * Full-screen in-call backdrop: matte (app background), the caller's photo (blurred) or a
 * wallpaper (bundled or the user's own), with the chosen blur and a legibility scrim.
 * The user's own photo falls back to the matte background if it cannot be opened.
 */
@Composable
fun CallBackdrop(settings: SettingsState, photoUri: String?, modifier: Modifier = Modifier) {
    val blurDp = (settings.callBlur * 48f).dp
    // The iOS 27 backdrop is already a soft frosted gradient: blurring it again would only fade its
    // edges, and it keeps its own colours without the heavy photo scrim.
    val ios27 = settings.callBg == CallBg.WALLPAPER && settings.wallpaper == Wallpapers.IOS27
    // RenderEffect blur exists on Android 12+ only; 10-11 show the picture unblurred.
    val blurMod = if (!ios27 && blurDp > 0.5.dp && Build.VERSION.SDK_INT >= 31) Modifier.blur(blurDp) else Modifier
    val customSelected = settings.callBg == CallBg.WALLPAPER && settings.wallpaper == WALLPAPER_CUSTOM
    val custom = if (customSelected) rememberWallpaperFile(settings.customWallpaper) else null
    if (settings.callBg == CallBg.MATTE || custom == WallpaperLoad.Failed) {
        AppBackground(modifier)
        return
    }
    Box(modifier.fillMaxSize().background(Color.Black)) {
        val photo = if (settings.callBg == CallBg.PHOTO) rememberContactPhoto(photoUri) else null
        when {
            photo != null -> Image(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().then(blurMod))
            custom is WallpaperLoad.Ready -> Image(custom.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().then(blurMod))
            custom == WallpaperLoad.Loading -> {}
            else -> WallpaperCanvas(settings.wallpaper.coerceIn(0, Wallpapers.COUNT - 1), Modifier.fillMaxSize().then(blurMod))
        }
        // legibility scrim (stronger for photos, which may be bright)
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = when { photo != null || custom != null -> 0.36f; ios27 -> 0.04f; else -> 0.26f }))
            if (!ios27) drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent), startY = 0f, endY = size.height * 0.45f))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = if (ios27) 0.12f else 0.45f)), startY = size.height * 0.45f, endY = size.height))
        }
    }
}

@Suppress("unused")
private val thumbSize = Size(1f, 1f)
