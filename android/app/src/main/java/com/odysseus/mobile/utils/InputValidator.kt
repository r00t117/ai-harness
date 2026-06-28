package com.odysseus.mobile.utils

import java.net.InetAddress
import java.util.regex.Pattern

object InputValidator {
    
    private val IP_ADDRESS_PATTERN = Pattern.compile(
        "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$"
    )
    
    private val HOSTNAME_PATTERN = Pattern.compile(
        "^([a-zA-Z0-9]|[a-zA-Z0-9][a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])(\\.([a-zA-Z0-9]|[a-zA-Z0-9][a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9]))*$"
    )
    
    fun isValidHost(host: String): Boolean {
        if (host.isBlank()) return false
        if (host == "localhost") return true
        
        // Check if it's an IP address
        if (IP_ADDRESS_PATTERN.matcher(host).matches()) return true
        
        // Check if it's a valid hostname
        if (HOSTNAME_PATTERN.matcher(host).matches()) return true
        
        return false
    }
    
    fun isValidPort(port: Int): Boolean {
        return port in 1..65535
    }
    
    fun isValidPort(portString: String): Boolean {
        return try {
            val port = portString.toInt()
            isValidPort(port)
        } catch (e: NumberFormatException) {
            false
        }
    }
    
    fun isValidApiKey(apiKey: String): Boolean {
        // API keys can vary in format, so we just check basic constraints
        return apiKey.length <= 500 && apiKey.none { it.isISOControl() }
    }
    
    fun isValidMessage(message: String): Boolean {
        return message.isNotBlank() && message.length <= 10000
    }
    
    fun isValidWireGuardConfig(config: String): Boolean {
        if (config.isBlank()) return false
        
        val wgKey = Regex("^[A-Za-z0-9+/]{43}=$")
        val wgEndpoint = Regex("^[^:]+:\\d{1,5}$")
        
        val kv = config.lineSequence()
            .map { it.substringBefore('#').trim() }
            .filter { '=' in it && !it.startsWith("[") }
            .associate { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
        
        val privOk = kv["PrivateKey"]?.let { wgKey.matches(it) } == true
        val pubOk = kv["PublicKey"]?.let { wgKey.matches(it) } == true
        val epOk = kv["Endpoint"]?.let { wgEndpoint.matches(it) } == true
        
        return privOk && pubOk && epOk
    }
    
    fun sanitizeInput(input: String): String {
        // For chat content, we don't want to strip characters like <, >, &, "
        // which are legitimate in code snippets and shell commands.
        // Just trim whitespace and limit length.
        return input.trim().take(10000)
    }
    
    fun validateHost(host: String): ValidationResult {
        return when {
            host.isBlank() -> ValidationResult(false, "Host cannot be empty")
            !isValidHost(host) -> ValidationResult(false, "Invalid host address. Use IP address or hostname.")
            else -> ValidationResult(true)
        }
    }
    
    fun validatePort(port: Int): ValidationResult {
        return when {
            !isValidPort(port) -> ValidationResult(false, "Port must be between 1 and 65535")
            else -> ValidationResult(true)
        }
    }
    
    fun validatePort(portString: String): ValidationResult {
        return when {
            portString.isBlank() -> ValidationResult(false, "Port cannot be empty")
            !isValidPort(portString) -> ValidationResult(false, "Invalid port number")
            else -> ValidationResult(true)
        }
    }
    
    fun validateApiKey(apiKey: String): ValidationResult {
        return when {
            !isValidApiKey(apiKey) -> ValidationResult(false, "API key contains invalid characters or is too long")
            else -> ValidationResult(true)
        }
    }
}

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String = ""
)
