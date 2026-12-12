package app.bookflow.reader.controller

import kotlin.math.abs
import kotlin.math.min

enum class PullDirection {
    PREV,
    NEXT
}

data class PullStateUpdate(
    val direction: PullDirection? = null,
    val distance: Float = 0f,
    val progress: Float = 0f, // 0..1
    val anchorY: Float? = null
) {
    val isReady: Boolean
        get() = direction != null && progress >= 1f
}

/**
 * 1:1 Kotlin port of BookFlow v1.6.0 `computeVerticalPull`.
 * Computes anchored vertical overscroll distance & normalized progress (0..1).
 * Tracks finger 1:1 as user pulls past boundary AND unfills cleanly when easing back.
 */
object VerticalPullPhysics {

    fun computeVerticalPull(
        atTop: Boolean,
        atBottom: Boolean,
        currentY: Float,
        anchorY: Float?,
        currentDirection: PullDirection?,
        threshold: Float,
        maxDistance: Float = 120f,
        resistance: Float = 0.65f
    ): PullStateUpdate {
        val safeThreshold = threshold.coerceAtLeast(1f)

        // Continue active pull until user eases completely back past anchorY
        if (currentDirection == PullDirection.PREV && anchorY != null) {
            val rawDelta = currentY - anchorY
            if (rawDelta <= 0f) {
                return PullStateUpdate(direction = null, distance = 0f, progress = 0f, anchorY = null)
            }
            val distance = min(maxDistance, rawDelta * resistance)
            return PullStateUpdate(
                direction = PullDirection.PREV,
                distance = distance,
                progress = min(1f, distance / safeThreshold),
                anchorY = anchorY
            )
        }

        if (currentDirection == PullDirection.NEXT && anchorY != null) {
            val rawDelta = anchorY - currentY
            if (rawDelta <= 0f) {
                return PullStateUpdate(direction = null, distance = 0f, progress = 0f, anchorY = null)
            }
            val distance = min(maxDistance, rawDelta * resistance)
            return PullStateUpdate(
                direction = PullDirection.NEXT,
                distance = distance,
                progress = min(1f, distance / safeThreshold),
                anchorY = anchorY
            )
        }

        // Not yet overscrolling: anchor when reaching boundary
        if (anchorY == null) {
            return if (atTop || atBottom) {
                PullStateUpdate(direction = null, distance = 0f, progress = 0f, anchorY = currentY)
            } else {
                PullStateUpdate(direction = null, distance = 0f, progress = 0f, anchorY = null)
            }
        }

        val dy = currentY - anchorY
        if (atBottom && dy < -6f) {
            val distance = min(maxDistance, abs(dy) * resistance)
            return PullStateUpdate(
                direction = PullDirection.NEXT,
                distance = distance,
                progress = min(1f, distance / safeThreshold),
                anchorY = anchorY
            )
        }

        if (atTop && dy > 6f) {
            val distance = min(maxDistance, dy * resistance)
            return PullStateUpdate(
                direction = PullDirection.PREV,
                distance = distance,
                progress = min(1f, distance / safeThreshold),
                anchorY = anchorY
            )
        }

        if (!atTop && !atBottom) {
            return PullStateUpdate(direction = null, distance = 0f, progress = 0f, anchorY = null)
        }

        return PullStateUpdate(direction = null, distance = 0f, progress = 0f, anchorY = anchorY)
    }
}
