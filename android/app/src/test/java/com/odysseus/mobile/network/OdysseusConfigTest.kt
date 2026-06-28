package com.odysseus.mobile.network

import org.junit.Assert.*
import org.junit.Test

class OdysseusConfigTest {
    
    @Test
    fun `default config has correct default values`() {
        val config = OdysseusConfig()
        
        assertEquals("127.0.0.1", config.host)
        assertEquals(7000, config.port)
        assertEquals("", config.apiKey)
        assertFalse(config.useHttps)
        assertFalse(config.useVpn)
    }
    
    @Test
    fun `config with custom values stores them correctly`() {
        val config = OdysseusConfig(
            host = "192.168.1.100",
            port = 8080,
            apiKey = "test-key",
            useHttps = true,
            useVpn = true
        )
        
        assertEquals("192.168.1.100", config.host)
        assertEquals(8080, config.port)
        assertEquals("test-key", config.apiKey)
        assertTrue(config.useHttps)
        assertTrue(config.useVpn)
    }
    
    @Test
    fun `config copy with changes works correctly`() {
        val original = OdysseusConfig()
        val modified = original.copy(host = "192.168.1.1", port = 9000)
        
        assertEquals("127.0.0.1", original.host)
        assertEquals(7000, original.port)
        assertEquals("192.168.1.1", modified.host)
        assertEquals(9000, modified.port)
    }
}
