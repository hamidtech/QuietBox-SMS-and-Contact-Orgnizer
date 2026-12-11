package com.example.ui.components

import com.example.domain.VerificationCode

internal enum class ChatContentFilter(val label: String) {
    ALL("All content"), LINKS("Links"), PHONE("Phone numbers"), OTP("Verification codes");

    fun matches(body: String): Boolean = when (this) {
        ALL -> true
        LINKS -> smsBodyLinks(body).any { it.uri.scheme in setOf("http", "https", "mailto", "geo") }
        PHONE -> smsBodyLinks(body).any { it.uri.scheme == "tel" }
        OTP -> VerificationCode.find(body) != null
    }
}
