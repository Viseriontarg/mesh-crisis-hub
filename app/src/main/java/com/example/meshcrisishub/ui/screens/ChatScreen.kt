package com.example.meshcrisishub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.meshcrisishub.GenesisGold
import com.example.meshcrisishub.network.MeshNetworkManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    deviceAddress: String,
    deviceName: String,
    meshNetworkManager: MeshNetworkManager,
    onNavigateBack: () -> Unit
) {
    var isAuthenticated by remember { mutableStateOf(false) }
    var gridKey by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }

    // Mock message history for UI development
    val messages = remember { mutableStateListOf<String>() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chat Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Target: $deviceName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GenesisGold
                )
                Text(
                    text = "MAC: $deviceAddress",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                if (isAuthenticated) {
                    Text(
                        text = "Status: Encrypted Tunnel Established",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4CAF50) // Green for secure
                    )
                } else {
                    Text(
                        text = "Status: Pending Authentication",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (!isAuthenticated) {
            // Authentication Gatekeeper
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Security",
                            tint = GenesisGold,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Secure Genesis Channel", fontWeight = FontWeight.Bold)
                        Text(
                            "Enter the shared Grid Key to establish a secure P2P connection with this node.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        OutlinedTextField(
                            value = gridKey,
                            onValueChange = { gridKey = it },
                            label = { Text("Grid Key / Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.outlinedTextFieldColors(
                                focusedBorderColor = GenesisGold,
                                focusedLabelColor = GenesisGold
                            )
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { 
                                // In phase 2, this will trigger the BLE GATT handshake
                                if (gridKey.isNotEmpty()) isAuthenticated = true 
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = GenesisGold, contentColor = MaterialTheme.colorScheme.onPrimary)
                        ) {
                            Text("Initiate Handshake")
                        }
                    }
                }
            }
        } else {
            // Active Chat Interface
            LazyColumn(
                modifier = Modifier.weight(1f).padding(16.dp),
                reverseLayout = true
            ) {
                items(messages.reversed()) { msg ->
                    Card(
                        modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth(0.8f).wrapContentWidth(Alignment.End),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Message Input
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(8.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Transmit message...") },
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            focusedBorderColor = GenesisGold
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                messages.add(messageText)
                                messageText = ""
                                // Phase 2: Transmit via BLE characteristic here
                            }
                        }
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = GenesisGold)
                    }
                }
            }
        }
    }
}
