package com.bikeplay.core.connectivity

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.os.ParcelUuid
import com.bikeplay.core.model.BikePlayPacket
import com.bikeplay.core.model.ConnectionState
import com.bikeplay.core.model.ConnectionTransport
import com.bikeplay.core.model.DeviceBatteryTelemetry
import com.bikeplay.core.model.NavigationMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Central connectivity coordinator for BikePlay Head Unit.
 * Uses BLE GATT as the always-on low-power control channel and activates
 * Wi-Fi Direct only on demand for route handoffs or media sync.
 */
class ConnectivityRepository(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val wifiDirect = WifiDirectTransportManager(context, scope)

    private val _connectionState = MutableStateFlow(
        ConnectionState(
            transport = ConnectionTransport.DISCONNECTED,
            telemetry = readLocalTelemetry()
        )
    )
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<BikePlayPacket>(extraBufferCapacity = 32)
    val incomingPackets: SharedFlow<BikePlayPacket> = _incomingPackets.asSharedFlow()

    private var gattServer: BluetoothGattServer? = null
    private var connectedDevice: BluetoothDevice? = null

    init {
        scope.launch {
            wifiDirect.incomingPackets.collect { packet ->
                handlePacket(packet)
            }
        }
        scope.launch {
            wifiDirect.isWifiDirectActive.collect { active ->
                _connectionState.update { state ->
                    val transport = when {
                        active -> ConnectionTransport.WIFI_DIRECT_ACTIVE
                        connectedDevice != null -> ConnectionTransport.BT_CLASSIC_AND_BLE
                        else -> state.transport
                    }
                    state.copy(
                        transport = transport,
                        wifiDirectOnDemandActive = active
                    )
                }
            }
        }
        scope.launch {
            while (true) {
                val local = BatteryPowerMonitor.readSnapshot(context)
                _connectionState.update { state ->
                    state.copy(
                        telemetry = state.telemetry.copy(
                            headUnitPercent = local.percent,
                            headUnitCharging = local.isCharging,
                            headUnitTempCelsius = local.temperatureCelsius
                        )
                    )
                }
                delay(15_000L)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startHeadUnitBleAdvertising() {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        runCatching {
            gattServer = bluetoothManager?.openGattServer(context, gattCallback)
            val service = BluetoothGattService(
                BikePlayBleConstants.SERVICE_UUID,
                BluetoothGattService.SERVICE_TYPE_PRIMARY
            )
            val packetChar = BluetoothGattCharacteristic(
                BikePlayBleConstants.PACKET_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE or
                    BluetoothGattCharacteristic.PROPERTY_NOTIFY or
                    BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_WRITE or
                    BluetoothGattCharacteristic.PERMISSION_READ
            )
            service.addCharacteristic(packetChar)
            gattServer?.addService(service)

            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
                .setConnectable(true)
                .build()

            val data = AdvertiseData.Builder()
                .setIncludeDeviceName(true)
                .addServiceUuid(ParcelUuid(BikePlayBleConstants.SERVICE_UUID))
                .build()

            adapter.bluetoothLeAdvertiser?.startAdvertising(settings, data, advertiseCallback)
        }
    }

    fun requestWifiDirectBoost(reason: String) {
        wifiDirect.startGroupOwnerServer()
        sendPacketOverBle(BikePlayPacket.WifiDirectUpgradeRequest(reason))
    }

    fun sleepWifiDirectToSaveBattery() {
        wifiDirect.sleepWifiDirect()
    }

    @SuppressLint("MissingPermission")
    fun sendPacketOverBle(packet: BikePlayPacket) {
        val device = connectedDevice ?: return
        val service = gattServer?.getService(BikePlayBleConstants.SERVICE_UUID) ?: return
        val char = service.getCharacteristic(BikePlayBleConstants.PACKET_CHAR_UUID) ?: return
        val payload = json.encodeToString(BikePlayPacket.serializer(), packet).toByteArray()
        runCatching {
            char.value = payload
            gattServer?.notifyCharacteristicChanged(device, char, false)
        }
    }

    /**
     * Simulates or pairs a companion Android device for local testing without two physical phones.
     */
    fun connectDemoCompanion(deviceName: String = "Pixel 9 Pro (Pocket)") {
        _connectionState.update {
            it.copy(
                transport = ConnectionTransport.BT_CLASSIC_AND_BLE,
                companionDeviceName = deviceName,
                companionAddress = "AA:BB:CC:11:22:33",
                telemetry = it.telemetry.copy(
                    companionPercent = 82,
                    companionCharging = false,
                    companionSignalBars = 4
                )
            )
        }
        scope.launch {
            _incomingPackets.emit(
                BikePlayPacket.MediaSync(
                    title = "Midnight Highway",
                    artist = "Synthwave Riders",
                    album = "Open Road",
                    sourceApp = "Spotify",
                    isPlaying = true
                )
            )
        }
    }

    fun simulateIncomingRouteHandoff(destination: String, mode: NavigationMode) {
        scope.launch {
            requestWifiDirectBoost("RouteHandoff")
            _incomingPackets.emit(
                BikePlayPacket.RouteHandoff(
                    destinationName = destination,
                    latitude = 12.9716,
                    longitude = 77.5946,
                    preferredMode = mode
                )
            )
        }
    }

    fun disconnect() {
        sleepWifiDirectToSaveBattery()
        connectedDevice = null
        _connectionState.update {
            it.copy(
                transport = ConnectionTransport.DISCONNECTED,
                companionDeviceName = "Not Connected",
                companionAddress = "",
                wifiDirectOnDemandActive = false
            )
        }
    }

    private suspend fun handlePacket(packet: BikePlayPacket) {
        if (packet is BikePlayPacket.HeartbeatTelemetry) {
            _connectionState.update { state ->
                state.copy(
                    companionDeviceName = packet.deviceName,
                    telemetry = state.telemetry.copy(
                        companionPercent = packet.batteryPercent,
                        companionCharging = packet.isCharging,
                        companionSignalBars = packet.signalBars
                    )
                )
            }
        }
        _incomingPackets.emit(packet)
    }

    private fun readLocalTelemetry(): DeviceBatteryTelemetry {
        val snap = BatteryPowerMonitor.readSnapshot(context)
        return DeviceBatteryTelemetry(
            headUnitPercent = snap.percent,
            headUnitCharging = snap.isCharging,
            headUnitTempCelsius = snap.temperatureCelsius
        )
    }

    private val advertiseCallback = object : AdvertiseCallback() {}

    private val gattCallback = object : BluetoothGattServerCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                connectedDevice = device
                _connectionState.update {
                    it.copy(
                        transport = ConnectionTransport.BT_CLASSIC_AND_BLE,
                        companionDeviceName = runCatching { device.name }.getOrNull() ?: "Android Phone",
                        companionAddress = device.address
                    )
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                connectedDevice = null
                _connectionState.update {
                    it.copy(transport = ConnectionTransport.DISCONNECTED)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
            }
            val text = value?.decodeToString() ?: return
            scope.launch {
                runCatching {
                    val packet = json.decodeFromString(BikePlayPacket.serializer(), text)
                    handlePacket(packet)
                }
            }
        }
    }
}
