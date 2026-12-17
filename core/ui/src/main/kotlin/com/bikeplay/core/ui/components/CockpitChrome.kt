package com.bikeplay.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bikeplay.core.model.CockpitDestination
import com.bikeplay.core.model.ConnectionState
import com.bikeplay.core.model.ConnectionTransport
import com.bikeplay.core.model.NavigationMode
import com.bikeplay.core.model.PowerMode
import com.bikeplay.core.ui.theme.BikePlayColors
import com.bikeplay.core.ui.theme.LocalCockpitDimensions
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CockpitDock(
    currentDestination: CockpitDestination,
    activeMode: NavigationMode,
    onNavigate: (CockpitDestination) -> Unit,
    onToggleMode: () -> Unit,
    onVoiceAssistantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dims = LocalCockpitDimensions.current
    Column(
        modifier = modifier
            .width(dims.dockWidth)
            .fillMaxHeight()
            .background(BikePlayColors.SurfaceDark)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Quick Car <-> Motorcycle Mode Pill
        Surface(
            onClick = onToggleMode,
            shape = RoundedCornerShape(16.dp),
            color = if (activeMode == NavigationMode.MOTORCYCLE) {
                BikePlayColors.MotorcycleOrange.copy(alpha = 0.22f)
            } else {
                BikePlayColors.CarBlue.copy(alpha = 0.22f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(dims.minTouchTarget)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (activeMode == NavigationMode.MOTORCYCLE) {
                        Icons.Rounded.TwoWheeler
                    } else {
                        Icons.Rounded.DirectionsCar
                    },
                    contentDescription = activeMode.displayName,
                    tint = if (activeMode == NavigationMode.MOTORCYCLE) {
                        BikePlayColors.MotorcycleOrange
                    } else {
                        BikePlayColors.CarBlue
                    },
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = if (activeMode == NavigationMode.MOTORCYCLE) "MOTO" else "CAR",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = BikePlayColors.TextPrimary
                )
            }
        }

        // Core CarPlay Dock Items (scrollable on compact landscape screens so nothing clips)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DockIcon(
                icon = Icons.Rounded.Home,
                label = "Home",
                selected = currentDestination == CockpitDestination.DASHBOARD,
                onClick = { onNavigate(CockpitDestination.DASHBOARD) }
            )
            DockIcon(
                icon = Icons.Rounded.Map,
                label = "Maps",
                selected = currentDestination == CockpitDestination.MAPS,
                onClick = { onNavigate(CockpitDestination.MAPS) }
            )
            DockIcon(
                icon = Icons.Rounded.Phone,
                label = "Phone",
                selected = currentDestination == CockpitDestination.PHONE,
                onClick = { onNavigate(CockpitDestination.PHONE) }
            )
            DockIcon(
                icon = Icons.Rounded.MusicNote,
                label = "Music",
                selected = currentDestination == CockpitDestination.MEDIA,
                onClick = { onNavigate(CockpitDestination.MEDIA) }
            )
            DockIcon(
                icon = Icons.Rounded.Message,
                label = "Msgs",
                selected = currentDestination == CockpitDestination.MESSAGES,
                onClick = { onNavigate(CockpitDestination.MESSAGES) }
            )
            DockIcon(
                icon = Icons.Rounded.Settings,
                label = "Setup",
                selected = currentDestination == CockpitDestination.SETTINGS,
                onClick = { onNavigate(CockpitDestination.SETTINGS) }
            )
        }

        // Voice Assistant Trigger
        Box(
            modifier = Modifier
                .size(dims.minTouchTarget)
                .clip(CircleShape)
                .background(BikePlayColors.CarBlue)
                .clickable(onClick = onVoiceAssistantClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Voice Assistant",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun DockIcon(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) BikePlayColors.SurfaceElevated else Color.Transparent
    val tint = if (selected) Color.White else BikePlayColors.TextSecondary
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .then(
                if (selected) Modifier.border(1.dp, BikePlayColors.CarBlue, RoundedCornerShape(16.dp))
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
            Text(text = label, fontSize = 10.sp, color = tint)
        }
    }
}

@Composable
fun CockpitStatusBar(
    connectionState: ConnectionState,
    powerMode: PowerMode,
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            timeText = formatter.format(Date())
            delay(15_000L)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(BikePlayColors.SurfaceDark)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            StatusBadge(
                text = powerMode.displayName,
                color = if (powerMode == PowerMode.STANDARD) BikePlayColors.CarBlue else BikePlayColors.EcoGreen
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Connection Transport Indicator
            val connColor = when (connectionState.transport) {
                ConnectionTransport.DISCONNECTED -> BikePlayColors.AlertRed
                ConnectionTransport.BLE_ONLY -> BikePlayColors.EcoGreen
                ConnectionTransport.BT_CLASSIC_AND_BLE -> BikePlayColors.CarBlue
                ConnectionTransport.WIFI_DIRECT_ACTIVE -> BikePlayColors.MotorcycleOrange
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (connectionState.wifiDirectOnDemandActive) Icons.Rounded.Wifi else Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = connColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = connectionState.transport.label,
                    fontSize = 12.sp,
                    color = connColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Head Unit & Pocket Phone Battery
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = BikePlayColors.EcoGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "HU ${connectionState.telemetry.headUnitPercent}% | Phone ${connectionState.telemetry.companionPercent}%",
                    fontSize = 12.sp,
                    color = BikePlayColors.TextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
