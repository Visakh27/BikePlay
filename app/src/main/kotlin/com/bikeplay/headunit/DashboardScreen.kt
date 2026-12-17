package com.bikeplay.headunit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bikeplay.core.model.CockpitDestination
import com.bikeplay.core.model.MediaState
import com.bikeplay.core.model.MessageNotification
import com.bikeplay.core.model.NavigationMode
import com.bikeplay.core.model.NavigationState
import com.bikeplay.core.model.PowerMode
import com.bikeplay.core.ui.theme.BikePlayColors

@Composable
fun DashboardScreen(
    navigationState: NavigationState,
    mediaState: MediaState,
    latestMessage: MessageNotification?,
    powerMode: PowerMode,
    onOpenDestination: (CockpitDestination) -> Unit,
    onToggleVehicleMode: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(BikePlayColors.OledBlack)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Split Pane: Live Car / Motorcycle Map Preview Card
        Surface(
            onClick = { onOpenDestination(CockpitDestination.MAPS) },
            shape = RoundedCornerShape(22.dp),
            color = BikePlayColors.SurfaceDark,
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (navigationState.activeMode == NavigationMode.MOTORCYCLE) {
                                    Icons.Rounded.TwoWheeler
                                } else {
                                    Icons.Rounded.DirectionsCar
                                },
                                contentDescription = null,
                                tint = if (navigationState.activeMode == NavigationMode.MOTORCYCLE) {
                                    BikePlayColors.MotorcycleOrange
                                } else {
                                    BikePlayColors.CarBlue
                                },
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${navigationState.activeMode.displayName} Navigation",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Surface(
                            onClick = onToggleVehicleMode,
                            shape = RoundedCornerShape(12.dp),
                            color = BikePlayColors.SurfaceElevated
                        ) {
                            Text(
                                text = "Switch Mode",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = navigationState.destinationName.ifBlank { navigationState.destinationQuery },
                        style = MaterialTheme.typography.headlineMedium
                    )

                    val activeRoute = if (navigationState.activeMode == NavigationMode.MOTORCYCLE) {
                        navigationState.motorcycleRoute
                    } else {
                        navigationState.carRoute
                    }
                    Text(
                        text = if (activeRoute != null) {
                            "${activeRoute.durationMinutes} min • ${activeRoute.distanceKm} km • ${activeRoute.provider.displayName}"
                        } else {
                            "Tap to open Dual-Mode Maps (MapLibre + Google Backup)"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = BikePlayColors.CarBlue)
                    Spacer(Modifier.width(6.dp))
                    Text("Open Full Map", color = BikePlayColors.CarBlue, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BikePlayColors.EcoGreen.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = BikePlayColors.EcoGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(powerMode.displayName, fontSize = 11.sp, color = BikePlayColors.EcoGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Right Split Pane: Now Playing + Latest Message
        Column(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Media Widget
            Surface(
                onClick = { onOpenDestination(CockpitDestination.MEDIA) },
                shape = RoundedCornerShape(22.dp),
                color = BikePlayColors.SurfaceDark,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = BikePlayColors.CarBlue)
                            Spacer(Modifier.width(6.dp))
                            Text(mediaState.sourceApp, style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(mediaState.title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        Text(mediaState.artist, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(BikePlayColors.CarBlue)
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            // Messages Widget
            Surface(
                onClick = { onOpenDestination(CockpitDestination.MESSAGES) },
                shape = RoundedCornerShape(22.dp),
                color = BikePlayColors.SurfaceDark,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Message, contentDescription = null, tint = BikePlayColors.MotorcycleOrange)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = latestMessage?.let { "${it.sender} • ${it.appName}" } ?: "No New Messages",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = latestMessage?.body ?: "Notifications from your pocket phone appear here.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = BikePlayColors.TextSecondary,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
