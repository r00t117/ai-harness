package com.odysseus.mobile.utils

import org.junit.Assert.*
import org.junit.Test

class InputValidatorTest {
    
    @Test
    fun `isValidHost returns true for valid IP addresses`() {
        assertTrue(InputValidator.isValidHost("192.168.1.1"))
        assertTrue(InputValidator.isValidHost("10.0.0.1"))
        assertTrue(InputValidator.isValidHost("127.0.0.1"))
    }
    
    @Test
    fun `isValidHost returns true for localhost`() {
        assertTrue(InputValidator.isValidHost("localhost"))
    }
    
    @Test
    fun `isValidHost returns false for invalid IP addresses`() {
        assertFalse(InputValidator.isValidHost("256.1.1.1"))
        assertFalse(InputValidator.isValidHost("192.168.1"))
        assertFalse(InputValidator.isValidHost("192.168.1.1.1"))
    }
    
    @Test
    fun `isValidHost returns false for blank input`() {
        assertFalse(InputValidator.isValidHost(""))
        assertFalse(InputValidator.isValidHost("   "))
    }
    
    @Test
    fun `isValidPort returns true for valid ports`() {
        assertTrue(InputValidator.isValidPort(1))
        assertTrue(InputValidator.isValidPort(80))
        assertTrue(InputValidator.isValidPort(443))
        assertTrue(InputValidator.isValidPort(7000))
        assertTrue(InputValidator.isValidPort(65535))
    }
    
    @Test
    fun `isValidPort returns false for invalid ports`() {
        assertFalse(InputValidator.isValidPort(0))
        assertFalse(InputValidator.isValidPort(-1))
        assertFalse(InputValidator.isValidPort(65536))
    }
    
    @Test
    fun `isValidPortString returns true for valid port strings`() {
        assertTrue(InputValidator.isValidPort("80"))
        assertTrue(InputValidator.isValidPort("7000"))
    }
    
    @Test
    fun `isValidPortString returns false for invalid port strings`() {
        assertFalse(InputValidator.isValidPort("abc"))
        assertFalse(InputValidator.isValidPort(""))
        assertFalse(InputValidator.isValidPort("70000"))
    }
    
    @Test
    fun `isValidApiKey returns true for valid API keys`() {
        assertTrue(InputValidator.isValidApiKey("test-api-key-123"))
        assertTrue(InputValidator.isValidApiKey(""))
    }
    
    @Test
    fun `isValidApiKey returns false for too long API keys`() {
        assertFalse(InputValidator.isValidApiKey("a".repeat(501)))
    }
    
    @Test
    fun `isValidMessage returns true for valid messages`() {
        assertTrue(InputValidator.isValidMessage("Hello"))
        assertTrue(InputValidator.isValidMessage("a".repeat(10000)))
    }
    
    @Test
    fun `isValidMessage returns false for blank or too long messages`() {
        assertFalse(InputValidator.isValidMessage(""))
        assertFalse(InputValidator.isValidMessage("   "))
        assertFalse(InputValidator.isValidMessage("a".repeat(10001)))
    }
    
    @Test
    fun `isValidWireGuardConfig returns true for valid config`() {
        val validConfig = """
            [Interface]
            PrivateKey = testkey
            Address = 10.0.0.2/24
            
            [Peer]
            PublicKey = testpubkey
            Endpoint = 192.168.1.1:51820
            AllowedIPs = 0.0.0.0/0
        """.trimIndent()
        
        assertTrue(InputValidator.isValidWireGuardConfig(validConfig))
    }
    
    @Test
    fun `isValidWireGuardConfig returns false for invalid config`() {
        assertFalse(InputValidator.isValidWireGuardConfig(""))
        assertFalse(InputValidator.isValidWireGuardConfig("invalid config"))
    }
    
    @Test
    fun `sanitizeInput removes dangerous characters`() {
        val input = "<script>alert('xss')</script>"
        val sanitized = InputValidator.sanitizeInput(input)
        assertFalse(sanitized.contains("<"))
        assertFalse(sanitized.contains(">"))
    }
    
    @Test
    fun `sanitizeInput limits length`() {
        val longInput = "a".repeat(2000)
        val sanitized = InputValidator.sanitizeInput(longInput)
        assertTrue(sanitized.length <= 1000)
    }
    
    @Test
    fun `validateHost returns error for invalid host`() {
        val result = InputValidator.validateHost("")
        assertFalse(result.isValid)
        assertTrue(result.errorMessage.isNotEmpty())
    }
    
    @Test
    fun `validatePort returns error for invalid port`() {
        val result = InputValidator.validatePort(0)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage.isNotEmpty())
    }
}
