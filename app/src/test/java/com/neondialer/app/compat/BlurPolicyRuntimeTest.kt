package com.neondialer.app.compat

import com.neondialer.app.data.GlassBlur
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.3.5: the Glass blur setting switches BlurPolicy.enabled at runtime (no activity restart needed). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BlurPolicyRuntimeTest {
    @Test fun enabledFollowsTheSetting() {
        val before = BlurPolicy.mode
        try {
            BlurPolicy.mode = GlassBlur.OFF
            assertFalse(BlurPolicy.enabled)
            BlurPolicy.mode = GlassBlur.AUTO
            assertEquals(BlurPolicy.deviceAllows, BlurPolicy.enabled)
            BlurPolicy.mode = GlassBlur.OFF
            assertFalse(BlurPolicy.enabled)
        } finally {
            BlurPolicy.mode = before
        }
    }
}
