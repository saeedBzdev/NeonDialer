package com.neondialer.app.logic

/** What a swipe on a list row does. */
enum class SwipeAction { NONE, CALL, SMS, DELETE, BLOCK }

/** What a tap on a list row does. */
enum class TapAction { CALL, PROFILE }

/** The kind of list row being swiped (deleting only makes sense for call-log rows). */
enum class RowKind { RECENT, CONTACT }

/** A physical swipe direction (independent of the layout direction). */
enum class SwipeDir { LEFT, RIGHT }

/** Effective action of a gesture on a row, plus the pure rules behind it (unit-tested). */
object GestureMapping {

    /**
     * Resolves the configured action for a row. Rows without a dialable number cannot call,
     * text or be blocked; contacts are never deleted by a swipe (too destructive), so DELETE on a
     * contact row is disabled.
     */
    fun resolve(action: SwipeAction, kind: RowKind, hasNumber: Boolean): SwipeAction = when (action) {
        SwipeAction.NONE -> SwipeAction.NONE
        SwipeAction.CALL, SwipeAction.SMS, SwipeAction.BLOCK -> if (hasNumber) action else SwipeAction.NONE
        SwipeAction.DELETE -> if (kind == RowKind.RECENT) SwipeAction.DELETE else SwipeAction.NONE
    }

    /** Physical direction of a horizontal drag of [dx] pixels (positive = finger moved right). */
    fun direction(dx: Float): SwipeDir? = when {
        dx > 0f -> SwipeDir.RIGHT
        dx < 0f -> SwipeDir.LEFT
        else -> null
    }

    /** The action configured for a drag direction. */
    fun actionFor(dir: SwipeDir, swipeLeft: SwipeAction, swipeRight: SwipeAction): SwipeAction =
        if (dir == SwipeDir.LEFT) swipeLeft else swipeRight

    /** True when a drag of [dx] px on a row [width] px wide has crossed the commit threshold. */
    fun committed(dx: Float, width: Float, threshold: Float = 0.33f): Boolean =
        width > 0f && kotlin.math.abs(dx) >= width * threshold

    /** Rubber-band resistance applied to drags towards a side that has no action. */
    fun resist(dx: Float, enabled: Boolean): Float = if (enabled) dx else dx * 0.12f

    /** The tap action, falling back to the profile when the row has no number to call. */
    fun tap(action: TapAction, hasNumber: Boolean): TapAction =
        if (action == TapAction.CALL && !hasNumber) TapAction.PROFILE else action

    /** Parses a stored action name, defaulting to [default] for unknown/old values. */
    fun parse(name: String?, default: SwipeAction): SwipeAction =
        SwipeAction.entries.firstOrNull { it.name == name } ?: default
}
