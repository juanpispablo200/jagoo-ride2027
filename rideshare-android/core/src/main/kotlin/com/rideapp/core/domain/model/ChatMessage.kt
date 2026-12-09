package com.rideapp.core.domain.model

data class ChatMessage(
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
)
