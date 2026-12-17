package com.bikeplay.feature.maps

import com.bikeplay.core.model.PowerMode

/**
 * Computes adaptive GPS polling intervals and MapLibre FPS targets
 * to maximize battery life on long car and motorcycle journeys.
 */
object AdaptiveNavigationPowerPolicy {

    data class NavigationPowerBudget(
        val gpsIntervalMs: Long,
        val mapMaxFps: Int,
        val shouldDimBetweenTurns: Boolean
    )

    fun computeBudget(
        powerMode: PowerMode,
        speedKmh: Int,
        distanceToNextTurnMeters: Int,
        isNavigating: Boolean
    ): NavigationPowerBudget {
        if (!isNavigating) {
            return NavigationPowerBudget(
                gpsIntervalMs = 10_000L,
                mapMaxFps = 15,
                shouldDimBetweenTurns = false
            )
        }
        val nearTurn = distanceToNextTurnMeters in 1..400
        return when (powerMode) {
            PowerMode.STANDARD -> NavigationPowerBudget(
                gpsIntervalMs = 1000L,
                mapMaxFps = 60,
                shouldDimBetweenTurns = false
            )
            PowerMode.ECO_LONG_JOURNEY -> NavigationPowerBudget(
                gpsIntervalMs = if (nearTurn) 1000L else if (speedKmh > 40) 3000L else 2000L,
                mapMaxFps = if (nearTurn) 45 else 30,
                shouldDimBetweenTurns = false
            )
            PowerMode.POCKET_AUDIO_ONLY -> NavigationPowerBudget(
                gpsIntervalMs = if (nearTurn) 1500L else 5000L,
                mapMaxFps = if (nearTurn) 30 else 15,
                shouldDimBetweenTurns = !nearTurn && speedKmh > 15
            )
        }
    }
}
