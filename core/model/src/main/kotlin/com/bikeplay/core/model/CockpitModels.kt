package com.bikeplay.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ConnectionTransport(val label: String) {
    DISCONNECTED("Disconnected"),
    BLE_ONLY("BLE Low-Power"),
    BT_CLASSIC_AND_BLE("Bluetooth + BLE"),
    WIFI_DIRECT_ACTIVE("Bluetooth + Wi-Fi Direct")
}

@Serializable
data class DeviceBatteryTelemetry(
    val headUnitPercent: Int = 100,
    val headUnitCharging: Boolean = false,
    val headUnitTempCelsius: Float = 32.0f,
    val companionPercent: Int = 85,
    val companionCharging: Boolean = false,
    val companionSignalBars: Int = 4
)

@Serializable
data class ConnectionState(
    val transport: ConnectionTransport = ConnectionTransport.DISCONNECTED,
    val companionDeviceName: String = "Not Connected",
    val companionAddress: String = "",
    val wifiDirectGroupOwnerIp: String? = null,
    val wifiDirectOnDemandActive: Boolean = false,
    val autoReconnectEnabled: Boolean = true,
    val telemetry: DeviceBatteryTelemetry = DeviceBatteryTelemetry()
)

@Serializable
data class MediaState(
    val title: String = "No Media Playing",
    val artist: String = "Connect phone or tap Play",
    val album: String = "",
    val sourceApp: String = "Bluetooth Audio",
    val isPlaying: Boolean = false,
    val positionSeconds: Int = 0,
    val durationSeconds: Int = 0
)

@Serializable
enum class CallStatus {
    IDLE, RINGING, ACTIVE, DIALING
}

@Serializable
data class CallState(
    val status: CallStatus = CallStatus.IDLE,
    val contactName: String = "",
    val phoneNumber: String = "",
    val durationSeconds: Int = 0,
    val isMuted: Boolean = false,
    val audioRoute: String = "Helmet / Car BT"
)

@Serializable
data class ContactEntry(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val isFavorite: Boolean = false
)

@Serializable
data class MessageNotification(
    val id: String,
    val sender: String,
    val appName: String,
    val body: String,
    val timestampLabel: String,
    val isRead: Boolean = false
)

@Serializable
data class CockpitSettings(
    val defaultMode: NavigationMode = NavigationMode.MOTORCYCLE,
    val mapProvider: MapEngineProvider = MapEngineProvider.MAPLIBRE_OSRM,
    val powerMode: PowerMode = PowerMode.ECO_LONG_JOURNEY,
    val gloveModeEnabled: Boolean = true,
    val oledTrueBlackEnabled: Boolean = true,
    val dockOnRightSide: Boolean = false,
    val autoLaunchOnBluetooth: Boolean = true,
    val helmetIntercomDucking: Boolean = true,
    val routeOptions: RouteProfileOptions = RouteProfileOptions()
)

enum class CockpitDestination(val route: String, val label: String) {
    DASHBOARD("dashboard", "Home"),
    MAPS("maps", "Maps"),
    PHONE("phone", "Phone"),
    MEDIA("media", "Music"),
    MESSAGES("messages", "Messages"),
    SETTINGS("settings", "Settings")
}
