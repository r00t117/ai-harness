package com.odysseus.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.odysseus.mobile.network.OdysseusConfig
import com.odysseus.mobile.security.SecurityUtils
import com.odysseus.mobile.utils.InputValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class ConfigManager(private val context: Context) {
    
    private object PreferencesKeys {
        val HOST = stringPreferencesKey("host")
        val PORT = stringPreferencesKey("port")
        val API_KEY = stringPreferencesKey("api_key")
        val USE_HTTPS = booleanPreferencesKey("use_https")
        val USE_VPN = booleanPreferencesKey("use_vpn")
        val VPN_CONFIG = stringPreferencesKey("vpn_config")
        val SELECTED_MODEL = stringPreferencesKey("selected_model")
    }
    
    val configFlow: Flow<OdysseusConfig> = context.dataStore.data.map { preferences ->
        OdysseusConfig(
            host = preferences[PreferencesKeys.HOST] ?: "127.0.0.1",
            port = preferences[PreferencesKeys.PORT]?.toIntOrNull() ?: 7000,
            apiKey = preferences[PreferencesKeys.API_KEY] ?: "",
            useHttps = preferences[PreferencesKeys.USE_HTTPS] ?: false,
            useVpn = preferences[PreferencesKeys.USE_VPN] ?: false
        )
    }
    
    val vpnConfigFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.VPN_CONFIG] ?: ""
    }
    
    val selectedModelFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.SELECTED_MODEL] ?: ""
    }
    
    suspend fun updateConfig(config: OdysseusConfig) {
        // Validate inputs before saving
        val hostValidation = InputValidator.validateHost(config.host)
        if (!hostValidation.isValid) {
            throw IllegalArgumentException(hostValidation.errorMessage)
        }
        
        val portValidation = InputValidator.validatePort(config.port)
        if (!portValidation.isValid) {
            throw IllegalArgumentException(portValidation.errorMessage)
        }
        
        val apiKeyValidation = InputValidator.validateApiKey(config.apiKey)
        if (!apiKeyValidation.isValid) {
            throw IllegalArgumentException(apiKeyValidation.errorMessage)
        }
        
        val sanitizedHost = SecurityUtils.sanitizeInput(config.host)
        val validatedPort = if (SecurityUtils.isValidPort(config.port)) config.port else 7000
        val sanitizedApiKey = SecurityUtils.sanitizeInput(config.apiKey)
        
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HOST] = sanitizedHost
            preferences[PreferencesKeys.PORT] = validatedPort.toString()
            preferences[PreferencesKeys.API_KEY] = sanitizedApiKey
            preferences[PreferencesKeys.USE_HTTPS] = config.useHttps
            preferences[PreferencesKeys.USE_VPN] = config.useVpn
        }
    }
    
    suspend fun updateVpnConfig(config: String) {
        val sanitizedConfig = SecurityUtils.sanitizeInput(config)
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VPN_CONFIG] = sanitizedConfig
        }
    }
    
    suspend fun updateSelectedModel(model: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SELECTED_MODEL] = model
        }
    }
    
    suspend fun clearConfig() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
