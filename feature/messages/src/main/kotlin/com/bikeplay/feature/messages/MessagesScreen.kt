package com.bikeplay.feature.messages

import android.speech.tts.TextToSpeech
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bikeplay.core.model.MessageNotification
import com.bikeplay.core.ui.theme.BikePlayColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessagesScreen(
    messages: List<MessageNotification>,
    onQuickReply: (MessageNotification, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        engine
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BikePlayColors.OledBlack)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Messages & Notifications (Hands-Free TTS)", style = MaterialTheme.typography.titleLarge)

        if (messages.isEmpty()) {
            Text(
                text = "No messages yet. Connect your Companion phone to receive notifications here.",
                style = MaterialTheme.typography.bodyLarge,
                color = BikePlayColors.TextSecondary
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(messages, key = { it.id }) { msg ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BikePlayColors.SurfaceDark,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${msg.sender} • ${msg.appName}", style = MaterialTheme.typography.titleMedium)
                                Text(msg.timestampLabel, style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    if (ttsReady) {
                                        tts.speak("Message from ${msg.sender}. ${msg.body}", TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.CarBlue)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Read Aloud")
                                Spacer(Modifier.width(6.dp))
                                Text("Read Aloud")
                            }
                        }

                        Text(msg.body, style = MaterialTheme.typography.bodyLarge)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("On my bike, call you soon", "Driving, almost there").forEach { preset ->
                                OutlinedButton(
                                    onClick = { onQuickReply(msg, preset) },
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text(preset)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
