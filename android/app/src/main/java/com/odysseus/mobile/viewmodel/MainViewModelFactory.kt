package com.odysseus.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.odysseus.mobile.data.ConfigManager
import com.odysseus.mobile.network.NetworkMonitor
import com.odysseus.mobile.vpn.WireGuardVpnManager

class MainViewModelFactory(
    private val configManager: ConfigManager,
    private val vpnManager: WireGuardVpnManager,
    private val networkMonitor: NetworkMonitor
) : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(configManager, vpnManager, networkMonitor) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
