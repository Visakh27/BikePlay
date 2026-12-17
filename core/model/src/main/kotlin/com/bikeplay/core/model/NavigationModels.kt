package com.bikeplay.core.model

import kotlinx.serialization.Serializable

/**
 * Primary vehicle navigation mode supported by BikePlay.
 */
@Serializable
enum class NavigationMode(val displayName: String) {
    CAR("Car"),
    MOTORCYCLE("Motorcycle")
}

/**
 * Map & routing provider selection.
 * Open-source MapLibre + OSRM/Valhalla is primary; Google Maps is backup.
 */
@Serializable
enum class MapEngineProvider(val displayName: String) {
    MAPLIBRE_OSRM("Open-Source (MapLibre + OSRM)"),
    GOOGLE_MAPS_BACKUP("Google Maps (Backup)")
}

/**
 * Long-journey battery optimization profile.
 */
@Serializable
enum class PowerMode(
    val displayName: String,
    val description: String,
    val targetMapFps: Int,
    val gpsIntervalMs: Long,
    val dimBetweenTurns: Boolean
) {
    STANDARD(
        displayName = "Standard",
        description = "Full 60fps maps and 1Hz GPS for urban/short trips",
        targetMapFps = 60,
        gpsIntervalMs = 1000L,
        dimBetweenTurns = false
    ),
    ECO_LONG_JOURNEY(
        displayName = "Eco Long-Journey",
        description = "30fps map cap, adaptive GPS, OLED True-Black & BLE-first sync",
        targetMapFps = 30,
        gpsIntervalMs = 3000L,
        dimBetweenTurns = false
    ),
    POCKET_AUDIO_ONLY(
        displayName = "Turn-Wake / Audio Eco",
        description = "Dims screen between maneuvers; wakes 300m before turns",
        targetMapFps = 15,
        gpsIntervalMs = 5000L,
        dimBetweenTurns = true
    )
}

@Serializable
data class LatLngPoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0
)

@Serializable
data class RouteProfileOptions(
    val mode: NavigationMode = NavigationMode.MOTORCYCLE,
    val avoidHighways: Boolean = false,
    val avoidTolls: Boolean = false,
    val preferScenicTwisties: Boolean = true,
    val fuelAlertRangeKm: Int = 250
)

@Serializable
data class ManeuverStep(
    val instruction: String,
    val roadName: String,
    val distanceMeters: Int,
    val maneuverType: String = "STRAIGHT"
)

@Serializable
data class RouteSummary(
    val mode: NavigationMode,
    val provider: MapEngineProvider,
    val distanceKm: Double,
    val durationMinutes: Int,
    val elevationGainMeters: Int = 0,
    val polylinePoints: List<LatLngPoint> = emptyList(),
    val nextManeuver: ManeuverStep? = null,
    val estimatedFuelStops: Int = 0
)

@Serializable
data class NavigationState(
    val activeMode: NavigationMode = NavigationMode.MOTORCYCLE,
    val activeProvider: MapEngineProvider = MapEngineProvider.MAPLIBRE_OSRM,
    val destinationQuery: String = "",
    val destinationName: String = "",
    val isNavigating: Boolean = false,
    val currentSpeedKmh: Int = 0,
    val speedLimitKmh: Int = 60,
    val carRoute: RouteSummary? = null,
    val motorcycleRoute: RouteSummary? = null,
    val gpsAccuracyMeters: Float = 5f,
    val isScreenDimmedForEco: Boolean = false
)
