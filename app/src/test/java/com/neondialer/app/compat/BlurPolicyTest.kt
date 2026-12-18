package com.neondialer.app.compat

import com.neondialer.app.data.GlassBlur
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurPolicyTest {
    @Test fun vivoAndIqooDrawNoLiveBlur() {
        assertFalse(BlurPolicy.backdropBlur(34, "vivo", "vivo"))
        assertFalse(BlurPolicy.backdropBlur(34, "VIVO", "iQOO"))
        assertFalse(BlurPolicy.backdropBlur(33, " vivo ", null))
    }

    @Test fun otherPhonesKeepBlurOn12Plus() {
        assertTrue(BlurPolicy.backdropBlur(34, "samsung", "samsung"))
        assertTrue(BlurPolicy.backdropBlur(31, "Xiaomi", "Redmi"))
        assertTrue(BlurPolicy.backdropBlur(35, "realme", "realme"))
        assertTrue(BlurPolicy.backdropBlur(31, "HUAWEI", "HUAWEI"))
    }

    @Test fun noBlurBelowAndroid12() {
        assertFalse(BlurPolicy.backdropBlur(30, "samsung", "samsung"))
        assertFalse(BlurPolicy.backdropBlur(24, null, null))
    }

    @Test fun realmeGtNeo2DrawsNoLiveBlur() {
        assertFalse(BlurPolicy.backdropBlur(33, "realme", "realme", "RMX3370"))
        assertFalse(BlurPolicy.backdropBlur(34, "realme", "realme", " rmx3370 "))
        // region-suffixed firmware model ids
        assertFalse(BlurPolicy.backdropBlur(33, "realme", "realme", "RMX3370EEA"))
        // matched by model even if the firmware reports OPPO as the manufacturer
        assertFalse(BlurPolicy.backdropBlur(33, "OPPO", "realme", "RMX3370"))
    }

    @Test fun otherRealmeModelsKeepBlur() {
        assertTrue(BlurPolicy.backdropBlur(33, "realme", "realme", "RMX3357")) // GT Neo2T (different SoC)
        assertTrue(BlurPolicy.backdropBlur(34, "realme", "realme", "RMX3311")) // GT 2
        assertTrue(BlurPolicy.backdropBlur(35, "realme", "realme", "RMX3706")) // GT Neo5
        assertTrue(BlurPolicy.backdropBlur(34, "realme", "realme", "RMX337")) // shorter id: no match
        assertTrue(BlurPolicy.backdropBlur(34, "realme", "realme", null))
        assertTrue(BlurPolicy.backdropBlur(34, "realme", "realme", ""))
    }

    @Test fun hasArtifactsWithoutModelKeepsOldSignature() {
        assertTrue(BlurPolicy.hasBlurArtifacts("vivo", "vivo"))
        assertFalse(BlurPolicy.hasBlurArtifacts("realme", "realme"))
        assertTrue(BlurPolicy.hasBlurArtifacts("realme", "realme", "RMX3370"))
    }

    @Test fun settingAutoFollowsThePhone() {
        assertTrue(BlurPolicy.effective(deviceAllows = true, mode = GlassBlur.AUTO))
        assertFalse(BlurPolicy.effective(deviceAllows = false, mode = GlassBlur.AUTO))
    }

    @Test fun settingOffForcesNoBlur() {
        assertFalse(BlurPolicy.effective(deviceAllows = true, mode = GlassBlur.OFF))
        assertFalse(BlurPolicy.effective(deviceAllows = false, mode = GlassBlur.OFF))
    }

    @Test fun defaultSettingIsAuto() {
        assertEquals(GlassBlur.AUTO, com.neondialer.app.data.SettingsState().glassBlur)
    }
}
