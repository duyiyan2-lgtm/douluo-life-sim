package com.douluo.lifesim

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.douluo.lifesim.data.AppSettings
import com.douluo.lifesim.data.ChatMessage
import com.douluo.lifesim.data.LlmClient
import com.douluo.lifesim.data.LlmProvider
import com.douluo.lifesim.data.OPENING_TEXT
import com.douluo.lifesim.data.Role
import com.douluo.lifesim.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class UiState(
    val settings: AppSettings = AppSettings(),
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val streaming: Boolean = false,
    val error: String? = null,
    val showSettings: Boolean = false,
    val toast: String? = null,
    val lastSnapshot: String = "",
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val client = LlmClient()
    private val systemPrompt: String by lazy {
        app.assets.open("system_prompt.txt").bufferedReader().use { it.readText() }
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    init {
        val saved = store.loadMessages()
        val messages = if (saved.isEmpty()) listOf(opening()) else saved
        val settings = store.load()
        _state.value = UiState(
            settings = settings,
            messages = messages,
            showSettings = settings.apiKey.isBlank(),
            lastSnapshot = store.lastSnapshot(),
        )
    }

    fun updateDraft(text: String) = _state.update { it.copy(draft = text) }

    fun consumeToast() = _state.update { it.copy(toast = null) }

    fun consumeError() = _state.update { it.copy(error = null) }

    fun toggleSettings(open: Boolean) = _state.update { it.copy(showSettings = open) }

    fun updateSettings(settings: AppSettings) {
        val normalized = if (settings.model !in settings.provider.models) {
            settings.copy(model = settings.provider.defaultModel)
        } else settings
        store.save(normalized)
        _state.update { it.copy(settings = normalized) }
    }

    fun switchProvider(id: String) {
        val p = LlmProvider.of(id)
        updateSettings(_state.value.settings.copy(providerId = p.id, model = p.defaultModel))
    }

    fun send(text: String = _state.value.draft) {
        val content = text.trim()
        if (content.isEmpty() || _state.value.streaming) return
        if (_state.value.settings.apiKey.isBlank()) {
            _state.update { it.copy(showSettings = true, error = "先填写 API Key") }
            return
        }
        val user = ChatMessage(id = newId(), role = Role.User, raw = content)
        val history = _state.value.messages + user
        persist(history)
        _state.update {
            it.copy(
                messages = history,
                draft = "",
                streaming = true,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                val reply = withContext(Dispatchers.IO) {
                    client.streamChat(
                        settings = _state.value.settings,
                        systemPrompt = systemPrompt,
                        history = history,
                    ) { partial ->
                        _state.update { s ->
                            val withoutDraft = s.messages.filterNot { it.id == STREAM_ID }
                            s.copy(
                                messages = withoutDraft + ChatMessage(
                                    id = STREAM_ID,
                                    role = Role.Assistant,
                                    raw = partial,
                                ),
                            )
                        }
                    }
                }
                val finalMsg = ChatMessage(id = newId(), role = Role.Assistant, raw = reply)
                val withoutDraft = _state.value.messages.filterNot { it.id == STREAM_ID }
                val next = withoutDraft + finalMsg
                persist(next)
                maybeStoreSnapshot(reply)
                _state.update { it.copy(messages = next, streaming = false) }
            } catch (e: Exception) {
                val cleaned = _state.value.messages.filterNot { it.id == STREAM_ID }
                persist(cleaned)
                _state.update {
                    it.copy(
                        messages = cleaned,
                        streaming = false,
                        error = e.message ?: "发送失败",
                    )
                }
            }
        }
    }

    fun newGame() {
        val messages = listOf(opening())
        persist(messages)
        _state.update { it.copy(messages = messages, draft = "", error = null) }
    }

    fun restoreSnapshot(snapshot: String) {
        val text = snapshot.trim()
        if (text.isEmpty()) return
        store.saveSnapshot(text)
        _state.update { it.copy(lastSnapshot = text) }
        send("读取存档\n\n$text")
    }

    private fun maybeStoreSnapshot(reply: String) {
        val start = reply.indexOf("=== 斗罗大陆人生模拟器")
        val end = reply.indexOf("=== 存档结束 ===")
        if (start >= 0 && end > start) {
            val snap = reply.substring(start, end + "=== 存档结束 ===".length)
            store.saveSnapshot(snap)
            _state.update { it.copy(lastSnapshot = snap, toast = "存档已写入本地") }
        }
    }

    private fun persist(messages: List<ChatMessage>) = store.saveMessages(messages)

    private fun opening() = ChatMessage(id = "opening", role = Role.Assistant, raw = OPENING_TEXT)

    private fun newId() = UUID.randomUUID().toString()

    companion object {
        private const val STREAM_ID = "streaming"
    }
}
