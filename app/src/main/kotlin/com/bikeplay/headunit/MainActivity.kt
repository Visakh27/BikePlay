package com.bikeplay.headunit

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bikeplay.core.model.CockpitDestination
import com.bikeplay.core.ui.components.CockpitDock
import com.bikeplay.core.ui.components.CockpitStatusBar
import com.bikeplay.core.ui.theme.BikePlayColors
import com.bikeplay.core.ui.theme.BikePlayTheme
import com.bikeplay.feature.maps.MapsScreen
import com.bikeplay.feature.media.MediaScreen
import com.bikeplay.feature.messages.MessagesScreen
import com.bikeplay.feature.phone.PhoneScreen
import com.bikeplay.feature.settings.SettingsScreen

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions handled gracefully by ConnectivityRepository */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requestCockpitPermissions()

        setContent {
            val vm: BikePlayViewModel = viewModel()
            val destination by vm.currentDestination.collectAsState()
            val settings by vm.settings.collectAsState()
            val connectionState by vm.connectivity.connectionState.collectAsState()
            val navState by vm.navigationState.collectAsState()
            val mediaState by vm.mediaState.collectAsState()
            val callState by vm.callState.collectAsState()
            val contacts by vm.contacts.collectAsState()
            val messages by vm.messages.collectAsState()

            BikePlayTheme(
                gloveMode = settings.gloveModeEnabled,
                oledTrueBlack = settings.oledTrueBlackEnabled
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BikePlayColors.OledBlack)
                        .safeDrawingPadding()
                ) {
                    if (!settings.dockOnRightSide) {
                        CockpitDock(
                            currentDestination = destination,
                            activeMode = navState.activeMode,
                            onNavigate = vm::navigateTo,
                            onToggleMode = vm::toggleVehicleMode,
                            onVoiceAssistantClick = {
                                Toast.makeText(this@MainActivity, "Voice Assistant Listening...", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        CockpitStatusBar(
                            connectionState = connectionState,
                            powerMode = settings.powerMode
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (destination) {
                                CockpitDestination.DASHBOARD -> DashboardScreen(
                                    navigationState = navState,
                                    mediaState = mediaState,
                                    latestMessage = messages.firstOrNull(),
                                    powerMode = settings.powerMode,
                                    onOpenDestination = vm::navigateTo,
                                    onToggleVehicleMode = vm::toggleVehicleMode,
                                    onTogglePlayPause = vm::togglePlayPause
                                )
                                CockpitDestination.MAPS -> MapsScreen(
                                    navigationState = navState,
                                    powerMode = settings.powerMode,
                                    routeOptions = settings.routeOptions,
                                    onDestinationQueryChange = vm::updateDestinationQuery,
                                    onSearchAndCompareRoutes = vm::searchAndCompareRoutes,
                                    onSelectMode = vm::selectMode,
                                    onToggleProvider = vm::toggleMapProvider,
                                    onToggleAvoidHighways = vm::toggleAvoidHighways,
                                    onToggleTwisties = vm::toggleTwisties,
                                    onStartStopNavigation = vm::toggleNavigation
                                )
                                CockpitDestination.PHONE -> PhoneScreen(
                                    callState = callState,
                                    contacts = contacts,
                                    onDialNumber = vm::dialNumber,
                                    onAnswerCall = vm::answerCall,
                                    onEndCall = vm::endCall,
                                    onToggleMute = vm::toggleMuteCall
                                )
                                CockpitDestination.MEDIA -> MediaScreen(
                                    mediaState = mediaState,
                                    onPlayPause = vm::togglePlayPause,
                                    onNext = vm::nextTrack,
                                    onPrevious = vm::previousTrack
                                )
                                CockpitDestination.MESSAGES -> MessagesScreen(
                                    messages = messages,
                                    onQuickReply = vm::sendQuickReply
                                )
                                CockpitDestination.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    connectionState = connectionState,
                                    onPowerModeChange = vm::setPowerMode,
                                    onGloveModeToggle = vm::setGloveMode,
                                    onOledBlackToggle = vm::setOledBlack,
                                    onDockSideToggle = vm::setDockOnRight,
                                    onConnectDemoCompanion = { vm.connectivity.connectDemoCompanion() },
                                    onRequestWifiDirectBoost = { vm.connectivity.requestWifiDirectBoost("UserRequested") },
                                    onSleepWifiDirect = { vm.connectivity.sleepWifiDirectToSaveBattery() },
                                    onDisconnect = { vm.connectivity.disconnect() }
                                )
                            }
                        }
                    }

                    if (settings.dockOnRightSide) {
                        CockpitDock(
                            currentDestination = destination,
                            activeMode = navState.activeMode,
                            onNavigate = vm::navigateTo,
                            onToggleMode = vm::toggleVehicleMode,
                            onVoiceAssistantClick = {
                                Toast.makeText(this@MainActivity, "Voice Assistant Listening...", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    private fun requestCockpitPermissions() {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }
}
