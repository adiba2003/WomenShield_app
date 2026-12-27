package com.womenshield.app.utils

/**
 * Detects 3 rapid presses of Volume Up or Volume Down within 1.5 seconds.
 */
class VolumePatternDetector(
    private val requiredPresses: Int = 3,
    private val windowMs: Long = 1500L,
    private val onPatternMatched: () -> Unit
) {
    private val timestamps = ArrayDeque<Long>()

    fun onVolumeKeyPressed() {
        val now = System.currentTimeMillis()
        while (timestamps.isNotEmpty() && now - timestamps.first() > windowMs) {
            timestamps.removeFirst()
        }
        timestamps.addLast(now)
        if (timestamps.size >= requiredPresses) {
            timestamps.clear()
            onPatternMatched()
        }
    }
}
