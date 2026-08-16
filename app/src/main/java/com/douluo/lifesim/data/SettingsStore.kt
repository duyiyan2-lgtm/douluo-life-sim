package com.douluo.lifesim.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("douluo_settings", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): AppSettings = AppSettings(
        providerId = prefs.getString("providerId", LlmProvider.SpaceXAI.id) ?: LlmProvider.SpaceXAI.id,
        apiKey = prefs.getString("apiKey", "") ?: "",
        model = prefs.getString("model", LlmProvider.SpaceXAI.defaultModel)
            ?: LlmProvider.SpaceXAI.defaultModel,
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString("providerId", settings.providerId)
            .putString("apiKey", settings.apiKey)
            .putString("model", settings.model)
            .apply()
    }

    fun loadMessages(): List<ChatMessage> {
        val raw = prefs.getString("messages", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<ChatMessage>>(raw) }.getOrDefault(emptyList())
    }

    fun saveMessages(messages: List<ChatMessage>) {
        prefs.edit().putString("messages", json.encodeToString(messages)).apply()
    }

    fun lastSnapshot(): String = prefs.getString("snapshot", "") ?: ""

    fun saveSnapshot(text: String) {
        prefs.edit().putString("snapshot", text).apply()
    }
}
