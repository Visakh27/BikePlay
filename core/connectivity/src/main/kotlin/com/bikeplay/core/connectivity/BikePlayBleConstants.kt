package com.bikeplay.core.connectivity

import java.util.UUID

object BikePlayBleConstants {
    val SERVICE_UUID: UUID = UUID.fromString("0000B1CE-0000-1000-8000-00805F9B34FB")
    val PACKET_CHAR_UUID: UUID = UUID.fromString("0000B1CF-0000-1000-8000-00805F9B34FB")
    const val WIFI_P2P_PORT = 8988
    const val WIFI_IDLE_TIMEOUT_MS = 90_000L
}
