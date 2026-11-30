package com.dvrviewer.app.domain.rtsp

import kotlin.math.min

class ReconnectPolicy(
    private val initialDelayMs: Long = 1_000L,
    private val maxDelayMs: Long = 30_000L,
    private val multiplier: Double = 2.0,
    private val maxAttempts: Int = Int.MAX_VALUE
) {
    private var attemptCount: Int = 0

    val currentAttempt: Int
        get() = attemptCount

    fun nextDelayMs(): Long? {
        if (attemptCount >= maxAttempts) return null
        val factor = Math.pow(multiplier, attemptCount.toDouble())
        val rawDelay = (initialDelayMs * factor).toLong()
        attemptCount += 1
        return min(rawDelay, maxDelayMs)
    }

    fun reset() {
        attemptCount = 0
    }
}
