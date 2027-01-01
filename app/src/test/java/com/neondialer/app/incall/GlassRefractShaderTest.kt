package com.neondialer.app.incall

import android.graphics.RuntimeShader
import com.neondialer.app.ui.incall.GlassRefract
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Real-compiler check for the 1.6.0 AGSL refraction shaders, run on every CI test run.
 *
 * Robolectric's native graphics mode loads Skia (the same SkSL compiler Android uses for
 * RuntimeShader), so [RuntimeShader] here compiles the exact strings the app ships:
 *  - GlassRefract.SRC        Premium Glass (1.0) in-call keys, the Classic glass button (.34) and its End disc
 *  - GlassRefract.PREVIEW_SRC the Settings preview tiles
 * A malformed shader, or a uniform name the Kotlin host sets that the shader does not declare
 * (which aborts the process in native code on a device), fails these tests.
 *
 * Pixels are not rendered: Android's software Canvas refuses RuntimeShader ("Software rendering
 * doesn't support RuntimeShader") and Robolectric has no GPU, so the on-device agsl_run.py pass
 * still has to happen on a real Android 13+ phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class GlassRefractShaderTest {

    @Test
    fun refractionShader_compilesAndAcceptsEveryHostUniform() {
        for (level in floatArrayOf(GlassRefract.SUBTLE, GlassRefract.IOS27, GlassRefract.STRONG)) {
            val handle = GlassRefract.createOrNull()
            assertNotNull("RuntimeShader(GlassRefract.SRC) compiled", handle)
            // effectOrNull sets exactly the four uniforms the graphicsLayer host writes (uCenter,
            // uRadius, uLevel, uPress) and binds the "content" layer input. Any name Skia does not
            // know throws IllegalArgumentException instead of being swallowed.
            assertNotNull(
                "effect at level $level",
                GlassRefract.effectOrNull(handle!!, 88f, 63f, 63f, level, 1f),
            )
            assertNotNull(
                "effect at level $level, released",
                GlassRefract.effectOrNull(handle, 88f, 63f, 63f, level, 0f),
            )
        }
    }

    @Test
    fun previewShader_compilesAndAcceptsEveryHostUniform() {
        for ((level, selected) in listOf(GlassRefract.SUBTLE to false, GlassRefract.IOS27 to false, GlassRefract.IOS27 to true, GlassRefract.STRONG to true)) {
            assertNotNull("previewBrush level $level selected $selected", GlassRefract.previewBrushOrNull(level, selected))
        }
        // previewBrush sets uLevel / uSelected eagerly and uSize when the brush is asked for a
        // shader; all three must exist in PREVIEW_SRC.
        val sh = RuntimeShader(GlassRefract.PREVIEW_SRC)
        sh.setFloatUniform("uLevel", GlassRefract.SUBTLE)
        sh.setFloatUniform("uSelected", 0f)
        sh.setFloatUniform("uSize", 64f, 64f)
    }

    @Test
    fun runtimeShader_rejectsBrokenAgsL_soAPassMeansSomething() {
        val ex = assertThrows(IllegalArgumentException::class.java) {
            RuntimeShader("half4 main(float2 p) { discard; return half4(1.0); }")
        }
        assertTrue("compiler error is reported (${ex.message})", !ex.message.isNullOrBlank())
        // an unknown uniform name must be rejected, not silently ignored
        assertThrows(IllegalArgumentException::class.java) {
            RuntimeShader(GlassRefract.PREVIEW_SRC).setFloatUniform("uNope", 1f)
        }
    }
}
