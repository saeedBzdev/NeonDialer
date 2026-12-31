package com.neondialer.app.ui.incall

import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.dp
import com.neondialer.app.compat.BlurPolicy
import com.neondialer.app.ui.theme.LocalFlatGlass
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.blurSupported
import com.neondialer.app.ui.theme.liquidRim
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * ColorOS 17 key glass ("Premium Glass", clearer than the iOS 26 glass). The disc is drawn by a real
 * AGSL lens shader on Android 13+: a nearly clear body, a refracted bright band and Fresnel rim that
 * follow the key light, soft specular highlights, and faint warm/cool dispersion on the rim.
 * Below Android 13 (or when the GPU refuses the shader) the same glass is drawn with plain gradients.
 */
object ColorosGlassShader {
    internal const val SRC = """
uniform float2 uSize;
uniform float uDark;
uniform float uSelected;
uniform float uRed;

half4 main(float2 xy) {
    float2 sz = max(uSize, float2(1.0, 1.0));
    float R = 0.5 * min(sz.x, sz.y);
    float2 p = (xy - sz * 0.5) / R;
    float r = length(p);
    if (r > 1.0) { return half4(0.0); }
    float2 n = p / max(r, 0.0001);

    // key light from the upper left, bounce light from the lower right
    float keyL = max(dot(n, normalize(float2(-0.55, -0.84))), 0.0);
    float bounceL = max(dot(n, normalize(float2(0.50, 0.86))), 0.0);
    float rimL = pow(keyL, 5.0);
    float rimB = pow(bounceL, 7.0);

    // lens thickness band just inside the edge: light bends and gathers here
    float band = smoothstep(0.58, 0.92, r) * (1.0 - smoothstep(0.955, 1.0, r));
    float thick = 0.45 + 0.55 * max(keyL, bounceL * 0.6);

    // specular: crisp highlight upper-left, faint bounce lower-right
    float2 h1 = p - float2(-0.32, -0.44);
    float hi1 = exp(-dot(h1, h1) * 5.5);
    float2 h2 = p - float2(0.34, 0.48);
    float hi2 = exp(-dot(h2, h2) * 13.0);

    float3 white = float3(1.0);

    if (uRed > 0.5) {
        // liquid red end key: saturated core, glossy top, bright rim
        float sheen = 0.70 + 0.34 * (1.0 - smoothstep(-0.7, 0.9, p.y));
        float3 c = float3(1.0, 0.16, 0.10) * sheen;
        c = mix(c, float3(1.0, 0.60, 0.54), hi1 * 0.50);
        c = mix(c, float3(0.76, 0.07, 0.04), smoothstep(0.25, 1.0, p.y) * 0.40);
        float rim = smoothstep(0.88, 0.985, r) * (0.28 + 0.72 * keyL);
        c = mix(c, white, rim * 0.58 + rimB * 0.32 + hi1 * 0.25);
        float ar = clamp(0.80 + rim * 0.18 + hi1 * 0.10, 0.0, 1.0);
        return half4(c * ar, ar);
    }

    // near-clear body: a touch more milky in the dark theme so the keys still read
    float body = mix(0.030, 0.065, uDark);
    float3 col = float3(0.93, 0.96, 1.0);
    if (uSelected > 0.5) { body = mix(0.62, 0.72, uDark); col = white; }
    float a = body;

    // refracted band: bright milky ring that follows the light
    float ring = band * thick;
    a += ring * mix(0.40, 0.48, uDark);
    col = mix(col, white, ring);

    // Fresnel edge
    float edge = smoothstep(0.955, 1.0, r);
    float edgeL = 0.26 + 0.44 * max(keyL, bounceL * 0.6);
    a = max(a, edge * edgeL);

    // dispersion: warm and cool fringes where the band catches the strongest light
    float disp = smoothstep(0.78, 0.97, r) * (1.0 - smoothstep(0.955, 1.0, r));
    col = mix(col, float3(1.0, 0.90, 0.96), disp * keyL * 0.45);
    col = mix(col, float3(0.86, 0.96, 1.0), disp * bounceL * 0.45);

    // specular
    a += hi1 * mix(0.34, 0.42, uDark);
    a += hi2 * 0.10;
    col = mix(col, white, hi1 * 0.8);

    a = clamp(a, 0.0, 1.0);
    return half4(col * a, a);
}
"""

    /** Untyped on purpose: no RuntimeShader type leaks outside the API-33 holder (see proguard-rules). */
    fun brushOrNull(dark: Boolean, selected: Boolean, red: Boolean): ShaderBrush? =
        if (Build.VERSION.SDK_INT >= 33) runCatching { ColorosGlassApi33.brush(dark, selected, red) }.getOrNull() else null
}

/** The only place RuntimeShader is named (kept out of line in proguard-rules.pro). */
@RequiresApi(33)
internal object ColorosGlassApi33 {
    @JvmStatic
    fun brush(dark: Boolean, selected: Boolean, red: Boolean): ShaderBrush = object : ShaderBrush() {
        override fun createShader(size: Size): Shader {
            val sh = RuntimeShader(ColorosGlassShader.SRC)
            sh.setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            sh.setFloatUniform("uDark", if (dark) 1f else 0f)
            sh.setFloatUniform("uSelected", if (selected) 1f else 0f)
            sh.setFloatUniform("uRed", if (red) 1f else 0f)
            return sh
        }
    }
}

/**
 * Premium-glass circle for a ColorOS 17 in-call key: nearly clear (more transparent than the iOS 26
 * glass), frosted backdrop via Haze when the phone allows live blur, the AGSL lens on top, and a
 * plain-gradient fallback (liquidRim) on Android 7-12 or with Strong glass blur turned off.
 */
@Composable
internal fun Modifier.colorosKeyGlass(red: Boolean, selected: Boolean = false, pressed: Boolean = false): Modifier {
    val g = LocalGlass.current
    val dark = g.dark
    if (g.solid) {
        // Material You Expressive: solid tonal disc, no glass.
        val fill = when {
            red -> Color(0xFFEB3B2E).copy(alpha = if (pressed) 0.90f else 0.96f)
            selected -> g.glassFillStrong
            pressed -> g.glassFillStrong
            else -> g.glassFill
        }
        return this.clip(CircleShape).background(fill)
    }
    val tint = when {
        red -> Color(0xFFEB3B2E).copy(alpha = if (pressed) 0.62f else 0.54f)
        selected -> Color.White.copy(alpha = if (dark) 0.14f else 0.22f)
        pressed -> Color.White.copy(alpha = if (dark) 0.11f else 0.16f)
        else -> Color.White.copy(alpha = if (dark) 0.045f else 0.03f)
    }
    val haze = LocalHazeState.current
    val style = remember(g, tint) {
        HazeBlurStyle {
            blurRadius(26.dp)
            noiseFactor(0.04f)
            backgroundColor(g.bgTop)
            colorEffects(listOf(HazeColorEffect.tint(tint)))
            fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = (tint.alpha + 0.20f).coerceAtMost(0.9f))))
        }
    }
    val liveHaze = if (!LocalFlatGlass.current && blurSupported && BlurPolicy.enabled) haze else null
    val base = if (liveHaze != null) this.clip(CircleShape).hazeBlur(HazeInput.Sources(liveHaze), style)
    // flat / no-blur phones: translucent vertical gradient only (no opaque white box)
    else this.clip(CircleShape).background(Brush.verticalGradient(listOf(tint, tint.copy(alpha = tint.alpha * 0.75f))))
    val brush = remember(dark, selected, red) { ColorosGlassShader.brushOrNull(dark, selected, red) }
    return if (brush != null) base.background(brush, CircleShape)
    else base.liquidRim(CircleShape, dark = dark, strength = if (selected || pressed) 1f else 0.85f)
}
