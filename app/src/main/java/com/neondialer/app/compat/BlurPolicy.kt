package com.neondialer.app.compat

import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.neondialer.app.data.GlassBlur
import dev.chrisbanes.haze.hazeSource
import java.util.Locale

/**
 * 1.3.1: where the live backdrop blur (Haze / RenderEffect) is drawn. Some GPU drivers draw a thin
 * full-width line through blurred glass bars (reported on a vivo T1 4G, Funtouch OS 14 / Android 14).
 * There the glass keeps its tint and rim, drawn without the RenderEffect (the same look as the
 * Android 10-11 fallback), so nothing can streak.
 *
 * 1.3.5: the same artifacts on the Realme GT Neo 2 (RMX3370, Snapdragon 870 / Adreno 650): matched
 * by model only, so other realme phones keep the blur. Plus the user setting Settings › Display ›
 * *Glass blur* (Auto / Off): Off forces the no-blur path on any phone.
 */
object BlurPolicy {
    private val ARTIFACT_BRANDS = setOf("vivo", "iqoo")

    /**
     * Build.MODEL values (upper case) of single phones with the artifacts. Realme GT Neo 2 is RMX3370
     * in every market (China, India, Europe); some firmwares append a region suffix (e.g. "RMX3370EEA"),
     * so a model starting with one of these ids matches too.
     */
    private val ARTIFACT_MODELS = listOf("RMX3370")

    fun hasBlurArtifacts(manufacturer: String?, brand: String?, model: String? = null): Boolean {
        val m = manufacturer.orEmpty().trim().lowercase(Locale.ROOT)
        val b = brand.orEmpty().trim().lowercase(Locale.ROOT)
        if (m in ARTIFACT_BRANDS || b in ARTIFACT_BRANDS) return true
        val md = model.orEmpty().trim().uppercase(Locale.ROOT)
        return md.isNotEmpty() && ARTIFACT_MODELS.any { md.startsWith(it) }
    }

    fun backdropBlur(sdk: Int, manufacturer: String?, brand: String?, model: String? = null): Boolean =
        sdk >= 31 && !hasBlurArtifacts(manufacturer, brand, model)

    /** What the phone allows (the "Auto" policy). */
    fun effective(deviceAllows: Boolean, mode: GlassBlur): Boolean = when (mode) {
        GlassBlur.AUTO -> deviceAllows
        GlassBlur.OFF -> false
    }

    /** The phone's own answer, read once (Build fields do not change while the process runs). */
    val deviceAllows: Boolean by lazy { backdropBlur(Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.BRAND, Build.MODEL) }

    /**
     * The user's setting, mirrored from AppSettings. Snapshot state: every composable that read
     * [enabled] (glass modifiers, blur sources, the tab-bar lens) recomposes when it changes, so the
     * switch applies at once on the open screens, without restarting the activity.
     */
    var mode: GlassBlur by mutableStateOf(GlassBlur.AUTO)

    /**
     * True when the live backdrop blur is drawn (phone allows it and the setting is not Off).
     * 1.3.5: on phones without the blur the snapshot state is not read at all, so the many glass
     * modifiers there do not subscribe to it.
     */
    val enabled: Boolean get() = deviceAllows && effective(true, mode)
}

/**
 * 1.3.3: on phones without the live blur (vivo / iQOO) the pages are not recorded as blur backdrops
 * either, so no offscreen glass layer is drawn there at all.
 */
fun androidx.compose.ui.Modifier.glassSource(state: dev.chrisbanes.haze.HazeState, zIndex: Float = 0f): androidx.compose.ui.Modifier =
    if (BlurPolicy.enabled) this.then(androidx.compose.ui.Modifier.hazeSource(state, zIndex = zIndex)) else this
