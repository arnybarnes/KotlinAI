package com.kruel.localai.chat

import java.util.UUID

enum class Sender {
    User,
    Assistant,
    System
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)
