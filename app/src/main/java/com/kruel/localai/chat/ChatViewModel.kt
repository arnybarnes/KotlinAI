package com.kruel.localai.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kruel.localai.mlc.MlcChatClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val status: String = "Preparing model…",
    val isSending: Boolean = false,
    val isModelLoading: Boolean = true,
    val activeModel: ModelConfig = ModelLibrary.default,
    val lastError: String? = null,
    val installedModelPath: String? = null
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val chatClient = MlcChatClient(application, ModelLibrary.default)

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { prepareModel() }
    }

    fun updateInput(value: String) {
        _uiState.value = _uiState.value.copy(input = value)
    }

    fun retryModelInstall() {
        viewModelScope.launch { prepareModel() }
    }

    private suspend fun prepareModel() {
        _uiState.value = _uiState.value.copy(
            isModelLoading = true,
            status = "Installing ${ModelLibrary.default.displayName}…",
            lastError = null
        )

        try {
            val path = chatClient.prepareModel()
            _uiState.value = _uiState.value.copy(
                isModelLoading = false,
                status = "Ready • ${ModelLibrary.default.displayName}",
                installedModelPath = path.absolutePath
            )
        } catch (t: Throwable) {
            _uiState.value = _uiState.value.copy(
                isModelLoading = false,
                status = "Model install failed",
                lastError = t.message
            )
        }
    }

    fun sendMessage() {
        val text = _uiState.value.input.trim()
        if (text.isEmpty() || _uiState.value.isSending) return

        val userMessage = ChatMessage(sender = Sender.User, text = text)
        val pendingAssistant = ChatMessage(sender = Sender.Assistant, text = "")

        _uiState.value = _uiState.value.copy(
            input = "",
            messages = _uiState.value.messages + userMessage + pendingAssistant,
            isSending = true,
            status = "Thinking…",
            lastError = null
        )

        viewModelScope.launch {
            chatClient
                .streamReply(_uiState.value.messages)
                .onEach { token ->
                    appendAssistantToken(token)
                }
                .catch { t ->
                    _uiState.value = _uiState.value.copy(
                        status = "Error",
                        lastError = t.message,
                        isSending = false
                    )
                }
                .onCompletion { cause ->
                    if (cause == null && _uiState.value.lastError == null) {
                        _uiState.value = _uiState.value.copy(
                            isSending = false,
                            status = "Ready"
                        )
                    }
                }
                .collect { /* onEach already handles tokens */ }
        }
    }

    private fun appendAssistantToken(token: String) {
        val currentMessages = _uiState.value.messages.toMutableList()
        val lastIndex = currentMessages.indexOfLast { it.sender == Sender.Assistant }
        if (lastIndex == -1) return
        val updated = currentMessages[lastIndex].copy(text = currentMessages[lastIndex].text + token)
        currentMessages[lastIndex] = updated
        _uiState.value = _uiState.value.copy(messages = currentMessages)
    }
}
