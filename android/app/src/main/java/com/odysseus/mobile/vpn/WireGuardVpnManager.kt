package com.odysseus.mobile.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import java.io.FileOutputStream

data class WireGuardConfig(
    val privateKey: String,
    val publicKey: String,
    val presharedKey: String = "",
    val endpoint: String,
    val allowedIPs: String = "0.0.0.0/0",
    val dnsServers: List<String> = emptyList(),
    val persistentKeepalive: Int = 25
)

data class VpnState(
    val isConnected: Boolean,
    val configName: String? = null,
    val error: String? = null
)

class WireGuardVpnManager(private val context: Context) {
    
    private var vpnInterface: ParcelFileDescriptor? = null
    private var currentConfig: WireGuardConfig? = null
    
    suspend fun connect(config: WireGuardConfig): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            currentConfig = config
            
            // Prepare VPN intent
            val intent = VpnService.prepare(context)
            if (intent != null) {
                return@withContext Result.failure(Exception("VPN permission required"))
            }
            
            // Start VPN service
            val vpnIntent = Intent(context, com.odysseus.mobile.service.VpnService::class.java)
            vpnIntent.putExtra("config", config)
            context.startService(vpnIntent)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun disconnect(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            vpnInterface?.close()
            vpnInterface = null
            currentConfig = null
            
            val intent = Intent(context, com.odysseus.mobile.service.VpnService::class.java)
            context.stopService(intent)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun getState(): VpnState {
        return VpnState(
            isConnected = vpnInterface != null,
            configName = currentConfig?.endpoint?.split(":")?.firstOrNull(),
            error = null
        )
    }
    
    companion object {
        fun generateKeyPair(): Pair<String, String> {
            // In a real implementation, you would use WireGuard's native library
            // For now, this is a placeholder
            val privateKey = Base64.encodeToString(
                "placeholder_private_key".toByteArray(),
                Base64.NO_WRAP
            )
            val publicKey = Base64.encodeToString(
                "placeholder_public_key".toByteArray(),
                Base64.NO_WRAP
            )
            return Pair(privateKey, publicKey)
        }
        
        fun parseConfig(configString: String): WireGuardConfig? {
            try {
                val lines = configString.lines()
                var privateKey = ""
                var publicKey = ""
                var presharedKey = ""
                var endpoint = ""
                var allowedIPs = "0.0.0.0/0"
                val dnsServers = mutableListOf<String>()
                
                var currentSection = ""
                
                for (line in lines) {
                    val trimmed = line.trim()
                    when {
                        trimmed.startsWith("[Interface]") -> currentSection = "Interface"
                        trimmed.startsWith("[Peer]") -> currentSection = "Peer"
                        trimmed.startsWith("PrivateKey = ") && currentSection == "Interface" -> 
                            privateKey = trimmed.substringAfter("PrivateKey = ")
                        trimmed.startsWith("PublicKey = ") && currentSection == "Peer" -> 
                            publicKey = trimmed.substringAfter("PublicKey = ")
                        trimmed.startsWith("PresharedKey = ") -> 
                            presharedKey = trimmed.substringAfter("PresharedKey = ")
                        trimmed.startsWith("Endpoint = ") && currentSection == "Peer" -> 
                            endpoint = trimmed.substringAfter("Endpoint = ")
                        trimmed.startsWith("AllowedIPs = ") && currentSection == "Peer" -> 
                            allowedIPs = trimmed.substringAfter("AllowedIPs = ")
                        trimmed.startsWith("DNS = ") && currentSection == "Interface" -> 
                            dnsServers.addAll(trimmed.substringAfter("DNS = ").split(","))
                    }
                }
                
                if (privateKey.isNotEmpty() && publicKey.isNotEmpty() && endpoint.isNotEmpty()) {
                    return WireGuardConfig(
                        privateKey = privateKey,
                        publicKey = publicKey,
                        presharedKey = presharedKey,
                        endpoint = endpoint,
                        allowedIPs = allowedIPs,
                        dnsServers = dnsServers
                    )
                }
            } catch (e: Exception) {
                return null
            }
            return null
        }
    }
}
