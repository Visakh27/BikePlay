package com.bikeplay.headunit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bikeplay.core.connectivity.ConnectivityRepository
import com.bikeplay.core.model.BikePlayPacket
import com.bikeplay.core.model.CallState
import com.bikeplay.core.model.CallStatus
import com.bikeplay.core.model.CockpitDestination
import com.bikeplay.core.model.CockpitSettings
import com.bikeplay.core.model.ContactEntry
import com.bikeplay.core.model.LatLngPoint
import com.bikeplay.core.model.MapEngineProvider
import com.bikeplay.core.model.MediaState
import com.bikeplay.core.model.MessageNotification
import com.bikeplay.core.model.NavigationMode
import com.bikeplay.core.model.NavigationState
import com.bikeplay.core.model.PowerMode
import com.bikeplay.feature.maps.DualModeRoutingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BikePlayViewModel(application: Application) : AndroidViewModel(application) {

    val connectivity = ConnectivityRepository(application)
    private val routingRepo = DualModeRoutingRepository()

    private val _currentDestination = MutableStateFlow(CockpitDestination.DASHBOARD)
    val currentDestination: StateFlow<CockpitDestination> = _currentDestination.asStateFlow()

    private val _settings = MutableStateFlow(CockpitSettings())
    val settings: StateFlow<CockpitSettings> = _settings.asStateFlow()

    private val _navigationState = MutableStateFlow(
        NavigationState(
            activeMode = NavigationMode.MOTORCYCLE,
            destinationQuery = "Nandi Hills Scenic Point",
            currentSpeedKmh = 48
        )
    )
    val navigationState: StateFlow<NavigationState> = _navigationState.asStateFlow()

    private val _mediaState = MutableStateFlow(
        MediaState(
            title = "Open Road FM",
            artist = "Connect Companion Phone",
            sourceApp = "Spotify",
            isPlaying = false,
            positionSeconds = 64,
            durationSeconds = 210
        )
    )
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    private val _callState = MutableStateFlow(CallState())
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _contacts = MutableStateFlow(
        listOf(
            ContactEntry("1", "Alex (Riding Buddy)", "+1 555 0101", isFavorite = true),
            ContactEntry("2", "Home", "+1 555 0102", isFavorite = true),
            ContactEntry("3", "Roadside Assist", "+1 800 555 0199", isFavorite = false)
        )
    )
    val contacts: StateFlow<List<ContactEntry>> = _contacts.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            MessageNotification(
                id = "m1",
                sender = "Alex",
                appName = "WhatsApp",
                body = "Meet at the ridge viewpoint in 20 mins?",
                timestampLabel = "2m ago"
            ),
            MessageNotification(
                id = "m2",
                sender = "Home",
                appName = "SMS",
                body = "Ride safe! Let me know once you reach.",
                timestampLabel = "15m ago"
            )
        )
    )
    val messages: StateFlow<List<MessageNotification>> = _messages.asStateFlow()

    init {
        connectivity.startHeadUnitBleAdvertising()
        viewModelScope.launch {
            connectivity.incomingPackets.collect { packet ->
                when (packet) {
                    is BikePlayPacket.RouteHandoff -> {
                        _navigationState.update {
                            it.copy(
                                activeMode = packet.preferredMode,
                                destinationQuery = packet.destinationName,
                                destinationName = packet.destinationName
                            )
                        }
                        searchAndCompareRoutes()
                        _currentDestination.value = CockpitDestination.MAPS
                    }
                    is BikePlayPacket.MediaSync -> {
                        _mediaState.update {
                            it.copy(
                                title = packet.title,
                                artist = packet.artist,
                                album = packet.album,
                                sourceApp = packet.sourceApp,
                                isPlaying = packet.isPlaying
                            )
                        }
                    }
                    is BikePlayPacket.IncomingCallAlert -> {
                        _callState.value = CallState(
                            status = packet.status,
                            contactName = packet.callerName,
                            phoneNumber = packet.phoneNumber
                        )
                    }
                    is BikePlayPacket.IncomingMessageAlert -> {
                        _messages.update { list ->
                            listOf(
                                MessageNotification(
                                    id = packet.id,
                                    sender = packet.sender,
                                    appName = packet.appName,
                                    body = packet.body,
                                    timestampLabel = packet.timestampLabel
                                )
                            ) + list
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun navigateTo(dest: CockpitDestination) {
        _currentDestination.value = dest
    }

    fun toggleVehicleMode() {
        val next = if (_navigationState.value.activeMode == NavigationMode.MOTORCYCLE) {
            NavigationMode.CAR
        } else {
            NavigationMode.MOTORCYCLE
        }
        selectMode(next)
    }

    fun selectMode(mode: NavigationMode) {
        _navigationState.update { it.copy(activeMode = mode) }
    }

    fun updateDestinationQuery(query: String) {
        _navigationState.update { it.copy(destinationQuery = query) }
    }

    fun toggleMapProvider() {
        _navigationState.update {
            val next = if (it.activeProvider == MapEngineProvider.MAPLIBRE_OSRM) {
                MapEngineProvider.GOOGLE_MAPS_BACKUP
            } else {
                MapEngineProvider.MAPLIBRE_OSRM
            }
            it.copy(activeProvider = next)
        }
    }

    fun toggleAvoidHighways() {
        _settings.update {
            it.copy(routeOptions = it.routeOptions.copy(avoidHighways = !it.routeOptions.avoidHighways))
        }
    }

    fun toggleTwisties() {
        _settings.update {
            it.copy(routeOptions = it.routeOptions.copy(preferScenicTwisties = !it.routeOptions.preferScenicTwisties))
        }
    }

    fun searchAndCompareRoutes() {
        viewModelScope.launch {
            val origin = LatLngPoint(12.9716, 77.5946)
            val destination = LatLngPoint(13.3702, 77.6835)
            val (car, moto) = routingRepo.calculateBothRoutes(
                origin = origin,
                destination = destination,
                options = _settings.value.routeOptions,
                provider = _navigationState.value.activeProvider
            )
            _navigationState.update {
                it.copy(
                    destinationName = it.destinationQuery.ifBlank { "Scenic Destination" },
                    carRoute = car,
                    motorcycleRoute = moto
                )
            }
        }
    }

    fun toggleNavigation() {
        _navigationState.update { it.copy(isNavigating = !it.isNavigating) }
    }

    fun togglePlayPause() {
        _mediaState.update { it.copy(isPlaying = !it.isPlaying) }
        connectivity.sendPacketOverBle(BikePlayPacket.MediaCommand("PLAY_PAUSE"))
    }

    fun nextTrack() {
        connectivity.sendPacketOverBle(BikePlayPacket.MediaCommand("NEXT"))
    }

    fun previousTrack() {
        connectivity.sendPacketOverBle(BikePlayPacket.MediaCommand("PREVIOUS"))
    }

    fun dialNumber(name: String, number: String) {
        _callState.value = CallState(
            status = CallStatus.DIALING,
            contactName = name,
            phoneNumber = number
        )
        connectivity.sendPacketOverBle(BikePlayPacket.CallCommand("DIAL", number))
    }

    fun answerCall() {
        _callState.update { it.copy(status = CallStatus.ACTIVE) }
        connectivity.sendPacketOverBle(BikePlayPacket.CallCommand("ANSWER"))
    }

    fun endCall() {
        _callState.value = CallState(status = CallStatus.IDLE)
        connectivity.sendPacketOverBle(BikePlayPacket.CallCommand("END"))
    }

    fun toggleMuteCall() {
        _callState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun sendQuickReply(msg: MessageNotification, replyText: String) {
        connectivity.sendPacketOverBle(BikePlayPacket.QuickReplyCommand(msg.id, replyText))
        _messages.update { list -> list.map { if (it.id == msg.id) it.copy(isRead = true) else it } }
    }

    fun setPowerMode(mode: PowerMode) {
        _settings.update { it.copy(powerMode = mode) }
    }

    fun setGloveMode(enabled: Boolean) {
        _settings.update { it.copy(gloveModeEnabled = enabled) }
    }

    fun setOledBlack(enabled: Boolean) {
        _settings.update { it.copy(oledTrueBlackEnabled = enabled) }
    }

    fun setDockOnRight(enabled: Boolean) {
        _settings.update { it.copy(dockOnRightSide = enabled) }
    }
}
