package com.bikeplay.core.connectivity

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pManager
import android.os.Looper
import com.bikeplay.core.model.BikePlayPacket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Manages on-demand Wi-Fi Direct + TCP socket transport.
 * Automatically sleeps after [BikePlayBleConstants.WIFI_IDLE_TIMEOUT_MS] of inactivity
 * to preserve battery on long rides.
 */
class WifiDirectTransportManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val manager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private val channel: WifiP2pManager.Channel? =
        manager?.initialize(context, Looper.getMainLooper(), null)

    private val _isWifiDirectActive = MutableStateFlow(false)
    val isWifiDirectActive: StateFlow<Boolean> = _isWifiDirectActive.asStateFlow()

    private val _groupOwnerIp = MutableStateFlow<String?>(null)
    val groupOwnerIp: StateFlow<String?> = _groupOwnerIp.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<BikePlayPacket>(extraBufferCapacity = 32)
    val incomingPackets: SharedFlow<BikePlayPacket> = _incomingPackets.asSharedFlow()

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var idleSleepJob: Job? = null

    @SuppressLint("MissingPermission")
    fun startGroupOwnerServer() {
        if (manager == null || channel == null) return
        manager.createGroup(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                _isWifiDirectActive.value = true
                launchTcpServer()
                resetIdleTimer()
            }

            override fun onFailure(reason: Int) {
                _isWifiDirectActive.value = false
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(deviceAddress: String) {
        if (manager == null || channel == null) return
        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
        }
        manager.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                _isWifiDirectActive.value = true
                resetIdleTimer()
            }

            override fun onFailure(reason: Int) {
                _isWifiDirectActive.value = false
            }
        })
    }

    fun sendPacketOverWifi(hostIp: String, packet: BikePlayPacket) {
        resetIdleTimer()
        scope.launch(Dispatchers.IO) {
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(hostIp, BikePlayBleConstants.WIFI_P2P_PORT), 3000)
                    val writer = PrintWriter(socket.getOutputStream(), true)
                    writer.println(json.encodeToString(BikePlayPacket.serializer(), packet))
                }
            }
        }
    }

    private fun launchTcpServer() {
        serverJob?.cancel()
        serverJob = scope.launch(Dispatchers.IO) {
            runCatching {
                serverSocket?.close()
                serverSocket = ServerSocket(BikePlayBleConstants.WIFI_P2P_PORT)
                while (true) {
                    val client = serverSocket?.accept() ?: break
                    resetIdleTimer()
                    val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                    val line = reader.readLine()
                    if (!line.isNullOrBlank()) {
                        val packet = json.decodeFromString(BikePlayPacket.serializer(), line)
                        _incomingPackets.emit(packet)
                    }
                    client.close()
                }
            }
        }
    }

    private fun resetIdleTimer() {
        idleSleepJob?.cancel()
        idleSleepJob = scope.launch {
            delay(BikePlayBleConstants.WIFI_IDLE_TIMEOUT_MS)
            sleepWifiDirect()
        }
    }

    @SuppressLint("MissingPermission")
    fun sleepWifiDirect() {
        idleSleepJob?.cancel()
        serverJob?.cancel()
        runCatching { serverSocket?.close() }
        serverSocket = null
        if (manager != null && channel != null) {
            manager.removeGroup(channel, null)
        }
        _isWifiDirectActive.value = false
    }
}
