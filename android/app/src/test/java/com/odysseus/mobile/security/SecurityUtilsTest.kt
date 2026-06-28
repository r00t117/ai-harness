package com.odysseus.mobile.security

import org.junit.Assert.*
import org.junit.Test
import javax.crypto.SecretKey

class SecurityUtilsTest {
    
    @Test
    fun `generateAESKey creates valid key`() {
        val key = SecurityUtils.generateAESKey()
        assertNotNull(key)
        assertEquals("AES", key.algorithm)
        assertEquals(256, key.encoded.size * 8)
    }
    
    @Test
    fun `encrypt and decrypt are reversible`() {
        val key = SecurityUtils.generateAESKey()
        val original = "Test message"
        
        val encrypted = SecurityUtils.encrypt(original, key)
        val decrypted = SecurityUtils.decrypt(encrypted, key)
        
        assertEquals(original, decrypted)
    }
    
    @Test
    fun `encrypt produces different output for same input`() {
        val key = SecurityUtils.generateAESKey()
        val original = "Test message"
        
        val encrypted1 = SecurityUtils.encrypt(original, key)
        val encrypted2 = SecurityUtils.encrypt(original, key)
        
        assertNotEquals(encrypted1, encrypted2) // Due to random IV
    }
    
    @Test
    fun `hashString produces consistent output`() {
        val input = "Test input"
        val hash1 = SecurityUtils.hashString(input)
        val hash2 = SecurityUtils.hashString(input)
        
        assertEquals(hash1, hash2)
    }
    
    @Test
    fun `hashString produces different output for different inputs`() {
        val hash1 = SecurityUtils.hashString("input1")
        val hash2 = SecurityUtils.hashString("input2")
        
        assertNotEquals(hash1, hash2)
    }
    
    @Test
    fun `isValidUrl returns true for valid URLs`() {
        assertTrue(SecurityUtils.isValidUrl("http://example.com"))
        assertTrue(SecurityUtils.isValidUrl("https://example.com"))
        assertTrue(SecurityUtils.isValidUrl("http://192.168.1.1:7000"))
    }
    
    @Test
    fun `isValidUrl returns false for invalid URLs`() {
        assertFalse(SecurityUtils.isValidUrl("ftp://example.com"))
        assertFalse(SecurityUtils.isValidUrl("not a url"))
        assertFalse(SecurityUtils.isValidUrl(""))
    }
    
    @Test
    fun `isValidPort returns true for valid ports`() {
        assertTrue(SecurityUtils.isValidPort(80))
        assertTrue(SecurityUtils.isValidPort(443))
        assertTrue(SecurityUtils.isValidPort(65535))
    }
    
    @Test
    fun `isValidPort returns false for invalid ports`() {
        assertFalse(SecurityUtils.isValidPort(0))
        assertFalse(SecurityUtils.isValidPort(-1))
        assertFalse(SecurityUtils.isValidPort(65536))
    }
    
    @Test
    fun `sanitizeInput removes dangerous characters`() {
        val input = "<script>alert('xss')</script>"
        val sanitized = SecurityUtils.sanitizeInput(input)
        
        assertFalse(sanitized.contains("<"))
        assertFalse(sanitized.contains(">"))
        assertFalse(sanitized.contains("\""))
        assertFalse(sanitized.contains("'"))
        assertFalse(sanitized.contains("&"))
    }
    
    @Test
    fun `sanitizeInput limits length`() {
        val longInput = "a".repeat(2000)
        val sanitized = SecurityUtils.sanitizeInput(longInput)
        
        assertTrue(sanitized.length <= 1000)
    }
}
