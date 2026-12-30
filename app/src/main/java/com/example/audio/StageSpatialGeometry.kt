package com.example.audio

import kotlin.math.cos
import kotlin.math.sin

data class StageVec3(val x: Float, val y: Float, val z: Float)

object StageSpatialGeometry {
    /**
     * Fixed 4-column x 3-row coordinates for all 12 microphone seats.
     * Used for spatial audio left-to-right panning while the UI grid stays locked flat in 2D.
     */
    fun seatWorldPosition(seatIndex: Int): StageVec3 {
        val clamped = seatIndex.coerceIn(0, 11)
        val row = clamped / 4 // 0..2
        val col = clamped % 4 // 0..3
        val x = (col - 1.5f) * 1.15f
        val y = (row - 1f) * 0.72f
        val z = row * 0.15f
        return StageVec3(x, y, z)
    }
}
