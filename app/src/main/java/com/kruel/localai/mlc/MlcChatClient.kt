package com.kruel.localai.mlc

import android.content.Context
import com.kruel.localai.chat.ChatMessage
import com.kruel.localai.chat.ModelConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * Thin wrapper that prepares the on-device MLC bundle and surfaces a stream of tokens.
 * The actual invocation of the MLC runtime is intentionally left in one place so we can
 * swap models or runtimes in future versions without rewiring the UI.
 */
class MlcChatClient(
    private val context: Context,
    private val modelConfig: ModelConfig
    // add constructor parameters here (device, maxTokens, etc.) when you need them
) {
    private val installer = MlcModelInstaller(context)

    suspend fun prepareModel(): File = installer.ensureInstalled(modelConfig)

    fun streamReply(messages: List<ChatMessage>): Flow<String> = flow {
        val modelDir = prepareModel()
        val prompt = messages.joinToString(separator = "\n") { message ->
            val prefix = when (message.sender) {
                com.kruel.localai.chat.Sender.User -> "User"
                com.kruel.localai.chat.Sender.Assistant -> "Assistant"
                com.kruel.localai.chat.Sender.System -> "System"
            }
            "$prefix: ${message.text}"
        }

        // TODO: Wire to the MLC runtime once the AAR/so artifacts are dropped into the project.
        // Example shape (subject to your packaged runtime API):
        // val engine = MlcEngine(modelDir)
        // engine.generate(prompt) { token -> emit(token) }

        emit(
            "MLC runtime placeholder. Drop your compiled model in ${modelDir.absolutePath} " +
                "and connect the runtime in MlcChatClient.streamReply(). Prompt:\n$prompt"
        )
    }
}
