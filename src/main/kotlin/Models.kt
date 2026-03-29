package com.chat

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val sender: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class TokenRegistration(
    val userId: String,
    val token: String
)
