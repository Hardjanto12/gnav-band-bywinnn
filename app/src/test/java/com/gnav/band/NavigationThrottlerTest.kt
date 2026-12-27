package com.gnav.band

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationThrottlerTest {

    @Test
    fun sendsOnNewManeuverAndDistanceBucketsOnly() {
        var now = 10_000L
        val throttler = NavigationThrottler(clockMs = { now })

        val t1 = TurnInfo("→", "RIGHT", "800 m", 800, "Turn right onto Main St", null)
        assertEquals(NavigationThrottler.Decision.SEND_NEW_MANEUVER, throttler.evaluate(t1))

        // Still > 500m -> skip
        now += 5_000L
        val t2 = TurnInfo("→", "RIGHT", "650 m", 650, "Turn right onto Main St", null)
        assertEquals(NavigationThrottler.Decision.SKIP_DUPLICATE, throttler.evaluate(t2))

        // Crosses <= 500m -> send
        now += 5_000L
        val t3 = TurnInfo("→", "RIGHT", "480 m", 480, "Turn right onto Main St", null)
        assertEquals(NavigationThrottler.Decision.SEND_DISTANCE_THRESHOLD, throttler.evaluate(t3))

        // Still in 201..500m -> skip
        now += 1_000L
        val t4 = TurnInfo("→", "RIGHT", "350 m", 350, "Turn right onto Main St", null)
        assertEquals(NavigationThrottler.Decision.SKIP_DUPLICATE, throttler.evaluate(t4))

        // Crosses <= 200m within cooldown (only 2s since t3) -> skip cooldown
        now += 1_000L
        val t5 = TurnInfo("→", "RIGHT", "180 m", 180, "Turn right onto Main St", null)
        assertEquals(NavigationThrottler.Decision.SKIP_COOLDOWN, throttler.evaluate(t5))

        // After cooldown -> send
        now += 5_000L
        assertEquals(NavigationThrottler.Decision.SEND_DISTANCE_THRESHOLD, throttler.evaluate(t5))

        // New maneuver -> send immediately even without waiting
        now += 500L
        val t6 = TurnInfo("←", "LEFT", "300 m", 300, "Turn left onto Second Ave", null)
        assertEquals(NavigationThrottler.Decision.SEND_NEW_MANEUVER, throttler.evaluate(t6))
    }
}
