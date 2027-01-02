package com.neondialer.app.ui.incall

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect

/** The only place RuntimeShader is named (kept out of line in proguard-rules.pro). */
@RequiresApi(33)
internal object GlassRefractApi33 {
    @JvmStatic
    fun create(): Any = RuntimeShader(GlassRefract.SRC)

    @JvmStatic
    fun effect(handle: Any, cx: Float, cy: Float, radius: Float, level: Float, press: Float): androidx.compose.ui.graphics.RenderEffect {
        val shader = handle as RuntimeShader
        shader.setFloatUniform("uCenter", cx, cy)
        shader.setFloatUniform("uRadius", radius.coerceAtLeast(1f))
        shader.setFloatUniform("uLevel", level)
        shader.setFloatUniform("uPress", press)
        return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }

    /**
     * Compiled eagerly (inside the caller's runCatching) so a driver that refuses the preview script
     * falls back to the plain gradient instead of throwing during draw.
     */
    @JvmStatic
    fun previewBrush(level: Float, selected: Boolean): ShaderBrush {
        val sh = RuntimeShader(GlassRefract.PREVIEW_SRC)
        sh.setFloatUniform("uLevel", level)
        sh.setFloatUniform("uSelected", if (selected) 1f else 0f)
        return object : ShaderBrush() {
            override fun createShader(size: Size): Shader {
                sh.setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                return sh
            }
        }
    }
}
