package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GesturesTest {
    @Test fun resolveRules() {
        assertEquals(SwipeAction.CALL, GestureMapping.resolve(SwipeAction.CALL, RowKind.RECENT, hasNumber = true))
        assertEquals(SwipeAction.NONE, GestureMapping.resolve(SwipeAction.CALL, RowKind.RECENT, hasNumber = false))
        assertEquals(SwipeAction.SMS, GestureMapping.resolve(SwipeAction.SMS, RowKind.CONTACT, hasNumber = true))
        assertEquals(SwipeAction.NONE, GestureMapping.resolve(SwipeAction.BLOCK, RowKind.CONTACT, hasNumber = false))
        // deleting is only for call-log rows; a private-number log entry can still be deleted
        assertEquals(SwipeAction.DELETE, GestureMapping.resolve(SwipeAction.DELETE, RowKind.RECENT, hasNumber = false))
        assertEquals(SwipeAction.NONE, GestureMapping.resolve(SwipeAction.DELETE, RowKind.CONTACT, hasNumber = true))
        assertEquals(SwipeAction.NONE, GestureMapping.resolve(SwipeAction.NONE, RowKind.RECENT, hasNumber = true))
    }

    @Test fun directionsArePhysical() {
        assertEquals(SwipeDir.RIGHT, GestureMapping.direction(12f))
        assertEquals(SwipeDir.LEFT, GestureMapping.direction(-3f))
        assertNull(GestureMapping.direction(0f))
        assertEquals(SwipeAction.SMS, GestureMapping.actionFor(SwipeDir.LEFT, swipeLeft = SwipeAction.SMS, swipeRight = SwipeAction.CALL))
        assertEquals(SwipeAction.CALL, GestureMapping.actionFor(SwipeDir.RIGHT, swipeLeft = SwipeAction.SMS, swipeRight = SwipeAction.CALL))
    }

    @Test fun thresholdAndResistance() {
        assertTrue(GestureMapping.committed(140f, 400f))
        assertTrue(GestureMapping.committed(-140f, 400f))
        assertFalse(GestureMapping.committed(100f, 400f))
        assertFalse(GestureMapping.committed(100f, 0f))
        assertEquals(50f, GestureMapping.resist(50f, enabled = true))
        assertEquals(6f, GestureMapping.resist(50f, enabled = false), 0.001f)
    }

    @Test fun tapFallsBackToProfileWithoutNumber() {
        assertEquals(TapAction.CALL, GestureMapping.tap(TapAction.CALL, hasNumber = true))
        assertEquals(TapAction.PROFILE, GestureMapping.tap(TapAction.CALL, hasNumber = false))
        assertEquals(TapAction.PROFILE, GestureMapping.tap(TapAction.PROFILE, hasNumber = true))
    }

    @Test fun parsing() {
        assertEquals(SwipeAction.BLOCK, GestureMapping.parse("BLOCK", SwipeAction.NONE))
        assertEquals(SwipeAction.CALL, GestureMapping.parse("bogus", SwipeAction.CALL))
        assertEquals(SwipeAction.SMS, GestureMapping.parse(null, SwipeAction.SMS))
    }
}
