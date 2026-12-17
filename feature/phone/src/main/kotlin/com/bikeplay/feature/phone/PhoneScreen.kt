package com.bikeplay.feature.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bikeplay.core.model.CallState
import com.bikeplay.core.model.CallStatus
import com.bikeplay.core.model.ContactEntry
import com.bikeplay.core.ui.theme.BikePlayColors

@Composable
fun PhoneScreen(
    callState: CallState,
    contacts: List<ContactEntry>,
    onDialNumber: (String, String) -> Unit,
    onAnswerCall: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dialInput by remember { mutableStateOf("") }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(BikePlayColors.OledBlack)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Favorites & Contacts
        Column(
            modifier = Modifier
                .weight(0.5f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(BikePlayColors.SurfaceDark)
                .padding(16.dp)
        ) {
            Text("Contacts & Favorites", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            if (contacts.isEmpty()) {
                Text(
                    text = "No contacts synced yet. Connect your Companion phone via Bluetooth to sync contacts.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = BikePlayColors.TextSecondary
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(contacts, key = { it.id }) { contact ->
                        Surface(
                            onClick = { onDialNumber(contact.name, contact.phoneNumber) },
                            shape = RoundedCornerShape(16.dp),
                            color = BikePlayColors.SurfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = BikePlayColors.CarBlue)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                        Text(contact.phoneNumber, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Icon(Icons.Rounded.Call, contentDescription = "Call", tint = BikePlayColors.EcoGreen)
                            }
                        }
                    }
                }
            }
        }

        // Right: Active Call Card OR Large Glove-Friendly Keypad
        Column(
            modifier = Modifier
                .weight(0.5f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(BikePlayColors.SurfaceDark)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (callState.status != CallStatus.IDLE) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(callState.status.name, color = BikePlayColors.EcoGreen, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(callState.contactName.ifBlank { callState.phoneNumber }, style = MaterialTheme.typography.headlineMedium)
                    Text(callState.audioRoute, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        if (callState.status == CallStatus.RINGING) {
                            Button(
                                onClick = onAnswerCall,
                                colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.EcoGreen),
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Answer")
                            }
                        } else {
                            Button(
                                onClick = onToggleMute,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (callState.isMuted) BikePlayColors.AmberWarn else BikePlayColors.SurfaceElevated
                                ),
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Icon(Icons.Rounded.MicOff, contentDescription = "Mute")
                            }
                        }
                        Button(
                            onClick = onEndCall,
                            colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.AlertRed),
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = "End Call")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dialInput.ifBlank { "Enter Number" },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dialInput.isBlank()) BikePlayColors.TextSecondary else Color.White
                    )
                    IconButton(onClick = { if (dialInput.isNotEmpty()) dialInput = dialInput.dropLast(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
                    }
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("*", "0", "#")
                )
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { digit ->
                                Surface(
                                    onClick = { dialInput += digit },
                                    shape = RoundedCornerShape(14.dp),
                                    color = BikePlayColors.SurfaceElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(digit, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (dialInput.isNotBlank()) {
                            onDialNumber("Dialed Number", dialInput)
                            dialInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BikePlayColors.EcoGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Call via Bluetooth", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
