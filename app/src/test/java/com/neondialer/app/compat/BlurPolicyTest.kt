package com.neondialer.app.compat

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
}
