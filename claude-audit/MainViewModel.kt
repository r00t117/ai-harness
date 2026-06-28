package com.odysseus.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.odysseus.mobile.data.ConfigManager
import com.odysseus.mobile.network.ApiResult
import com.odysseus.mobile.network.ChatMessage
import com.odysseus.mobile.network.NetworkMonitor
import com.odysseus.mobile.network.OdysseusApiClient
import com.odysseus.mobile.network.OdysseusConfig
import com.odysseus.mobile.vpn.VpnState
import com.odysseus.mobile.vpn.WireGuardConfig
import com.odysseus.mobile.vpn.WireGuardVpnManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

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
    
    private var apiClient: OdysseusApiClient? = null
    private var autoReconnectEnabled = true
    private var reconnectAttempts = 0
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
            // Update network type periodically
            while (true) {
                kotlinx.coroutines.delay(5000)
                _connectionState.update { it.copy(networkType = networkMonitor.getNetworkType()) }
            }
        }
    }
    
    fun checkConnection() {
        viewModelScope.launch {
            _connectionState.update { it.copy(isConnecting = true, error = null) }
            
            when (val result = apiClient?.healthCheck()) {
                is ApiResult.Success -> {
                    _connectionState.update { it.copy(isConnected = true, isConnecting = false) }
                    loadModels()
                }
                is ApiResult.Error -> {
                    _connectionState.update { 
                        it.copy(
                            isConnected = false, 
                            isConnecting = false, 
                            error = result.message
                        )
                    }
                }
                else -> {}
            }
        }
    }
    
    private fun loadModels() {
        viewModelScope.launch {
            when (val result = apiClient?.getModels()) {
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
            
            when (val result = apiClient?.sendMessage(model, messages)) {
                is ApiResult.Success -> {
                    val assistantMessage = result.data.choices.firstOrNull()?.message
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
                when (vpnManager.connect(config)) {
                    is kotlinx.coroutines.Result.Success -> {
                        _vpnState.update { 
                            VpnState(
                                isConnected = true,
                                configName = config.endpoint.split(":").firstOrNull()
                            )
                        }
                        configManager.updateVpnConfig(configString)
                        checkConnection()
                    }
                    is kotlinx.coroutines.Result.Failure -> {
                        _vpnState.update { 
                            VpnState(
                                isConnected = false,
                                error = "Failed to connect VPN"
                            )
                        }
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
            when (vpnManager.disconnect()) {
                is kotlinx.coroutines.Result.Success -> {
                    _vpnState.update { VpnState(isConnected = false) }
                }
                is kotlinx.coroutines.Result.Failure -> {
                    _vpnState.update { 
                        VpnState(
                            isConnected = true,
                            error = "Failed to disconnect VPN"
                        )
                    }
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
        if (reconnectAttempts >= maxReconnectAttempts) {
            _connectionState.update { 
                it.copy(error = "Max reconnection attempts reached. Please check your connection manually.")
            }
            reconnectAttempts = 0
            return
        }
        
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000 * (reconnectAttempts + 1)) // Exponential backoff
            reconnectAttempts++
            checkConnection()
            
            if (_connectionState.value.isConnected) {
                reconnectAttempts = 0 // Reset on successful connection
            }
        }
    }
    
    fun setAutoReconnect(enabled: Boolean) {
        autoReconnectEnabled = enabled
    }
}
