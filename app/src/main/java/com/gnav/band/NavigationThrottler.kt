package com.gnav.band

/**
 * Decides whether a parsed Google Maps turn update should buzz the Huawei Band 10.
 *
 * Rules:
 * 1. Always alert when the maneuver/street changes.
 * 2. Within the same maneuver, only alert again when crossing into a closer distance bucket
 *    (default: <=500m, <=200m, <=50m) and after [minCooldownMs] has elapsed.
 */
class NavigationThrottler(
    private val thresholdsMeters: List<Int> = listOf(500, 200, 50),
    private val minCooldownMs: Long = 4_000L,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private var lastManeuverKey: String? = null
    private var lastBucket: Int = -1
    private var lastSentAtMs: Long = 0L

    enum class Decision {
        SEND_NEW_MANEUVER,
        SEND_DISTANCE_THRESHOLD,
        SKIP_DUPLICATE,
        SKIP_COOLDOWN
    }

    fun evaluate(turn: TurnInfo): Decision {
        val now = clockMs()
        val key = turn.maneuverKey()
        val bucket = bucketFor(turn.distanceMeters)

        if (key != lastManeuverKey) {
            lastManeuverKey = key
            lastBucket = bucket
            lastSentAtMs = now
            return Decision.SEND_NEW_MANEUVER
        }

        // Same maneuver: only re-alert when entering a closer bucket
        if (bucket > lastBucket && bucket > 0) {
            if (now - lastSentAtMs < minCooldownMs) {
                return Decision.SKIP_COOLDOWN
            }
            lastBucket = bucket
            lastSentAtMs = now
            return Decision.SEND_DISTANCE_THRESHOLD
        }

        return Decision.SKIP_DUPLICATE
    }

    fun reset() {
        lastManeuverKey = null
        lastBucket = -1
        lastSentAtMs = 0L
    }

    internal fun bucketFor(distanceMeters: Int?): Int {
        if (distanceMeters == null) return 0
        // thresholds sorted descending, e.g. [500, 200, 50]
        // >500 -> 0, <=500 -> 1, <=200 -> 2, <=50 -> 3
        var bucket = 0
        for (threshold in thresholdsMeters) {
            if (distanceMeters <= threshold) {
                bucket++
            }
        }
        return bucket
    }
}
