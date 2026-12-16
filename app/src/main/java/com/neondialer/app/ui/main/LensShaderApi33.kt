package com.neondialer.app.ui.main

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.asComposeRenderEffect

/** The only place RuntimeShader is named. Kept out of line (proguard-rules.pro) so R8 cannot inline it. */
@RequiresApi(33)
internal object Api33 {
    @JvmStatic
    fun create(): Any = RuntimeShader(LensShader.SRC)

    @JvmStatic
    fun effect(handle: Any, lens: RoundRect, zoom: Float, chroma: Float, bend: Float): androidx.compose.ui.graphics.RenderEffect {
        val shader = handle as RuntimeShader
        shader.setFloatUniform("uCenter", lens.left + lens.width / 2f, lens.top + lens.height / 2f)
        shader.setFloatUniform("uHalf", lens.width / 2f, lens.height / 2f)
        shader.setFloatUniform("uRadius", lens.height / 2f)
        shader.setFloatUniform("uZoom", zoom)
        shader.setFloatUniform("uChroma", chroma)
        shader.setFloatUniform("uBend", bend)
        return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}
