package com.bikeplay.core.model

import kotlinx.serialization.Serializable

/**
 * Lightweight JSON protocol packets exchanged between Head Unit (Device A)
 * and Companion Phone (Device B) over BLE GATT or on-demand Wi-Fi Direct WebSocket/TCP.
 */
@Serializable
sealed interface BikePlayPacket {

    @Serializable
    data class HeartbeatTelemetry(
        val batteryPercent: Int,
        val isCharging: Boolean,
        val signalBars: Int,
        val deviceName: String
    ) : BikePlayPacket

    @Serializable
    data class RouteHandoff(
        val destinationName: String,
        val latitude: Double,
        val longitude: Double,
        val preferredMode: NavigationMode
    ) : BikePlayPacket

    @Serializable
    data class MediaSync(
        val title: String,
        val artist: String,
        val album: String,
        val sourceApp: String,
        val isPlaying: Boolean
    ) : BikePlayPacket

    @Serializable
    data class MediaCommand(
        val action: String // PLAY_PAUSE, NEXT, PREVIOUS
    ) : BikePlayPacket

    @Serializable
    data class IncomingCallAlert(
        val callerName: String,
        val phoneNumber: String,
        val status: CallStatus
    ) : BikePlayPacket

    @Serializable
    data class CallCommand(
        val action: String, // ANSWER, DECLINE, END, DIAL
        val phoneNumber: String = ""
    ) : BikePlayPacket

    @Serializable
    data class IncomingMessageAlert(
        val id: String,
        val sender: String,
        val appName: String,
        val body: String,
        val timestampLabel: String
    ) : BikePlayPacket

    @Serializable
    data class QuickReplyCommand(
        val notificationId: String,
        val replyText: String
    ) : BikePlayPacket

    @Serializable
    data class WifiDirectUpgradeRequest(
        val reason: String
    ) : BikePlayPacket

    @Serializable
    data class ContactsSync(
        val contacts: List<ContactEntry>
    ) : BikePlayPacket
}
