package com.dvrviewer.app.domain.rtsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReconnectPolicyTest {

    @Test
    fun exponentialBackoffCapsAtMaxDelay() {
        val policy = ReconnectPolicy(
            initialDelayMs = 1_000L,
            maxDelayMs = 10_000L,
            multiplier = 2.0
        )

        assertEquals(1_000L, policy.nextDelayMs())
        assertEquals(2_000L, policy.nextDelayMs())
        assertEquals(4_000L, policy.nextDelayMs())
        assertEquals(8_000L, policy.nextDelayMs())
        assertEquals(10_000L, policy.nextDelayMs())
        assertEquals(10_000L, policy.nextDelayMs())
    }

    @Test
    fun resetRestoresInitialBackoff() {
        val policy = ReconnectPolicy(initialDelayMs = 1_000L, maxDelayMs = 30_000L)

        assertEquals(1_000L, policy.nextDelayMs())
        assertEquals(2_000L, policy.nextDelayMs())
        assertEquals(2, policy.currentAttempt)

        policy.reset()
        assertEquals(0, policy.currentAttempt)
        assertEquals(1_000L, policy.nextDelayMs())
    }

    @Test
    fun stopsAfterMaxAttempts() {
        val policy = ReconnectPolicy(
            initialDelayMs = 500L,
            maxDelayMs = 5_000L,
            maxAttempts = 3
        )

        assertEquals(500L, policy.nextDelayMs())
        assertEquals(1_000L, policy.nextDelayMs())
        assertEquals(2_000L, policy.nextDelayMs())
        assertNull(policy.nextDelayMs())
    }
}
