package com.neondialer.app.ui.incall

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import com.neondialer.app.compat.BlurPolicy
import com.neondialer.app.ui.theme.LocalGlass

/**
 * Real AGSL refraction for the glass in-call buttons (Android 13+).
 *
 * The button's glass layer (blurred backdrop + tint + rim) is rendered as its own layer and then
 * passed through a runtime shader: a convex-lens displacement that is strongest near the rim (the
 * picture behind the glass bends inward there), per-channel dispersion on the lit side (warm/cool
 * fringe) and a caustic ring where light gathers at the edge. Nothing is animated by the shader, so
 * there is no per-frame cost beyond the layer redraw itself.
 *
 * Strengths: [SUBTLE] for the Classic glass button, [IOS27] for the iOS 27 liquid-glass controls
 * (a clear lens bend with a visible caustic ring on the key-light side) and [STRONG] for Premium
 * Glass (the most refracting / brightest of the three). Callers that cannot run the shader
 * (Android < 13, the GPU driver refuses it or the Material You solid theme) simply keep the plain
 * glass: [Modifier.glassRefract] is a no-op there.
 */
object GlassRefract {
    /** Subtle: light bend, almost no colour split (Classic glass button / previews). */
    const val SUBTLE = 0.34f

    /** iOS 27: a clear liquid-glass lens - medium bend, readable caustic ring, a little dispersion. */
    const val IOS27 = 0.58f

    /** Premium Glass: deeper bend, visible dispersion, brighter caustic. */
    const val STRONG = 1f

    internal const val SRC = """
uniform shader content;
uniform float2 uCenter;
uniform float uRadius;
uniform float uLevel;
uniform float uPress;

half4 main(float2 xy) {
    float2 p = xy - uCenter;
    float dist = length(p);
    float r = dist / max(uRadius, 1.0);
    if (r >= 1.0) { return content.eval(xy); }
    float2 n = dist > 0.0001 ? p / dist : float2(0.0, 0.0);

    // convex lens: the sample slides toward the centre, most of all at the rim (r^2 curve)
    float k = r * r;
    float bend = mix(0.045, 0.130, uLevel) * (1.0 + 0.22 * uPress);
    float chroma = mix(0.9, 3.4, uLevel) * k;
    float2 q = uCenter + p * (1.0 - bend * k);

    half4 cg = content.eval(q);
    half4 cr = content.eval(q + n * chroma);
    half4 cb = content.eval(q - n * chroma);
    half4 c = half4(cr.r, cg.g, cb.b, cg.a);

    // soft seam: the outermost pixels keep their original content (crisp rim, no hard cut)
    float edge = 1.0 - smoothstep(0.962, 1.0, r);
    c = mix(content.eval(xy), c, edge);

    // caustic: light gathers in the glass in a hairline band that hugs the rim on the key-light
    // side (upper left). v3: the band starts at r 0.86 instead of 0.60 and is about half as
    // bright - the old wide ring read as a thick bright circle painted on the glass, while the
    // reference rim is 1-2 px of light over an almost uniform interior.
    float key = max(dot(n, normalize(float2(-0.55, -0.84))), 0.0);
    float bounce = max(dot(n, normalize(float2(0.50, 0.86))), 0.0);
    float ring = smoothstep(0.86, 0.975, r) * (0.28 + 0.72 * key) * edge;
    float add = ring * (mix(0.04, 0.15, uLevel) + 0.05 * uPress);
    float ring2 = smoothstep(0.88, 1.0, r) * bounce * edge;
    float add2 = ring2 * mix(0.015, 0.055, uLevel);

    c.rgb = c.rgb + half3(add) + half3(0.35, 0.60, 1.0) * half(add2);
    c.a = half(min(1.0, float(c.a) + add + add2));
    return c;
}
"""

    /** Preview-tile glass (a 20 dp disc, no backdrop to sample): procedural lens ring + dispersion. */
    internal const val PREVIEW_SRC = """
uniform float2 uSize;
uniform float uLevel;
uniform float uSelected;

half4 main(float2 xy) {
    float2 sz = max(uSize, float2(1.0, 1.0));
    float R = 0.5 * min(sz.x, sz.y);
    float2 p = (xy - sz * 0.5) / max(R, 1.0);
    float r = length(p);
    if (r > 1.0) { return half4(0.0); }
    float2 n = p / max(r, 0.0001);
    float key = max(dot(n, normalize(float2(-0.55, -0.84))), 0.0);
    float bounce = max(dot(n, normalize(float2(0.50, 0.86))), 0.0);

    // v3: the tile matches the in-call disc - a mostly clear fill (alpha ~0.12 at iOS 27), a thin
    // refracted band only near the rim, a hairline Fresnel edge and a small specular; the old tile
    // was much milkier and is what the Settings preview showed.
    float3 col = float3(1.0);
    float a = mix(0.09, 0.16, uLevel);
    if (uSelected > 0.5) { a = mix(0.62, 0.74, uLevel); }

    // refracted band hugging the rim, with warm / cool dispersion on the two light sides
    float band = smoothstep(0.78, 0.94, r) * (1.0 - smoothstep(0.95, 1.0, r));
    col = mix(col, float3(1.0, 0.92, 0.98), band * key * mix(0.20, 0.55, uLevel));
    col = mix(col, float3(0.86, 0.95, 1.0), band * bounce * mix(0.16, 0.45, uLevel));
    a += band * (0.22 + 0.68 * key) * mix(0.10, 0.24, uLevel);

    // Fresnel rim
    float rim = smoothstep(0.93, 1.0, r) * (0.26 + 0.40 * max(key, bounce * 0.6));
    a = max(a, rim);

    // specular
    float2 h = p - float2(-0.30, -0.42);
    float hi = exp(-dot(h, h) * mix(7.5, 5.0, uLevel));
    a = clamp(a + hi * mix(0.12, 0.20, uLevel), 0.0, 1.0);

    a = clamp(a, 0.0, 1.0);
    return half4(half3(col * a), half(a));
}
"""

    /** Untyped on purpose: no RuntimeShader type leaks outside the API-33 holder (see proguard-rules). */
    fun createOrNull(): Any? =
        if (Build.VERSION.SDK_INT >= 33) runCatching { GlassRefractApi33.create() }.getOrNull() else null

    fun effectOrNull(handle: Any, cx: Float, cy: Float, radius: Float, level: Float, press: Float): RenderEffect? =
        if (Build.VERSION.SDK_INT >= 33) runCatching { GlassRefractApi33.effect(handle, cx, cy, radius, level, press) }.getOrNull() else null

    /** Preview-tile glass brush; null below Android 13 (callers keep their gradient). */
    fun previewBrushOrNull(level: Float, selected: Boolean): ShaderBrush? =
        if (Build.VERSION.SDK_INT >= 33) runCatching { GlassRefractApi33.previewBrush(level, selected) }.getOrNull() else null
}

/**
 * Puts the AGSL refraction on this button's glass layer. Put it *before* the glass modifiers
 * (they, and only they, are drawn inside the layer; the icon stays crisp on top): the layer size
 * is read inside the graphics-layer block, so nothing recomposes while the press spring runs.
 */
@Composable
internal fun Modifier.glassRefract(level: Float, pressed: Boolean, enabled: Boolean = true): Modifier {
    val g = LocalGlass.current
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "refractPress")
    val on = enabled && !g.solid && Build.VERSION.SDK_INT >= 33 && BlurPolicy.enabled
    val shader: Any = remember(on) { if (on) GlassRefract.createOrNull() else null } ?: return this
    return this.graphicsLayer {
        if (size.width > 0 && size.height > 0) {
            val rad = minOf(size.width, size.height) / 2f
            renderEffect = GlassRefract.effectOrNull(shader, size.width / 2f, size.height / 2f, rad, level, press)
        }
    }
}
