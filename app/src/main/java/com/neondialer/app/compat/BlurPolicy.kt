package com.neondialer.app.compat

import android.os.Build
import dev.chrisbanes.haze.hazeSource
import java.util.Locale

/**
 * 1.3.1: where the live backdrop blur (Haze / RenderEffect) is drawn. Some GPU drivers draw a thin
 * full-width line through blurred glass bars (reported on a vivo T1 4G, Funtouch OS 14 / Android 14).
 * There the glass keeps its tint and rim, drawn without the RenderEffect (the same look as the
 * Android 10-11 fallback), so nothing can streak.
 */
object BlurPolicy {
    private val ARTIFACT_BRANDS = setOf("vivo", "iqoo")

    fun hasBlurArtifacts(manufacturer: String?, brand: String?): Boolean {
        val m = manufacturer.orEmpty().trim().lowercase(Locale.ROOT)
        val b = brand.orEmpty().trim().lowercase(Locale.ROOT)
        return m in ARTIFACT_BRANDS || b in ARTIFACT_BRANDS
    }

    fun backdropBlur(sdk: Int, manufacturer: String?, brand: String?): Boolean =
        sdk >= 31 && !hasBlurArtifacts(manufacturer, brand)

    /** True when this phone draws the live backdrop blur. */
    val enabled: Boolean by lazy { backdropBlur(Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.BRAND) }
}

/**
 * 1.3.3: on phones without the live blur (vivo / iQOO) the pages are not recorded as blur backdrops
 * either, so no offscreen glass layer is drawn there at all.
 */
fun androidx.compose.ui.Modifier.glassSource(state: dev.chrisbanes.haze.HazeState, zIndex: Float = 0f): androidx.compose.ui.Modifier =
    if (BlurPolicy.enabled) this.then(androidx.compose.ui.Modifier.hazeSource(state, zIndex = zIndex)) else this
