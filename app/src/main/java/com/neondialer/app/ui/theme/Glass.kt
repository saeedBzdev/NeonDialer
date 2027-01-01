package com.neondialer.app.ui.theme

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.neondialer.app.logic.PhoneFormat
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.toShape
import kotlin.math.cos
import kotlin.math.sin

/** Shared backdrop for frosted glass. Null = no blur (translucent fallback only). */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * 1.2.2 perf: true inside page CONTENT (lists, settings cards, keypad) whose only backdrop is the page's
 * smooth background. A backdrop blur of a smooth gradient looks the same as the gradient itself, so
 * glass there draws the same tint without a RenderEffect per element (no per-frame blur of the
 * animated background behind every card / key). Floating chrome (dock, top rows, search field over a
 * list, sheets, toast) is outside and keeps the real blur.
 */
val LocalFlatGlass = staticCompositionLocalOf { false }

/** Turned off in screenshot tests so the infinite background animation lets Compose idle. */
val LocalAnimate = staticCompositionLocalOf { true }

/** Soft, slowly drifting gradient blobs behind everything (kept for the Neon style). */
@Composable
fun LiquidBackground(modifier: Modifier = Modifier) = AppBackground(modifier, forceFrosted = true)

/**
 * App background: plain matte white / black (default), or frosted colour blobs behind a frost veil
 * whose strength follows the frost slider.
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier, forceFrosted: Boolean = false) {
    val g = LocalGlass.current
    val frosted = forceFrosted || g.surface == com.neondialer.app.data.Surface.FROSTED ||
        g.style == com.neondialer.app.data.UiStyle.NEON
    if (!frosted) {
        Canvas(modifier.fillMaxSize()) { drawRect(Brush.verticalGradient(listOf(g.bgTop, g.bgBottom))) }
        return
    }
    // 1.2.2: the drifting phase is read in the DRAW phase only (1.1.0 read it in composition, so the
    // whole background recomposed 60 times a second while it animated)
    val phase: androidx.compose.runtime.State<Float>? = if (LocalAnimate.current) {
        val tr = rememberInfiniteTransition(label = "bg")
        tr.animateFloat(
            initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(28_000, easing = LinearEasing), RepeatMode.Restart),
            label = "phase",
        )
    } else null
    Canvas(modifier.fillMaxSize()) {
        val t = phase?.value ?: 0.9f
        drawRect(Brush.verticalGradient(listOf(g.bgTop, g.bgBottom)))
        val w = size.width
        val h = size.height
        val r = maxOf(w, h)
        val specs = listOf(
            Triple(0.15f, 0.12f, 0.55f),
            Triple(0.90f, 0.30f, 0.50f),
            Triple(0.25f, 0.78f, 0.60f),
            Triple(0.85f, 0.92f, 0.45f),
        )
        specs.forEachIndexed { i, (cx, cy, rad) ->
            val ph = t + i * 1.7f
            val c = Offset(
                w * cx + w * 0.10f * sin(ph),
                h * cy + h * 0.06f * cos(ph * 0.8f + i),
            )
            val color = g.blobs[i % g.blobs.size]
            val a = if (g.dark) 0.55f else 0.65f
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = a * color.alpha), color.copy(alpha = 0f)), center = c, radius = r * rad),
                radius = r * rad, center = c,
            )
        }
        // frost veil: the more frost, the softer / paler the colours
        if (g.style != com.neondialer.app.data.UiStyle.NEON || !g.dark) {
            drawRect(g.bgTop.copy(alpha = 0.10f + 0.55f * g.frost))
        }
    }
}

/**
 * Frosted glass surface: backdrop blur (API 31+ via Haze/RenderEffect, translucent scrim on
 * 29-30), plus a specular top sheen and a light-catching gradient rim.
 */
@Composable
fun Modifier.glass(shape: Shape, strong: Boolean = false, tint: Color? = null, blur: Boolean = true, rim: Boolean = true, sheen: Boolean = true): Modifier {
    val g = LocalGlass.current
    val haze = LocalHazeState.current
    if (g.solid) {
        // Material You Expressive: solid tonal surfaces, no backdrop blur, no rim.
        val fill = tint ?: if (strong) g.glassFillStrong else g.glassFill
        return this.clip(shape).background(fill)
    }
    val fill = tint ?: if (strong) g.glassFillStrong else g.glassFill
    val style = remember(g, fill) {
        HazeBlurStyle {
            blurRadius(g.blurRadius)
            noiseFactor(0.04f)
            backgroundColor(g.bgTop)
            colorEffects(listOf(HazeColorEffect.tint(fill)))
            fallbackColorEffect(HazeColorEffect.tint(if (tint != null) tint.copy(alpha = 0.85f) else g.glassFallback))
        }
    }
    val base = this.clip(shape)
    val blurred = when {
        // same tint the blur would draw (fallback tint where Haze can't blur, API 29-30)
        haze != null && blur && LocalFlatGlass.current ->
            base.background(if (blurSupported) fill else if (tint != null) tint.copy(alpha = 0.85f) else g.glassFallback)
        haze != null && blur && liveBlur -> base.hazeBlur(HazeInput.Sources(haze), style)
        // Small bubbles sitting on an already-frosted panel: translucent fill only.
        !blur -> base.background(
            if (tint != null) Brush.verticalGradient(listOf(tint, tint.copy(alpha = tint.alpha * 0.85f)))
            else Brush.verticalGradient(listOf(fill.copy(alpha = (fill.alpha * 1.35f).coerceAtMost(1f)), fill.copy(alpha = fill.alpha * 0.6f))),
        )
        else -> base.background(if (tint != null) tint.copy(alpha = 0.85f) else g.glassFallback)
    }
    // iOS 27 milky look: the same frosted fill without the specular sheen or the glossy rim.
    val withSheen = if (!sheen) blurred else blurred.drawWithContent {
        // specular sheen on the upper half, under the content
        drawRect(
            Brush.verticalGradient(
                0f to g.highlight, 0.45f to Color.Transparent, 1f to Color.Transparent,
            ),
        )
        drawContent()
    }
    if (!rim) return withSheen
    return withSheen.border(
        width = 1.dp,
        brush = Brush.linearGradient(
            0f to g.rimTop, 0.5f to g.rimBottom, 1f to g.rimTop.copy(alpha = g.rimTop.alpha * 0.5f),
            start = Offset.Zero, end = Offset.Infinite,
        ),
        shape = shape,
    )
}

/** Glass card with padding. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, corner: Dp = 24.dp, padding: Dp = 16.dp, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glass(RoundedCornerShape(corner)).padding(padding), content = content)
}

/** A round glass button that squishes when pressed (liquid feel). */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    tint: Color? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    contentDescription: String? = null,
    blur: Boolean = true,
    shape: Shape = CircleShape,
    solid: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val g = LocalGlass.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "press")
    val fill = when {
        tint != null -> tint
        selected -> g.text.copy(alpha = if (g.dark) 0.85f else 0.9f)
        else -> null
    }
    Box(
        modifier
            .size(size)
            .scale(sc)
            .then(
                if (solid) Modifier.clip(shape).background(fill ?: if (pressed) g.text.copy(alpha = 0.18f) else g.container)
                else Modifier
                    .then(if (g.solid) Modifier else Modifier.softShadow(shape, g.shadow, blur = 10.dp, dy = 3.dp))
                    .glass(shape, strong = pressed, tint = fill, blur = blur)
                    .then(if (g.solid) Modifier else Modifier.liquidRim(shape, g.dark, if (pressed) 1f else 0.8f)),
            )
            .combinedClickable(
                interactionSource = src, indication = null, enabled = enabled, role = Role.Button,
                onClickLabel = contentDescription, onClick = onClick, onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Icon + label under it, used in the in-call control grid and detail sheets. */
@Composable
fun GlassAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 66.dp,
    tint: Color? = null,
    labelWidth: Dp? = null,
    shape: Shape = CircleShape,
    solid: Boolean = false,
) {
    val g = LocalGlass.current
    Column(if (labelWidth != null) modifier.width(labelWidth) else modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        GlassCircleButton(onClick = onClick, size = size, selected = selected, enabled = enabled, tint = tint, contentDescription = label, shape = shape, solid = solid) {
            Icon(
                icon, contentDescription = label,
                tint = when {
                    tint != null -> onTint(tint)
                    selected -> if (g.dark) Color(0xFF0B1030) else Color.White
                    enabled -> g.text
                    else -> g.textDim.copy(alpha = 0.4f)
                },
                modifier = Modifier.size(size * 0.42f),
            )
        }
        Text(
            label, style = MaterialTheme.typography.labelMedium,
            color = if (enabled) g.textDim else g.textDim.copy(alpha = 0.4f),
            maxLines = if (labelWidth != null) 2 else 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Pill shaped glass chip. */
@Composable
fun GlassChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val g = LocalGlass.current
    Box(
        modifier
            .glass(RoundedCornerShape(50), tint = if (selected) g.accent.copy(alpha = 0.85f) else null)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, style = MaterialTheme.typography.labelLarge,
            color = if (selected) onTint(g.accent) else g.text, maxLines = 1,
        )
    }
}

// ---- Avatars ----

private val photoCache = LruCache<String, ImageBitmap>(80)

@Composable
fun rememberContactPhoto(uri: String?): ImageBitmap? {
    if (uri == null) return null
    val ctx = LocalContext.current
    var bmp by remember(uri) { mutableStateOf(photoCache.get(uri)) }
    LaunchedEffect(uri) {
        if (bmp == null) {
            bmp = withContext(Dispatchers.IO) {
                runCatching {
                    val b: Bitmap = if (android.os.Build.VERSION.SDK_INT >= 28) {
                        val src = ImageDecoder.createSource(ctx.contentResolver, uri.toUri())
                        ImageDecoder.decodeBitmap(src) { d, info, _ ->
                            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val s = info.size
                            val scale = 256f / maxOf(s.width, s.height).coerceAtLeast(1)
                            if (scale < 1f) d.setTargetSize((s.width * scale).toInt().coerceAtLeast(1), (s.height * scale).toInt().coerceAtLeast(1))
                        }
                    } else {
                        // Android 7-8.1 (no ImageDecoder): sampled BitmapFactory decode.
                        decodeSampled(ctx, uri, 256) ?: return@runCatching null
                    }
                    b.asImageBitmap().also { photoCache.put(uri, it) }
                }.getOrNull()
            }
        }
    }
    return bmp
}

/** BitmapFactory decode scaled down to about [maxPx] (power-of-two sampling); null when unreadable. */
internal fun decodeSampled(ctx: android.content.Context, uri: String, maxPx: Int): Bitmap? {
    val cr = ctx.contentResolver
    val u = uri.toUri()
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    cr.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
    return cr.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
}

private fun avatarColors(seed: String, g: GlassColors): List<Color> {
    val palette = listOf(
        listOf(Color(0xFF4F7CFF), Color(0xFF9B5CFF)),
        listOf(Color(0xFFFF5C93), Color(0xFFFF9E5C)),
        listOf(Color(0xFF00C6B8), Color(0xFF3A86FF)),
        listOf(Color(0xFF8E54E9), Color(0xFF4776E6)),
        listOf(Color(0xFFF7971E), Color(0xFFE94057)),
        listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
    )
    val idx = (seed.hashCode() and 0x7fffffff) % palette.size
    return palette[idx].map { if (g.dark) it else it.copy(alpha = 0.92f) }
}

@Composable
fun Avatar(name: String?, photoUri: String?, size: Dp, modifier: Modifier = Modifier) {
    val g = LocalGlass.current
    val photo = rememberContactPhoto(photoUri)
    val shape = avatarShape()
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(avatarColors(name ?: "#", g)))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.1f))), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            val ini = PhoneFormat.initial(name)
            if (ini == "#") {
                Icon(
                    Icons.Rounded.Person, null, tint = Color.White,
                    modifier = Modifier.size(size * 0.55f),
                )
            } else {
                Text(
                    ini, color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.42f).sp, fontFamily = Vazirmatn,
                )
            }
        }
        // glass sheen
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.28f), 0.5f to Color.Transparent)))
    }
}

/** Readable content color on top of a solid tint (dark text on light cyan, white otherwise). */
fun onTint(c: Color): Color = if (c.luminance() > 0.6f) Color(0xFF07122B) else Color.White

/** True when real backdrop blur is available. */
val blurSupported: Boolean get() = Build.VERSION.SDK_INT >= 31

/**
 * 1.3.1: false on phones whose GPU driver streaks the RenderEffect blur (see BlurPolicy).
 * 1.3.5: also false with Settings › Display › Glass blur = Off (snapshot state: read in composition).
 */
private val liveBlur: Boolean get() = com.neondialer.app.compat.BlurPolicy.enabled

/** Avatars are circles, except in Material You Expressive where they use the 9-sided cookie shape. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun avatarShape(): Shape =
    if (LocalGlass.current.style == com.neondialer.app.data.UiStyle.EXPRESSIVE) {
        androidx.compose.material3.MaterialShapes.Cookie9Sided.toShape()
    } else CircleShape

/** Expressive "sunny" shape for icon badges; circle in the other styles. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun badgeShape(): Shape =
    if (LocalGlass.current.style == com.neondialer.app.data.UiStyle.EXPRESSIVE) {
        androidx.compose.material3.MaterialShapes.Sunny.toShape()
    } else CircleShape

/** iOS-like superellipse ("squircle", n = 4). */
object SquircleShape : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
        val path = androidx.compose.ui.graphics.Path()
        val a = size.width / 2f
        val b = size.height / 2f
        val n = 4.0
        val steps = 96
        for (i in 0..steps) {
            val t = 2 * Math.PI * i / steps
            val ct = cos(t)
            val st = sin(t)
            val x = a + a * Math.signum(ct) * Math.pow(kotlin.math.abs(ct), 2 / n)
            val y = b + b * Math.signum(st) * Math.pow(kotlin.math.abs(st), 2 / n)
            if (i == 0) path.moveTo(x.toFloat(), y.toFloat()) else path.lineTo(x.toFloat(), y.toFloat())
        }
        path.close()
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

/**
 * Cheap grouped-list cell background (no backdrop blur, no per-row border): one cell of an
 * iOS-style rounded group. First/last cells get the rounded corners; a hairline inset divider
 * separates cells. Used by long lists (Recents, Contacts) so scrolling stays light.
 */
fun Modifier.listCell(g: GlassColors, first: Boolean, last: Boolean, corner: Dp = 24.dp, dividerStart: Dp = 70.dp, look: ListLook = ListLook.PLAIN): Modifier {
    val top = if (first) corner else 0.dp
    val bottom = if (last) corner else 0.dp
    val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
    val fill = when {
        g.solid -> g.glassFill
        look == ListLook.GLASS -> if (g.dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.42f)
        look == ListLook.CARD -> if (g.dark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.78f)
        g.dark -> Color.White.copy(alpha = 0.085f)
        else -> Color(0xFF0A0A1E).copy(alpha = 0.045f)
    }
    val divider = if (g.dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val glassy = look == ListLook.GLASS && !g.solid
    val base = this.clip(shape).background(fill)
    // Glass rows: top sheen + light-catching hairline rim (no per-row backdrop blur: the
    // background under them is already a soft frosted gradient, so scrolling stays cheap).
    val glassed = if (!glassy) base else base.drawWithContent {
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = if (g.dark) 0.07f else 0.35f), 1f to Color.Transparent, endY = if (first) 90f else 40f))
        drawContent()
    }.border(
        0.8.dp,
        Brush.verticalGradient(listOf(Color.White.copy(alpha = if (g.dark) 0.22f else 0.9f), Color.White.copy(alpha = if (g.dark) 0.06f else 0.35f))),
        shape,
    )
    return glassed.drawWithContent {
        drawContent()
        if (!last) {
            val x0 = dividerStart.toPx()
            val y = size.height - 0.5.dp.toPx()
            drawLine(divider, Offset(if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) 0f else x0, y), Offset(if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - x0 else size.width, y), 0.6.dp.toPx())
        }
    }
}

/**
 * Soft drop shadow drawn only OUTSIDE [shape] (a blurred, slightly lowered copy of the outline),
 * so it never darkens the inside of a translucent glass button the way an elevation shadow would.
 */
fun Modifier.softShadow(shape: Shape, color: Color, blur: Dp = 12.dp, dy: Dp = 4.dp): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }
    val blurPx = blur.toPx()
    val dyPx = dy.toPx()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        if (blurPx > 0.5f) maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
    }
    val androidPath = path.asAndroidPath()
    onDrawBehind {
        clipPath(path, androidx.compose.ui.graphics.ClipOp.Difference) {
            drawIntoCanvas { c ->
                c.nativeCanvas.save()
                c.nativeCanvas.translate(0f, dyPx)
                c.nativeCanvas.drawPath(androidPath, paint)
                c.nativeCanvas.restore()
            }
        }
    }
}

/**
 * Glossy iOS 26 "liquid glass" edge: a light-catching rim (bright top-left, faint middle, soft
 * bottom-right), an inner top gloss and a thin dark inner edge at the bottom for depth.
 * Draws over the content; [strength] 0..1 scales it (selected / pressed buttons shine more).
 */
fun Modifier.liquidRim(shape: Shape, dark: Boolean, strength: Float = 1f): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val w = 1.3.dp.toPx()
    val inset = w / 2
    val inner = shape.createOutline(Size(size.width - w, size.height - w), layoutDirection, this)
    val rim = Brush.linearGradient(
        0f to Color.White.copy(alpha = (if (dark) 0.85f else 1f) * strength),
        0.38f to Color.White.copy(alpha = 0.10f * strength),
        0.62f to Color.White.copy(alpha = 0.06f * strength),
        1f to Color.White.copy(alpha = (if (dark) 0.45f else 0.7f) * strength),
        start = Offset.Zero, end = Offset(size.width, size.height),
    )
    val gloss = Brush.verticalGradient(
        0f to Color.White.copy(alpha = (if (dark) 0.30f else 0.45f) * strength),
        0.42f to Color.White.copy(alpha = 0.04f * strength),
        0.5f to Color.Transparent,
        endY = size.height,
    )
    val depth = Brush.verticalGradient(
        0.6f to Color.Transparent,
        1f to Color.Black.copy(alpha = (if (dark) 0.22f else 0.08f) * strength),
        endY = size.height,
    )
    onDrawWithContent {
        drawContent()
        drawOutline(outline, gloss)
        drawOutline(outline, depth)
        translate(inset, inset) { drawOutline(inner, rim, style = Stroke(w)) }
    }
}

/**
 * iOS 27 liquid glass: a soft specular bloom that sits in the upper-left of the disc (the key-light
 * side, matching the rim in [liquidRim]) and a fine bright catch-light along the top edge, clipped
 * to [shape]. Over a smooth gradient the blur alone has nothing to show; this highlight, together
 * with the rim and the refraction, is what makes the surface read as a real glass button.
 * [strength] 0..1 scales it (pressed buttons shine a little more).
 */
fun Modifier.liquidSpecular(shape: Shape, strength: Float = 1f): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }
    val r = minOf(size.width, size.height) / 2f
    val bloomC = Offset(size.width * 0.34f, size.height * 0.24f)
    val bloom = Brush.radialGradient(
        0f to Color.White.copy(alpha = 0.40f * strength),
        0.42f to Color.White.copy(alpha = 0.14f * strength),
        1f to Color.Transparent,
        center = bloomC, radius = r * 0.68f,
    )
    val top = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.26f * strength),
        0.18f to Color.White.copy(alpha = 0.06f * strength),
        1f to Color.Transparent,
        startY = 0f, endY = r * 0.85f,
    )
    onDrawWithContent {
        drawContent()
        clipPath(path) {
            drawCircle(bloom, radius = r * 0.68f, center = bloomC)
            drawRect(top)
        }
    }
}

/**
 * iOS 27 in-call disc finish: a shallow clear-glass lens on top of the tinted blur ([glass]).
 * v4: the v3 finish was so quiet that on the phone the discs read as flat matte tiles, so this
 * version makes the light do the work the reference does:
 *  - a 1.35 dp Fresnel rim, bright along the upper-left key-light arc, faint at the sides and
 *    with the light returned on the lower-right,
 *  - a broad specular shelf across the top third (gloss) and a soft inner shade in the lower
 *    half (depth) so the interior is no longer one flat tone,
 *  - a thin caustic crescent just inside the rim on the lit side - light entering the glass and
 *    gathering before it leaves again.
 * [strength] scales the highlights (1 resting, >1 pressed); [rimAlpha] lets the light palette keep
 * the same geometry with less contrast.
 */
fun Modifier.ios27GlassEdge(shape: Shape, strength: Float = 1f, rimAlpha: Float = 1f): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val w = 1.35.dp.toPx()
    val inset = w / 2
    val inner = shape.createOutline(Size(size.width - w, size.height - w), layoutDirection, this)
    val k = strength * rimAlpha
    val lit = Offset(size.width * 0.12f, size.height * 0.02f)
    val rim = Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.84f * k),
        0.24f to Color.White.copy(alpha = 0.36f * k),
        0.52f to Color.White.copy(alpha = 0.12f * k),
        0.80f to Color.White.copy(alpha = 0.22f * k),
        1f to Color.White.copy(alpha = 0.48f * k),
        start = lit, end = Offset(size.width * 0.88f, size.height),
    )
    val gloss = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.20f * strength),
        0.15f to Color.White.copy(alpha = 0.09f * strength),
        0.40f to Color.White.copy(alpha = 0.02f * strength),
        0.55f to Color.Transparent,
        endY = size.height,
    )
    val depth = Brush.verticalGradient(
        0.48f to Color.Transparent,
        0.76f to Color.Black.copy(alpha = 0.10f * strength),
        0.92f to Color.Black.copy(alpha = 0.20f * strength),
        1f to Color.Black.copy(alpha = 0.30f * strength),
        endY = size.height,
    )
    val crescent = Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.46f * k),
        0.40f to Color.White.copy(alpha = 0.12f * k),
        0.60f to Color.Transparent,
        start = lit, end = Offset(size.width * 0.58f, size.height * 0.60f),
    )
    val ringIn = 2.8.dp.toPx()
    val ringStroke = 1.5.dp.toPx()
    val cr = shape.createOutline(Size((size.width - ringIn * 2).coerceAtLeast(1f), (size.height - ringIn * 2).coerceAtLeast(1f)), layoutDirection, this)
    onDrawWithContent {
        drawContent()
        drawOutline(outline, gloss)
        drawOutline(outline, depth)
        translate(ringIn, ringIn) { drawOutline(cr, crescent, style = Stroke(ringStroke)) }
        translate(inset, inset) { drawOutline(inner, rim, style = Stroke(w)) }
    }
}

/**
 * Turns whatever is drawn (text, icons) into a dot-matrix pattern, like the dotted type of
 * Nothing OS. Works for any script because it masks the rendered glyphs with a grid of dots.
 */
fun Modifier.dotMatrix(dot: Dp = 1.7.dp, gap: Dp = 0.8.dp): Modifier = this
    .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
    .drawWithCache {
        val cell = kotlin.math.max(3, kotlin.math.round((dot + gap).toPx()).toInt())
        val r = (dot.toPx() / 2f).coerceAtMost(cell / 2f)
        val bmp = androidx.compose.ui.graphics.ImageBitmap(cell, cell)
        androidx.compose.ui.graphics.Canvas(bmp).drawCircle(
            Offset(cell / 2f, cell / 2f), r, androidx.compose.ui.graphics.Paint().apply { color = Color.White; isAntiAlias = true },
        )
        val brush = androidx.compose.ui.graphics.ShaderBrush(
            androidx.compose.ui.graphics.ImageShader(bmp, androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated),
        )
        onDrawWithContent {
            drawContent()
            drawRect(brush, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        }
    }


/** How list rows are filled on top of the Recents / Contacts background (2.0.3). */
enum class ListLook { PLAIN, CARD, GLASS }

/** List-row look for the current Recents / Contacts background. */
val LocalListLook = staticCompositionLocalOf { ListLook.PLAIN }

fun listLookOf(b: com.neondialer.app.data.ListBg): ListLook = when (b) {
    com.neondialer.app.data.ListBg.DEFAULT -> ListLook.PLAIN
    com.neondialer.app.data.ListBg.GLASS, com.neondialer.app.data.ListBg.PREMIUM_GLASS -> ListLook.GLASS
    else -> ListLook.CARD
}

/**
 * Background of the Recents / Contacts / Favorites tabs (2.0.3): a matte colour (light / dark
 * variant), or for Liquid glass a soft frosted gradient with blurred accent blobs. Static (no
 * animation), drawn once per size.
 */
@Composable
fun ListBackground(bg: com.neondialer.app.data.ListBg, modifier: Modifier = Modifier) {
    val g = LocalGlass.current
    if (bg == com.neondialer.app.data.ListBg.DEFAULT) return
    if (bg == com.neondialer.app.data.ListBg.PREMIUM_GLASS) { PremiumGlassBackground(modifier); return }
    if (bg != com.neondialer.app.data.ListBg.GLASS) {
        val c = Color(if (g.dark && !bg.forceDark) bg.dark else bg.light)
        Canvas(modifier.fillMaxSize()) {
            drawRect(c)
            // a hint of depth on the colour (lighter top), like a matte card
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (g.dark) 0.03f else 0.30f), Color.Transparent), endY = size.height * 0.5f))
        }
        return
    }
    val dark = g.dark
    val a1 = g.accent
    val a2 = g.accent2
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.linearGradient(
                if (dark) listOf(Color(0xFF0B1024), Color(0xFF151033), Color(0xFF07131F)) else listOf(Color(0xFFE6EEFF), Color(0xFFF4EAFF), Color(0xFFE5F6FB)),
                start = Offset.Zero, end = Offset(w, h),
            ),
        )
        val blobs = listOf(
            Triple(Offset(w * 0.12f, h * 0.18f), w * 0.75f, a1.copy(alpha = if (dark) 0.48f else 0.42f)),
            Triple(Offset(w * 0.95f, h * 0.42f), w * 0.70f, a2.copy(alpha = if (dark) 0.40f else 0.36f)),
            Triple(Offset(w * 0.20f, h * 0.86f), w * 0.80f, Color(0xFF2EC5CE).copy(alpha = if (dark) 0.32f else 0.32f)),
        )
        blobs.forEach { (c, r, col) ->
            drawCircle(Brush.radialGradient(listOf(col, col.copy(alpha = 0f)), center = c, radius = r), radius = r, center = c)
        }
        // frost veil
        drawRect(if (dark) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.18f))
    }
}


// ================================================================= Premium Glass (1.1.0)

/** True while the Premium Glass background is shown: chrome (top bar, dock) uses the clearer premium tint. */
val LocalPremiumGlass = staticCompositionLocalOf { false }

/** Light translucent tint of premium glass chrome (lets the blurred content read through). */
fun premiumChromeTint(dark: Boolean): Color =
    if (dark) Color(0xFF161A30).copy(alpha = 0.34f) else Color.White.copy(alpha = 0.26f)

/**
 * Premium Glass background: several saturated colour blobs, heavily blurred (soft multi-stop radial
 * falloff, plus a blur of a cached small bitmap), under a frosted white / ink veil with a top sheen.
 * Static, drawn once per size.
 */
@Composable
fun PremiumGlassBackground(modifier: Modifier = Modifier) {
    val g = LocalGlass.current
    val dark = g.dark
    // 1.2.2 (from 1.2.1): rendered ONCE per size into a small bitmap (blobs + a real box blur in software) and
    // drawn scaled up. 1.1.0 drew it with a full-screen RenderEffect blur(48 dp) — re-applied on every
    // frame of every page slide (twice while two pages were on screen) and again inside each
    // backdrop blur that sampled it.
    androidx.compose.foundation.layout.Spacer(
        modifier.fillMaxSize().drawWithCache {
            val bmp = premiumBackdropBitmap(size.width, size.height, dark)
            val veil = if (dark) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.30f)
            val sheen = Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.05f else 0.25f), Color.Transparent), endY = size.height * 0.35f)
            onDrawBehind {
                drawImage(
                    bmp, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.Low,
                )
                // frosted veil + soft top sheen
                drawRect(veil)
                drawRect(sheen)
            }
        },
    )
}

/** The Premium Glass blobs at 1/8 scale, blurred (3-pass box blur ≈ gaussian 48 dp), cached per size + theme. */
private val premiumCache = LruCache<String, ImageBitmap>(4)

private fun premiumBackdropBitmap(fullW: Float, fullH: Float, dark: Boolean): ImageBitmap {
    val sw = (fullW / 8f).toInt().coerceIn(8, 400)
    val sh = (fullH / 8f).toInt().coerceIn(8, 800)
    val key = "${sw}x$sh-$dark"
    premiumCache.get(key)?.let { return it }
    val bmp = androidx.core.graphics.createBitmap(sw, sh)
    val c = android.graphics.Canvas(bmp)
    val w = sw.toFloat()
    val h = sh.toFloat()
    c.drawColor((if (dark) Color(0xFF0A0D1F) else Color(0xFFF6F3FF)).toArgb())
    val blobs = listOf(
        Triple(Offset(w * 0.05f, h * 0.10f), w * 0.85f, if (dark) Color(0xFF7B5CFF) else Color(0xFF9D86FF)),
        Triple(Offset(w * 0.98f, h * 0.22f), w * 0.75f, if (dark) Color(0xFFFF4FA3) else Color(0xFFFF8CC6)),
        Triple(Offset(w * 0.55f, h * 0.48f), w * 0.70f, if (dark) Color(0xFF2B8CFF) else Color(0xFF7CC4FF)),
        Triple(Offset(w * 0.02f, h * 0.70f), w * 0.80f, if (dark) Color(0xFF13C6B3) else Color(0xFF6FE3D0)),
        Triple(Offset(w * 0.95f, h * 0.88f), w * 0.80f, if (dark) Color(0xFFFF9A3D) else Color(0xFFFFC38A)),
    )
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    blobs.forEach { (ctr, r, col) ->
        val a = if (dark) 0.62f else 0.70f
        paint.shader = android.graphics.RadialGradient(
            ctr.x, ctr.y, r,
            intArrayOf(col.copy(alpha = a).toArgb(), col.copy(alpha = a * 0.75f).toArgb(), col.copy(alpha = a * 0.25f).toArgb(), col.copy(alpha = 0f).toArgb()),
            floatArrayOf(0f, 0.35f, 0.7f, 1f), android.graphics.Shader.TileMode.CLAMP,
        )
        c.drawCircle(ctr.x, ctr.y, r, paint)
    }
    boxBlur(bmp, radius = 6, passes = 3)
    return bmp.asImageBitmap().also { premiumCache.put(key, it) }
}

/** Separable box blur, [passes] times (≈ gaussian). Small bitmaps only. */
internal fun boxBlur(bmp: Bitmap, radius: Int, passes: Int) {
    val w = bmp.width
    val h = bmp.height
    val px = IntArray(w * h)
    bmp.getPixels(px, 0, w, 0, 0, w, h)
    val tmp = IntArray(w * h)
    fun pass(src: IntArray, dst: IntArray, len: Int, lines: Int, step: Int, lineStep: Int) {
        val win = radius * 2 + 1
        for (l in 0 until lines) {
            val base = l * lineStep
            var a = 0; var r = 0; var gg = 0; var b = 0
            for (k in -radius..radius) {
                val p = src[base + k.coerceIn(0, len - 1) * step]
                a += p ushr 24; r += (p shr 16) and 255; gg += (p shr 8) and 255; b += p and 255
            }
            for (i in 0 until len) {
                dst[base + i * step] = ((a / win) shl 24) or ((r / win) shl 16) or ((gg / win) shl 8) or (b / win)
                val out = src[base + (i - radius).coerceIn(0, len - 1) * step]
                val inn = src[base + (i + radius + 1).coerceIn(0, len - 1) * step]
                a += (inn ushr 24) - (out ushr 24)
                r += ((inn shr 16) and 255) - ((out shr 16) and 255)
                gg += ((inn shr 8) and 255) - ((out shr 8) and 255)
                b += (inn and 255) - (out and 255)
            }
        }
    }
    repeat(passes) {
        pass(px, tmp, w, h, 1, w)   // horizontal
        pass(tmp, px, h, w, w, 1)   // vertical
    }
    bmp.setPixels(px, 0, w, 0, 0, w, h)
}

/**
 * Frosted-glass top bar (CSS `backdrop-filter: blur()` look): real backdrop blur of whatever scrolls
 * under it (Haze / RenderEffect on API 31+, translucent fallback on 29-30), a light translucent tint,
 * a top sheen, a thin bright bottom edge and a soft shadow below.
 */
@Composable
fun Modifier.glassTopBar(): Modifier {
    val g = LocalGlass.current
    val haze = LocalHazeState.current
    val premium = LocalPremiumGlass.current
    if (g.solid) return this.background(g.bgTop.copy(alpha = 0.94f))
    val tint = if (premium) premiumChromeTint(g.dark) else (if (g.dark) Color.Black.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.62f))
    val style = remember(g, tint) {
        HazeBlurStyle {
            blurRadius(if (premium) 30.dp else g.blurRadius)
            noiseFactor(0.05f)
            backgroundColor(g.bgTop)
            colorEffects(listOf(HazeColorEffect.tint(tint)))
            fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = 0.92f)))
        }
    }
    val shadow = if (g.dark) Color.Black.copy(alpha = 0.35f) else g.shadow.copy(alpha = 0.10f)
    return this
        .drawBehind {
            // soft shadow under the bar
            val sh = 14.dp.toPx()
            drawRect(Brush.verticalGradient(listOf(shadow, Color.Transparent), startY = size.height, endY = size.height + sh), topLeft = Offset(0f, size.height), size = Size(size.width, sh))
        }
        .then(if (haze != null && liveBlur) Modifier.hazeBlur(HazeInput.Sources(haze), style) else Modifier.background(tint.copy(alpha = 0.92f)))
        .drawWithContent {
            drawRect(Brush.verticalGradient(0f to g.highlight.copy(alpha = g.highlight.alpha * 0.6f), 0.6f to Color.Transparent))
            drawContent()
            val px = 1.dp.toPx()
            drawRect(Color.White.copy(alpha = if (g.dark) 0.22f else 0.95f), topLeft = Offset(0f, size.height - px), size = Size(size.width, px))
            drawRect(Color.Black.copy(alpha = if (g.dark) 0.30f else 0.06f), topLeft = Offset(0f, size.height), size = Size(size.width, px * 0.8f))
        }
}

/**
 * Premium Glass button (1.1.0, in-call buttons and the Premium Glass keypad skin): translucent,
 * strongly blurred backdrop (Haze 30 dp; translucent fill on API 29-30 / Material You), a bright
 * light-catching rim, a top sheen and a soft inner glow. [tint] = a coloured key (call / end).
 */
@Composable
fun Modifier.premiumGlassButton(shape: Shape, pressed: Boolean = false, selected: Boolean = false, tint: Color? = null): Modifier {
    val g = LocalGlass.current
    val haze = LocalHazeState.current
    val dark = g.dark
    val fill = tint?.let { if (pressed) it.copy(alpha = (it.alpha + 0.12f).coerceAtMost(1f)) else it } ?: when {
        selected -> Color.White.copy(alpha = if (dark) 0.84f else 0.94f)
        pressed -> Color.White.copy(alpha = if (dark) 0.28f else 0.58f)
        dark -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.36f)
    }
    val style = remember(g, fill) {
        HazeBlurStyle {
            blurRadius(30.dp)
            noiseFactor(0.05f)
            backgroundColor(g.bgTop)
            colorEffects(listOf(HazeColorEffect.tint(fill)))
            fallbackColorEffect(HazeColorEffect.tint(fill.copy(alpha = (fill.alpha + 0.25f).coerceAtMost(0.95f))))
        }
    }
    val base = this.clip(shape)
    val blurred = when {
        // 1.2.2: over a smooth page background only (keypad): the blur's own tint, no RenderEffect
        haze != null && !g.solid && LocalFlatGlass.current ->
            base.background(if (blurSupported) fill else fill.copy(alpha = (fill.alpha + 0.25f).coerceAtMost(0.95f)))
        haze != null && !g.solid && liveBlur -> base.hazeBlur(HazeInput.Sources(haze), style)
        else -> base.background(fill.copy(alpha = (fill.alpha + 0.22f).coerceAtMost(0.95f)))
    }
    return blurred.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val sheen = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.24f else 0.55f), 0.5f to Color.Transparent, 1f to Color.Transparent,
        )
        val glow = Brush.radialGradient(
            0.55f to Color.Transparent, 1f to Color.White.copy(alpha = if (dark) 0.14f else 0.22f),
            center = Offset(size.width / 2f, size.height / 2f), radius = size.minDimension * 0.62f,
        )
        // drawn on the clipped edge, so about half of the stroke shows: ~1.1 dp bright rim
        val rimW = 2.2.dp.toPx()
        val rim = Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.98f), 0.45f to Color.White.copy(alpha = if (dark) 0.22f else 0.35f), 1f to Color.White.copy(alpha = 0.80f),
            start = Offset.Zero, end = Offset(size.width, size.height),
        )
        onDrawWithContent {
            drawOutline(outline, sheen)
            drawOutline(outline, glow)
            drawContent()
            drawOutline(outline, rim, style = Stroke(rimW))
        }
    }
}
