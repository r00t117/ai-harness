package com.odysseus.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.odysseus.mobile.data.ConfigManager
import com.odysseus.mobile.network.ApiResult
import com.odysseus.mobile.network.ChatMessage
import com.odysseus.mobile.network.NetworkMonitor
import com.odysseus.mobile.network.OdysseusApiClient
import com.odysseus.mobile.network.OdysseusConfig
import com.odysseus.mobile.utils.InputValidator
import com.odysseus.mobile.vpn.VpnState
import com.odysseus.mobile.vpn.WireGuardConfig
import com.odysseus.mobile.vpn.WireGuardVpnManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.pow

data class ConnectionState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val error: String? = null,
    val models: List<String> = emptyList(),
    val selectedModel: String = "",
    val networkType: String = "Unknown",
    val isOnline: Boolean = true
)

data class ChatState(
    val messages: List<ChatMessage> = emptyList(),
    val isSending: Boolean = false,
    val error: String? = null
)

class MainViewModel(
    private val configManager: ConfigManager,
    private val vpnManager: WireGuardVpnManager,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {
    
    private val _connectionState = MutableStateFlow(ConnectionState())
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()
    
    private val _chatState = MutableStateFlow(ChatState())
    val chatState: StateFlow<ChatState> = _chatState.asStateFlow()
    
    private val _vpnState = MutableStateFlow(VpnState(isConnected = false))
    val vpnState: StateFlow<VpnState> = _vpnState.asStateFlow()
    
    private val _autoReconnectEnabled = MutableStateFlow(true)
    val autoReconnectEnabled: StateFlow<Boolean> = _autoReconnectEnabled.asStateFlow()
    
    private var apiClient: OdysseusApiClient? = null
    private var reconnectJob: Job? = null
    private val maxReconnectAttempts = 5
    
    init {
        viewModelScope.launch {
            configManager.configFlow.collect { config ->
                apiClient = OdysseusApiClient(config)
                checkConnection()
            }
        }
        
        viewModelScope.launch {
            configManager.selectedModelFlow.collect { model ->
                _connectionState.update { it.copy(selectedModel = model) }
            }
        }
        
        viewModelScope.launch {
            networkMonitor.isOnline.collect { isOnline ->
                _connectionState.update { it.copy(isOnline = isOnline) }
                if (isOnline && autoReconnectEnabled && !_connectionState.value.isConnected) {
                    attemptReconnect()
                }
            }
        }
        
        viewModelScope.launch {
            networkMonitor.networkType.collect { networkType ->
                _connectionState.update { it.copy(networkType = networkType) }
            }
        }
    }
    
    fun checkConnection() {
        viewModelScope.launch {
            runHealthCheck()
        }
    }
    
    private suspend fun runHealthCheck(): Boolean {
        val client = apiClient ?: run {
            _connectionState.update { it.copy(isConnecting = false, error = "Not configured. Check your settings.") }
            return false
        }
        
        _connectionState.update { it.copy(isConnecting = true, error = null) }
        
        return when (val result = client.healthCheck()) {
            is ApiResult.Success -> {
                _connectionState.update { it.copy(isConnected = true, isConnecting = false) }
                loadModels()
                true
            }
            is ApiResult.Error -> {
                _connectionState.update { 
                    it.copy(
                        isConnected = false, 
                        isConnecting = false, 
                        error = result.message
                    )
                }
                false
            }
            else -> { _connectionState.update { it.copy(isConnecting = false) }; false }
        }
    }
    
    private fun loadModels() {
        viewModelScope.launch {
            val client = apiClient ?: return@launch
            
            when (val result = client.getModels()) {
                is ApiResult.Success -> {
                    _connectionState.update { 
                        it.copy(models = result.data) 
                    }
                    if (_connectionState.value.selectedModel.isEmpty() && result.data.isNotEmpty()) {
                        configManager.updateSelectedModel(result.data.first())
                    }
                }
                else -> {}
            }
        }
    }
    
    fun sendMessage(content: String) {
        viewModelScope.launch {
            val client = apiClient ?: run {
                _chatState.update { it.copy(isSending = false, error = "Not connected. Check your settings.") }
                return@launch
            }
            
            // Validate message content
            if (!InputValidator.isValidMessage(content)) {
                _chatState.update { 
                    it.copy(
                        isSending = false,
                        error = "Message must be 1 to 10000 characters."
                    )
                }
                return@launch
            }
            
            _chatState.update { 
                it.copy(
                    messages = it.messages + ChatMessage("user", content),
                    isSending = true,
                    error = null
                )
            }
            
            val messages = _chatState.value.messages
            val model = _connectionState.value.selectedModel
            
            if (model.isEmpty()) {
                _chatState.update { 
                    it.copy(
                        isSending = false,
                        error = "No model selected"
                    )
                }
                return@launch
            }
            
            when (val result = client.sendMessage(model, messages)) {
                is ApiResult.Success -> {
                    val assistantMessage = result.data.choices?.firstOrNull()?.message
                    if (assistantMessage != null) {
                        _chatState.update { 
                            it.copy(
                                messages = it.messages + assistantMessage,
                                isSending = false
                            )
                        }
                    } else {
                        _chatState.update { 
                            it.copy(
                                isSending = false,
                                error = "No response from agent"
                            )
                        }
                    }
                }
                is ApiResult.Error -> {
                    _chatState.update { 
                        it.copy(
                            isSending = false,
                            error = result.message
                        )
                    }
                }
                else -> {}
            }
        }
    }
    
    fun connectVpn(configString: String) {
        viewModelScope.launch {
            val config = WireGuardVpnManager.parseConfig(configString)
            if (config != null) {
                vpnManager.connect(config)
                    .onSuccess {
                        _vpnState.update { 
                            VpnState(
                                isConnected = true,
                                configName = config.endpoint.substringBefore(":")
                            )
                        }
                        configManager.updateVpnConfig(configString)
                        checkConnection()
                    }
                    .onFailure { exception ->
                        _vpnState.update { 
                            VpnState(
                                isConnected = false,
                                error = "Failed to connect VPN: ${exception.message}"
                            )
                        }
                    }
            } else {
                _vpnState.update { 
                    VpnState(
                        isConnected = false,
                        error = "Invalid VPN config"
                    )
                }
            }
        }
    }
    
    fun disconnectVpn() {
        viewModelScope.launch {
            vpnManager.disconnect()
                .onSuccess {
                    _vpnState.update { VpnState(isConnected = false) }
                }
                .onFailure { exception ->
                    _vpnState.update { 
                        VpnState(
                            isConnected = true,
                            error = "Failed to disconnect VPN: ${exception.message}"
                        )
                    }
                }
        }
    }
    
    fun selectModel(model: String) {
        viewModelScope.launch {
            configManager.updateSelectedModel(model)
        }
    }
    
    fun clearChat() {
        _chatState.update { ChatState() }
    }
    
    fun clearError() {
        _connectionState.update { it.copy(error = null) }
        _chatState.update { it.copy(error = null) }
        _vpnState.update { it.copy(error = null) }
    }
    
    private fun attemptReconnect() {
        if (reconnectJob?.isActive == true) return
        
        reconnectJob = viewModelScope.launch {
            var attempt = 0
            while (attempt < maxReconnectAttempts && isActive) {
                val backoff = (1000L * 2.0.pow(attempt).toLong()).coerceAtMost(30_000L)
                delay(backoff)
                attempt++
                
                if (runHealthCheck()) {
                    return@launch
                }
            }
            _connectionState.update { 
                it.copy(error = "Max reconnection attempts reached. Please check your connection manually.")
            }
        }
    }
    
    fun setAutoReconnect(enabled: Boolean) {
        _autoReconnectEnabled.value = enabled
    }
}
