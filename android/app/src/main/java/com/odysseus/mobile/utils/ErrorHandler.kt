package com.odysseus.mobile.utils

import android.util.Log
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class AppError(
    val message: String,
    val cause: Throwable? = null
) {
    class NetworkError(message: String, cause: Throwable? = null) : AppError(message, cause)
    class ValidationError(message: String) : AppError(message)
    class ConfigurationError(message: String) : AppError(message)
    class VpnError(message: String, cause: Throwable? = null) : AppError(message, cause)
    class UnknownError(message: String, cause: Throwable? = null) : AppError(message, cause)
}

object ErrorHandler {
    
    private const val TAG = "ErrorHandler"
    
    fun handleException(exception: Throwable): AppError {
        return when (exception) {
            is UnknownHostException -> {
                Log.w(TAG, "Network: Unknown host", exception)
                AppError.NetworkError(
                    "Unable to reach server. Please check your network connection and server address.",
                    exception
                )
            }
            is SocketTimeoutException -> {
                Log.w(TAG, "Network: Connection timeout", exception)
                AppError.NetworkError(
                    "Connection timed out. Please check your network and try again.",
                    exception
                )
            }
            is IOException -> {
                Log.w(TAG, "Network: IO error", exception)
                AppError.NetworkError(
                    "A network error occurred. Please check your connection.",
                    exception
                )
            }
            is IllegalArgumentException -> {
                Log.w(TAG, "Validation: Invalid argument", exception)
                AppError.ValidationError(
                    exception.message ?: "Invalid input provided"
                )
            }
            is SecurityException -> {
                Log.e(TAG, "Security: Security exception", exception)
                AppError.ConfigurationError(
                    "A security error occurred. Please check your permissions."
                )
            }
            else -> {
                Log.e(TAG, "Unexpected error", exception)
                AppError.UnknownError(
                    "An unexpected error occurred. Please try again.",
                    exception
                )
            }
        }
    }
    
    fun shouldRetry(error: AppError): Boolean {
        return when (error) {
            is AppError.NetworkError -> true
            is AppError.VpnError -> true
            else -> false
        }
    }
}
