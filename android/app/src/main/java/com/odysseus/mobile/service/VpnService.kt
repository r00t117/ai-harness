package com.odysseus.mobile.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.odysseus.mobile.MainActivity
import com.odysseus.mobile.R
import com.odysseus.mobile.vpn.WireGuardConfig

class VpnService : Service() {
    
    private var vpnInterface: ParcelFileDescriptor? = null
    private val CHANNEL_ID = "VPN_CHANNEL"
    private val NOTIFICATION_ID = 1
    
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val config = intent?.getSerializableExtra("config") as? WireGuardConfig
        
        if (config != null) {
            startVpn(config)
            startForeground(NOTIFICATION_ID, createNotification(config))
        }
        
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
    
    override fun onDestroy() {
        super.onDestroy()
        vpnInterface?.close()
    }
    
    private fun startVpn(config: WireGuardConfig) {
        // In a real implementation, you would use WireGuard's native library
        // This is a placeholder for the actual VPN implementation
        try {
            val builder = android.net.VpnService.Builder()
                .setSession("Odysseus VPN")
                .addAddress("10.0.0.2", 24)
                .addRoute("0.0.0.0", 0)
                .setMtu(1500)
            
            config.dnsServers.forEach { dns ->
                builder.addDnsServer(dns)
            }
            
            vpnInterface = builder.establish()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "VPN Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "VPN connection status"
        }
        
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
    
    private fun createNotification(config: WireGuardConfig): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Odysseus VPN Connected")
            .setContentText("Connected to ${config.endpoint}")
            .setSmallIcon(R.drawable.ic_vpn)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
}
