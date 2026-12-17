package com.bikeplay.feature.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bikeplay.core.model.MapEngineProvider
import com.bikeplay.core.model.NavigationMode
import com.bikeplay.core.model.NavigationState
import com.bikeplay.core.model.PowerMode
import com.bikeplay.core.model.RouteProfileOptions
import com.bikeplay.core.model.RouteSummary
import com.bikeplay.core.ui.theme.BikePlayColors
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapsScreen(
    navigationState: NavigationState,
    powerMode: PowerMode,
    routeOptions: RouteProfileOptions,
    onDestinationQueryChange: (String) -> Unit,
    onSearchAndCompareRoutes: () -> Unit,
    onSelectMode: (NavigationMode) -> Unit,
    onToggleProvider: () -> Unit,
    onToggleAvoidHighways: () -> Unit,
    onToggleTwisties: () -> Unit,
    onStartStopNavigation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRoute = if (navigationState.activeMode == NavigationMode.MOTORCYCLE) {
        navigationState.motorcycleRoute
    } else {
        navigationState.carRoute
    }

    val powerBudget = remember(powerMode, navigationState.currentSpeedKmh, navigationState.isNavigating) {
        AdaptiveNavigationPowerPolicy.computeBudget(
            powerMode = powerMode,
            speedKmh = navigationState.currentSpeedKmh,
            distanceToNextTurnMeters = activeRoute?.nextManeuver?.distanceMeters ?: 1000,
            isNavigating = navigationState.isNavigating
        )
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(BikePlayColors.OledBlack)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Panel: Scrollable controls + pinned Start/End button so nothing clips on compact landscape heights
        Column(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(BikePlayColors.SurfaceDark)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dual-Mode Maps", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Surface(
                        onClick = onToggleProvider,
                        shape = RoundedCornerShape(12.dp),
                        color = BikePlayColors.SurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (navigationState.activeProvider == MapEngineProvider.MAPLIBRE_OSRM) "MapLibre" else "Google Backup",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Car <-> Motorcycle Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModePillButton(
                        title = "Car",
                        icon = Icons.Rounded.DirectionsCar,
                        selected = navigationState.activeMode == NavigationMode.CAR,
                        accent = BikePlayColors.CarBlue,
                        onClick = { onSelectMode(NavigationMode.CAR) },
                        modifier = Modifier.weight(1f)
                    )
                    ModePillButton(
                        title = "Motorcycle",
                        icon = Icons.Rounded.TwoWheeler,
                        selected = navigationState.activeMode == NavigationMode.MOTORCYCLE,
                        accent = BikePlayColors.MotorcycleOrange,
                        onClick = { onSelectMode(NavigationMode.MOTORCYCLE) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Destination Input
                OutlinedTextField(
                    value = navigationState.destinationQuery,
                    onValueChange = onDestinationQueryChange,
                    placeholder = { Text("Search destination or GPX...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            modifier = Modifier.clickable(onClick = onSearchAndCompareRoutes)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Motorcycle Routing Toggles
                if (navigationState.activeMode == NavigationMode.MOTORCYCLE) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = routeOptions.avoidHighways,
                            onClick = onToggleAvoidHighways,
                            label = { Text("Avoid Highways", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = routeOptions.preferScenicTwisties,
                            onClick = onToggleTwisties,
                            label = { Text("Scenic / Twisties", fontSize = 12.sp) }
                        )
                    }
                }

                // Car vs Motorcycle Route Comparison
                if (navigationState.carRoute != null || navigationState.motorcycleRoute != null) {
                    Text("Route Comparison", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RouteComparisonCard(
                            title = "Car",
                            route = navigationState.carRoute,
                            selected = navigationState.activeMode == NavigationMode.CAR,
                            accent = BikePlayColors.CarBlue,
                            onClick = { onSelectMode(NavigationMode.CAR) },
                            modifier = Modifier.weight(1f)
                        )
                        RouteComparisonCard(
                            title = "Motorcycle",
                            route = navigationState.motorcycleRoute,
                            selected = navigationState.activeMode == NavigationMode.MOTORCYCLE,
                            accent = BikePlayColors.MotorcycleOrange,
                            onClick = { onSelectMode(NavigationMode.MOTORCYCLE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Eco Power Budget Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BikePlayColors.EcoGreen.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = BikePlayColors.EcoGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "GPS ${powerBudget.gpsIntervalMs / 1000}s | Map ${powerBudget.mapMaxFps}fps",
                        fontSize = 12.sp,
                        color = BikePlayColors.EcoGreen,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = {
                    if (activeRoute == null) onSearchAndCompareRoutes()
                    onStartStopNavigation()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (navigationState.isNavigating) {
                        BikePlayColors.AlertRed
                    } else if (navigationState.activeMode == NavigationMode.MOTORCYCLE) {
                        BikePlayColors.MotorcycleOrange
                    } else {
                        BikePlayColors.CarBlue
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Navigation, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (navigationState.isNavigating) "End Navigation" else "Start ${navigationState.activeMode.displayName} Ride",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right Panel: Map Viewport + Turn-by-Turn Rider HUD
        Box(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(BikePlayColors.SurfaceElevated)
        ) {
            if (powerBudget.shouldDimBetweenTurns) {
                // Eco Turn-Wake Dimmed Screen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BikePlayColors.OledBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = BikePlayColors.EcoGreen, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Eco Turn-Wake Active", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Map dimmed between turns to save battery. Wakes 300m before maneuver.",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            } else {
                DualEngineMapCanvas(
                    provider = navigationState.activeProvider,
                    maxFps = powerBudget.mapMaxFps,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top Turn-by-Turn Banner
            activeRoute?.nextManeuver?.let { step ->
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .widthIn(max = 320.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BikePlayColors.OledBlack.copy(alpha = 0.88f))
                        .border(1.dp, BikePlayColors.CarBlue.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TurnRight,
                        contentDescription = null,
                        tint = if (navigationState.activeMode == NavigationMode.MOTORCYCLE) {
                            BikePlayColors.MotorcycleOrange
                        } else {
                            BikePlayColors.CarBlue
                        },
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${step.distanceMeters} m", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(step.instruction, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Bottom-Right Speedometer HUD
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = BikePlayColors.OledBlack.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${navigationState.currentSpeedKmh}",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (navigationState.currentSpeedKmh > navigationState.speedLimitKmh) {
                            BikePlayColors.AlertRed
                        } else {
                            Color.White
                        }
                    )
                    Text("km/h", fontSize = 11.sp, color = BikePlayColors.TextSecondary)
                }
            }
        }
    }
}

@Composable
fun DualEngineMapCanvas(
    provider: MapEngineProvider,
    maxFps: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (provider == MapEngineProvider.MAPLIBRE_OSRM) {
        val mapView = remember {
            MapLibre.getInstance(context)
            MapView(context).apply {
                setMaximumFps(maxFps)
                getMapAsync { map ->
                    map.setStyle("https://demotiles.maplibre.org/style.json")
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(12.9716, 77.5946))
                        .zoom(12.0)
                        .build()
                }
            }
        }
        DisposableEffect(mapView) {
            mapView.onStart()
            mapView.onResume()
            onDispose {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
        AndroidView(factory = { mapView }, modifier = modifier)
    } else {
        // Backup Google Maps fallback placeholder when API key is configured in manifest
        Box(
            modifier = modifier.background(Color(0xFF131922)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = BikePlayColors.CarBlue, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("Google Maps Backup Engine", style = MaterialTheme.typography.titleMedium)
                Text("Add MAPS_API_KEY in local.properties to activate tiles", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ModePillButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.25f) else BikePlayColors.SurfaceElevated,
        modifier = modifier
            .height(52.dp)
            .then(if (selected) Modifier.border(1.5.dp, accent, RoundedCornerShape(14.dp)) else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, tint = if (selected) accent else BikePlayColors.TextSecondary)
            Spacer(Modifier.width(6.dp))
            Text(title, fontWeight = FontWeight.Bold, color = if (selected) Color.White else BikePlayColors.TextSecondary)
        }
    }
}

@Composable
private fun RouteComparisonCard(
    title: String,
    route: RouteSummary?,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = BikePlayColors.SurfaceElevated,
        modifier = modifier.then(
            if (selected) Modifier.border(1.5.dp, accent, RoundedCornerShape(14.dp)) else Modifier
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
            if (route != null) {
                Text("${route.durationMinutes} min", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("${route.distanceKm} km", fontSize = 12.sp, color = BikePlayColors.TextSecondary)
            } else {
                Text("--", fontSize = 16.sp)
            }
        }
    }
}
