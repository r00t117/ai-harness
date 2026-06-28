package com.odysseus.mobile.security

import okhttp3.CertificatePinner
import okhttp3.OkHttpClient

object CertificatePinner {
    
    fun applyCertificatePinning(
        builder: OkHttpClient.Builder,
        host: String,
        pins: List<String>
    ): OkHttpClient.Builder {
        val certificatePinner = CertificatePinner.Builder()
            .add(host, *pins.toTypedArray())
            .build()
        
        return builder.certificatePinner(certificatePinner)
    }
    
    fun disableCertificatePinning(builder: OkHttpClient.Builder): OkHttpClient.Builder {
        return builder.certificatePinner(CertificatePinner.DEFAULT)
    }
}
