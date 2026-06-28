package com.odysseus.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.odysseus.mobile.data.ConfigManager
import com.odysseus.mobile.network.OdysseusConfig
import androidx.lifecycle.viewmodel.compose.viewModel
import com.odysseus.mobile.viewmodel.MainViewModel
import com.odysseus.mobile.viewmodel.MainViewModelFactory
import androidx.compose.ui.platform.LocalContext

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    viewModel: MainViewModel = viewModel(
        factory = MainViewModelFactory(
            ConfigManager(LocalContext.current),
            com.odysseus.mobile.vpn.WireGuardVpnManager(LocalContext.current),
            NetworkMonitor(LocalContext.current)
        )
    )
) {
    var config by remember { mutableStateOf(OdysseusConfig()) }
    var hostError by remember { mutableStateOf("") }
    var portError by remember { mutableStateOf("") }
    
    LaunchedEffect(Unit) {
        viewModel.connectionState.collect { state ->
            // Update config from current state if needed
        }
    }
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineSmall
                )
                
                OutlinedTextField(
                    value = config.host,
                    onValueChange = { 
                        config = config.copy(host = it)
                        hostError = ""
                    },
                    label = { Text("Host") },
                    isError = hostError.isNotEmpty(),
                    supportingText = if (hostError.isNotEmpty()) {{ Text(hostError) }} else null,
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = config.port.toString(),
                    onValueChange = { 
                        config = config.copy(port = it.toIntOrNull() ?: 7000)
                        portError = ""
                    },
                    label = { Text("Port") },
                    isError = portError.isNotEmpty(),
                    supportingText = if (portError.isNotEmpty()) {{ Text(portError) }} else null,
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = config.apiKey,
                    onValueChange = { config = config.copy(apiKey = it) },
                    label = { Text("API Key (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Use HTTPS")
                    Switch(
                        checked = config.useHttps,
                        onCheckedChange = { config = config.copy(useHttps = it) }
                    )
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Use VPN for connection")
                    Switch(
                        checked = config.useVpn,
                        onCheckedChange = { config = config.copy(useVpn = it) }
                    )
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            // Validate inputs
                            val hostValidation = com.odysseus.mobile.utils.InputValidator.validateHost(config.host)
                            val portValidation = com.odysseus.mobile.utils.InputValidator.validatePort(config.port)
                            
                            if (!hostValidation.isValid) {
                                hostError = hostValidation.errorMessage
                                return@Button
                            }
                            
                            if (!portValidation.isValid) {
                                portError = portValidation.errorMessage
                                return@Button
                            }
                            
                            viewModel.selectModel(config.host)
                            onDismiss()
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun VpnConfigDialog(
    onDismiss: () -> Unit,
    onConnect: (String) -> Unit
) {
    var configText by remember { mutableStateOf("") }
    var configError by remember { mutableStateOf("") }
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Configure VPN",
                    style = MaterialTheme.typography.headlineSmall
                )
                
                Text(
                    "Paste your WireGuard configuration from UniFi:",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                OutlinedTextField(
                    value = configText,
                    onValueChange = { 
                        configText = it
                        configError = ""
                    },
                    label = { Text("WireGuard Config") },
                    isError = configError.isNotEmpty(),
                    supportingText = if (configError.isNotEmpty()) {{ Text(configError) }} else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    maxLines = 10
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (!com.odysseus.mobile.utils.InputValidator.isValidWireGuardConfig(configText)) {
                                configError = "Invalid WireGuard configuration. Must include [Interface], [Peer], PrivateKey, PublicKey, and Endpoint."
                                return@Button
                            }
                            onConnect(configText)
                        },
                        enabled = configText.isNotBlank()
                    ) {
                        Text("Connect")
                    }
                }
            }
        }
    }
}
