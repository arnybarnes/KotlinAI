package com.kruel.localai.chat

data class ModelConfig(
    val id: String,
    val displayName: String,
    val assetSubDir: String,
    val description: String,
    val defaultSystemPrompt: String = ""
)

object ModelLibrary {
    val default = ModelConfig(
        id = "tinyllama-1.1b-chat-v1.0-q4f16_1",
        displayName = "TinyLlama 1.1B Chat (q4f16_1)",
        assetSubDir = "tinyllama-1.1b-chat-v1.0-q4f16_1",
        description = "Very small 1.1B model for fastest install/run; swap with any other packaged artifact.",
        defaultSystemPrompt = "You are a concise mobile assistant. Keep replies short and clear."
    )

    val all = listOf(default)
}
