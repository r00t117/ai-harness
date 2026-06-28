package com.odysseus.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.odysseus.mobile.data.ConfigManager
import com.odysseus.mobile.network.ChatMessage
import com.odysseus.mobile.viewmodel.MainViewModel
import com.odysseus.mobile.vpn.WireGuardVpnManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel = viewModel(
        factory = MainViewModelFactory(
            ConfigManager(androidx.compose.ui.platform.LocalContext.current),
            WireGuardVpnManager(androidx.compose.ui.platform.LocalContext.current),
            NetworkMonitor(androidx.compose.ui.platform.LocalContext.current)
        )
    )
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val chatState by viewModel.chatState.collectAsState()
    val vpnState by viewModel.vpnState.collectAsState()
    
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showVpnConfig by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Odysseus Mobile") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Chat, contentDescription = "Chat") },
                    label = { Text("Chat") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.VpnKey, contentDescription = "VPN") },
                    label = { Text("VPN") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Info, contentDescription = "Status") },
                    label = { Text("Status") }
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            when (selectedTab) {
                0 -> ChatScreen(
                    connectionState = connectionState,
                    chatState = chatState,
                    onSendMessage = { viewModel.sendMessage(it) },
                    onClearChat = { viewModel.clearChat() }
                )
                1 -> VpnScreen(
                    vpnState = vpnState,
                    onShowConfig = { showVpnConfig = true },
                    onConnect = { viewModel.connectVpn(it) },
                    onDisconnect = { viewModel.disconnectVpn() }
                )
                2 -> StatusScreen(
                    connectionState = connectionState,
                    vpnState = vpnState,
                    onRefresh = { viewModel.checkConnection() }
                )
            }
        }
    }
    
    if (showSettings) {
        SettingsDialog(
            onDismiss = { showSettings = false }
        )
    }
    
    if (showVpnConfig) {
        VpnConfigDialog(
            onDismiss = { showVpnConfig = false },
            onConnect = { 
                viewModel.connectVpn(it)
                showVpnConfig = false
            }
        )
    }
}

@Composable
fun ChatScreen(
    connectionState: com.odysseus.mobile.viewmodel.ConnectionState,
    chatState: com.odysseus.mobile.viewmodel.ChatState,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit
) {
    var messageText by remember { mutableStateOf(TextFieldValue()) }
    val listState = rememberLazyListState()
    
    LaunchedEffect(chatState.messages.size) {
        if (chatState.messages.isNotEmpty()) {
            listState.animateScrollToItem(chatState.messages.size - 1)
        }
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Connection status indicator
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = if (connectionState.isConnected) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.errorContainer
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (connectionState.isConnected) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (connectionState.isConnected) 
                        MaterialTheme.colorScheme.primary 
                    else 
                        MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (connectionState.isConnected) "Connected" else "Disconnected",
                    style = MaterialTheme.typography.bodySmall
                )
                if (connectionState.selectedModel.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Model: ${connectionState.selectedModel}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        
        // Chat messages
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chatState.messages) { message ->
                MessageBubble(message = message)
            }
            if (chatState.isSending) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            if (chatState.error != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            chatState.error,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
        
        // Message input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Send message to Odysseus...") },
                enabled = connectionState.isConnected && !chatState.isSending
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (messageText.text.isNotBlank()) {
                        onSendMessage(messageText.text)
                        messageText = TextFieldValue()
                    }
                },
                enabled = connectionState.isConnected && !chatState.isSending && messageText.text.isNotBlank()
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send")
            }
            IconButton(onClick = onClearChat) {
                Icon(Icons.Default.Clear, contentDescription = "Clear chat")
            }
        }
    }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isUser) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Text(
            message.content,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun VpnScreen(
    vpnState: com.odysseus.mobile.vpn.VpnState,
    onShowConfig: () -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (vpnState.isConnected) 
                    MaterialTheme.colorScheme.primaryContainer 
                else 
                    MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    if (vpnState.isConnected) Icons.Default.VpnKey else Icons.Default.VpnKeyOff,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = if (vpnState.isConnected) 
                        MaterialTheme.colorScheme.primary 
                    else 
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    if (vpnState.isConnected) "VPN Connected" else "VPN Disconnected",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (vpnState.configName != null) {
                    Text(
                        "Server: ${vpnState.configName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        
        if (vpnState.error != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    vpnState.error,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        
        if (vpnState.isConnected) {
            Button(
                onClick = onDisconnect,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Close, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Disconnect VPN")
            }
        } else {
            Button(
                onClick = onShowConfig,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Configure VPN")
            }
        }
        
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    "UniFi One-Click VPN",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Paste your WireGuard configuration from UniFi to connect to your home network.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun StatusScreen(
    connectionState: com.odysseus.mobile.viewmodel.ConnectionState,
    vpnState: com.odysseus.mobile.vpn.VpnState,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    "Network Status",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatusItem("Online", connectionState.isOnline.toString())
                StatusItem("Network Type", connectionState.networkType)
            }
        }
        
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    "Odysseus Agent Status",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatusItem("Connected", connectionState.isConnected.toString())
                StatusItem("Model", connectionState.selectedModel.ifEmpty { "Not selected" })
                StatusItem("Available Models", connectionState.models.size.toString())
                if (connectionState.error != null) {
                    StatusItem("Error", connectionState.error)
                }
            }
        }
        
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    "VPN Status",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatusItem("Connected", vpnState.isConnected.toString())
                StatusItem("Server", vpnState.configName ?: "Not connected")
                if (vpnState.error != null) {
                    StatusItem("Error", vpnState.error)
                }
            }
        }
        
        Button(
            onClick = onRefresh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Refresh Status")
        }
    }
}

@Composable
fun StatusItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
