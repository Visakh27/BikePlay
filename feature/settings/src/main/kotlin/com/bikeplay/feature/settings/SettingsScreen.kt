package com.bikeplay.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bikeplay.core.model.CockpitSettings
import com.bikeplay.core.model.ConnectionState
import com.bikeplay.core.model.ConnectionTransport
import com.bikeplay.core.model.PowerMode
import com.bikeplay.core.ui.theme.BikePlayColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: CockpitSettings,
    connectionState: ConnectionState,
    onPowerModeChange: (PowerMode) -> Unit,
    onGloveModeToggle: (Boolean) -> Unit,
    onOledBlackToggle: (Boolean) -> Unit,
    onDockSideToggle: (Boolean) -> Unit,
    onConnectDemoCompanion: () -> Unit,
    onRequestWifiDirectBoost: () -> Unit,
    onSleepWifiDirect: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BikePlayColors.OledBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Cockpit, Connectivity & Power Settings", style = MaterialTheme.typography.titleLarge)

        // Long-Journey Battery Optimization Section
        Surface(shape = RoundedCornerShape(18.dp), color = BikePlayColors.SurfaceDark, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Long-Journey Battery Efficiency", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PowerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.powerMode == mode,
                            onClick = { onPowerModeChange(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
                Text(settings.powerMode.description, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Bluetooth + On-Demand Wi-Fi Direct Pairing
        Surface(shape = RoundedCornerShape(18.dp), color = BikePlayColors.SurfaceDark, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Phone Link: ${connectionState.companionDeviceName}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Transport: ${connectionState.transport.label} | Head Unit Temp: ${connectionState.telemetry.headUnitTempCelsius}°C",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (connectionState.transport == ConnectionTransport.DISCONNECTED) {
                        Button(
                            onClick = onConnectDemoCompanion,
                            colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.CarBlue)
                        ) {
                            Text("Pair / Connect Android Phone")
                        }
                    } else {
                        Button(
                            onClick = if (connectionState.wifiDirectOnDemandActive) onSleepWifiDirect else onRequestWifiDirectBoost,
                            colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.MotorcycleOrange)
                        ) {
                            Text(if (connectionState.wifiDirectOnDemandActive) "Sleep Wi-Fi Direct (Save Battery)" else "Boost via Wi-Fi Direct")
                        }
                        OutlinedButton(onClick = onDisconnect) {
                            Text("Disconnect")
                        }
                    }
                }
            }
        }

        // Cockpit Ergonomics
        Surface(shape = RoundedCornerShape(18.dp), color = BikePlayColors.SurfaceDark, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingToggleRow("Glove Mode (64dp touch targets)", settings.gloveModeEnabled, onGloveModeToggle)
                SettingToggleRow("OLED True-Black Battery Theme", settings.oledTrueBlackEnabled, onOledBlackToggle)
                SettingToggleRow("Dock on Right Side (RHD)", settings.dockOnRightSide, onDockSideToggle)
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
