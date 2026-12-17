package com.bikeplay.companion

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.ParcelUuid
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bikeplay.core.connectivity.BatteryPowerMonitor
import com.bikeplay.core.connectivity.BikePlayBleConstants
import com.bikeplay.core.model.BikePlayPacket
import com.bikeplay.core.model.NavigationMode
import com.bikeplay.core.ui.theme.BikePlayColors
import com.bikeplay.core.ui.theme.BikePlayTheme
import kotlinx.serialization.json.Json

class CompanionActivity : ComponentActivity() {

    private val json = Json { ignoreUnknownKeys = true }
    private var activeGatt: BluetoothGatt? = null
    private var packetChar: BluetoothGattCharacteristic? = null
    private var statusMessage by mutableStateOf("Idle (BLE Low-Power Ready)")

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions requested */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestCompanionPermissions()

        setContent {
            var destination by remember { mutableStateOf("") }
            var selectedMode by remember { mutableStateOf(NavigationMode.MOTORCYCLE) }
            val battery = remember { BatteryPowerMonitor.readSnapshot(this) }

            BikePlayTheme(gloveMode = false, oledTrueBlack = true) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BikePlayColors.OledBlack)
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("BikePlay Companion (Pocket Phone)", style = MaterialTheme.typography.headlineMedium)

                    Surface(shape = RoundedCornerShape(18.dp), color = BikePlayColors.SurfaceDark, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Link Status: $statusMessage", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Battery: ${battery.percent}% | BLE-First Mode (No continuous screen mirroring)",
                                style = MaterialTheme.typography.labelMedium,
                                color = BikePlayColors.EcoGreen
                            )
                            Button(
                                onClick = { scanAndConnectHeadUnit() },
                                colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.CarBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Scan & Connect to BikePlay Head Unit")
                            }
                        }
                    }

                    Surface(shape = RoundedCornerShape(18.dp), color = BikePlayColors.SurfaceDark, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Send Route to Head Unit", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = destination,
                                onValueChange = { destination = it },
                                label = { Text("Destination") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NavigationMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = selectedMode == mode,
                                        onClick = { selectedMode = mode },
                                        label = { Text(mode.displayName) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    sendPacket(
                                        BikePlayPacket.RouteHandoff(
                                            destinationName = destination,
                                            latitude = 13.3702,
                                            longitude = 77.6835,
                                            preferredMode = selectedMode
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.MotorcycleOrange),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Send ${selectedMode.displayName} Route Handoff")
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun scanAndConnectHeadUnit() {
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = manager?.adapter
        val scanner = adapter?.bluetoothLeScanner ?: run {
            statusMessage = "Bluetooth unavailable"
            return
        }
        statusMessage = "Scanning for BikePlay Head Unit..."
        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BikePlayBleConstants.SERVICE_UUID))
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .build()
        scanner.startScan(listOf(filter), settings, object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                scanner.stopScan(this)
                statusMessage = "Connecting to ${result.device.name ?: result.device.address}..."
                activeGatt = result.device.connectGatt(this@CompanionActivity, false, gattCallback)
            }
        })
    }

    @SuppressLint("MissingPermission")
    private fun sendPacket(packet: BikePlayPacket) {
        val char = packetChar ?: run {
            statusMessage = "Not paired to Head Unit yet"
            return
        }
        char.value = json.encodeToString(BikePlayPacket.serializer(), packet).toByteArray()
        activeGatt?.writeCharacteristic(char)
        statusMessage = "Sent packet to Head Unit"
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                statusMessage = "Connected (BLE Low-Power)"
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                statusMessage = "Disconnected"
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            packetChar = gatt.getService(BikePlayBleConstants.SERVICE_UUID)
                ?.getCharacteristic(BikePlayBleConstants.PACKET_CHAR_UUID)
            val snap = BatteryPowerMonitor.readSnapshot(this@CompanionActivity)
            sendPacket(
                BikePlayPacket.HeartbeatTelemetry(
                    batteryPercent = snap.percent,
                    isCharging = snap.isCharging,
                    signalBars = 4,
                    deviceName = Build.MODEL ?: "Android Phone"
                )
            )
        }
    }

    private fun requestCompanionPermissions() {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }
}
