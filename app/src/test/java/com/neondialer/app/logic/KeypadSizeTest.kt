package com.neondialer.app.logic

import androidx.compose.ui.unit.dp
import com.neondialer.app.ui.main.keypadKeySize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeypadSizeTest {
    @Test fun scalesWithinRoom() {
        assertEquals(74f * 0.8f, keypadKeySize(74.dp, 0.8f, 393.dp, 700.dp, false).value, 0.01f)
        assertEquals(74f, keypadKeySize(74.dp, 1f, 393.dp, 700.dp, false).value, 0.01f)
    }

    @Test fun largeIsClampedToFit() {
        val k = keypadKeySize(74.dp, 1.3f, 393.dp, 650.dp, false)
        assertTrue(k.value < 74f * 1.3f)
        // 5 rows (+6 dp each) + 4 gaps + 184 dp for the number / links / one suggestion must fit
        assertTrue((k.value + 6f) * 5 + 4 * 15 + 184 <= 650f + 0.01f)
        // 3 columns + 2 gaps + padding fit the width
        assertTrue((k.value + 6f) * 3 + 2 * 28 + 32 <= 393f + 0.01f)
    }

    @Test fun outOfRangeScaleIsCoerced() {
        assertEquals(74f * 1.3f, keypadKeySize(74.dp, 9f, 1000.dp, 2000.dp, false).value, 0.01f)
        assertEquals(74f * 0.8f, keypadKeySize(74.dp, 0.1f, 1000.dp, 2000.dp, false).value, 0.01f)
    }
}
