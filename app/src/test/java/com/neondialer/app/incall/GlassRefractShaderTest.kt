package com.neondialer.app.incall

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import com.neondialer.app.ui.incall.GlassRefract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * compile-agsl check for the 1.6.0 refraction shaders (GlassRefract.SRC for the in-call glass keys
 * on iOS 26 / Premium Glass, PREVIEW_SRC for the Settings preview tiles).
 *
 * Robolectric's native graphics mode runs Skia's real RuntimeShader compiler on the host, so a
 * shader that would throw on an Android 13+ phone fails here: a malformed AGSL string, a uniform
 * the host sets that the shader does not declare, or a type error.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class GlassRefractShaderTest {

    private val w = 128
    private val h = 92

    /** A striped opaque gradient that makes a displacement easy to see. */
    private fun background(): Shader = LinearGradient(
        0f, 0f, w.toFloat(), h.toFloat(),
        intArrayOf(0xFFFFB347.toInt(), 0xFF7FDBDA.toInt(), 0xFF222244.toInt()),
        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
    )

    private fun render(shader: Shader): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawPaint(Paint().apply { this.shader = shader })
        return bmp
    }

    @Test
    fun refractionShader_compilesAndKeepsTheOutsideUntouched() {
        val bg = render(background())
        val out = render(refraction(background(), GlassRefract.STRONG))

        // outside the lens radius the content passes straight through (r >= 1.0 early-out)
        for ((x, y) in listOf(1 to 1, w - 2 to 1, 1 to h - 2, w - 2 to h - 2)) {
            assertEquals("outside pixel ($x,$y)", bg.getPixel(x, y), out.getPixel(x, y))
        }
        // the pixel dead centre is not bent (r = 0 -> no displacement, no chroma, no ring)
        assertClose("centre", bg.getPixel(w / 2, h / 2), out.getPixel(w / 2, h / 2))
        // opaque content stays opaque everywhere inside the lens
        assertEquals(0xFF.toInt(), (out.getPixel(w / 2, h / 2) ushr 24) and 0xFF)
    }

    @Test
    fun refractionShader_bendsContentInsideTheLens() {
        val bg = render(background())
        val out = render(refraction(background(), GlassRefract.STRONG))

        var changed = 0
        var checked = 0
        for (y in 0 until h step 2) for (x in 0 until w step 2) {
            val dx = x + 0.5f - w / 2f
            val dy = y + 0.5f - h / 2f
            val rr = kotlin.math.sqrt(dx * dx + dy * dy) / (h / 2f)
            if (rr > 0.92f) continue // outermost seam keeps the original content
            checked++
            if (bg.getPixel(x, y) != out.getPixel(x, y)) changed++
        }
        assertTrue("lens bends content ($changed of $checked px changed)", changed > checked / 4)
    }

    @Test
    fun refractionShader_causticSitsOnTheLitSide() {
        // constant content: any change is the caustic itself, not a displaced sample
        val flat = LinearGradient(0f, 0f, 1f, 1f, 0xFF404040.toInt(), 0xFF404040.toInt(), Shader.TileMode.CLAMP)
        val out = render(refraction(flat, GlassRefract.STRONG))
        var lit = 0.0
        var litN = 0
        var dark = 0.0
        var darkN = 0
        for (y in 0 until h) for (x in 0 until w) {
            val dx = x + 0.5f - w / 2f
            val dy = y + 0.5f - h / 2f
            val rr = kotlin.math.sqrt(dx * dx + dy * dy) / (h / 2f)
            if (rr !in 0.62f..0.90f) continue
            val l = lum(out.getPixel(x, y))
            // the shader puts the key light in the upper-left, the bounce in the lower-right
            if (dx + dy < 0f) { lit += l; litN++ } else { dark += l; darkN++ }
        }
        assertTrue("sampled pixels ($litN/$darkN)", litN > 100 && darkN > 100)
        assertTrue("caustic lifts the lit rim (${lit / litN} vs ${dark / darkN})", lit / litN > dark / darkN + 4.0)
    }

    private fun refraction(content: Shader, level: Float): RuntimeShader {
        val sh = RuntimeShader(GlassRefract.SRC) // throws on any AGSL compile error
        sh.setFloatUniform("uCenter", w / 2f, h / 2f)
        sh.setFloatUniform("uRadius", h / 2f)
        sh.setFloatUniform("uLevel", level)
        sh.setFloatUniform("uPress", 0f)
        sh.setInputShader("content", content)
        return sh
    }

    @Test
    fun previewShader_drawsDisc_brighterWhenSelected() {
        val off = preview(GlassRefract.SUBTLE, selected = false)
        val on = preview(GlassRefract.STRONG, selected = true)
        val size = 64
        // corners are outside the disc radius: fully transparent
        assertEquals(0, (off.getPixel(0, 0) ushr 24) and 0xFF)
        assertEquals(0, (on.getPixel(0, 0) ushr 24) and 0xFF)
        val aOff = (off.getPixel(size / 2, size / 2) ushr 24) and 0xFF
        val aOn = (on.getPixel(size / 2, size / 2) ushr 24) and 0xFF
        assertTrue("unselected tile is translucent glass (alpha $aOff)", aOff in 30..120)
        assertTrue("selected tile is clearly stronger (alpha $aOn)", aOn > aOff + 60)
    }

    private fun preview(level: Float, selected: Boolean): Bitmap {
        val size = 64
        val sh = RuntimeShader(GlassRefract.PREVIEW_SRC)
        sh.setFloatUniform("uSize", size.toFloat(), size.toFloat())
        sh.setFloatUniform("uLevel", level)
        sh.setFloatUniform("uSelected", if (selected) 1f else 0f)
        return render(sh, size)
    }

    private fun render(shader: Shader, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawPaint(Paint().apply { this.shader = shader })
        return bmp
    }

    private fun assertClose(what: String, expected: Int, actual: Int) {
        for (shift in intArrayOf(0, 8, 16, 24)) {
            val a = (expected ushr shift) and 0xFF
            val b = (actual ushr shift) and 0xFF
            assertTrue("$what channel@$shift: $a vs $b", kotlin.math.abs(a - b) <= 2)
        }
    }

    private fun lum(px: Int): Double =
        0.2126 * ((px shr 16) and 0xFF) + 0.7152 * ((px shr 8) and 0xFF) + 0.0722 * (px and 0xFF)
}
