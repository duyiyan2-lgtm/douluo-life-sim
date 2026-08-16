package com.douluo.lifesim.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class LlmClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    fun streamChat(
        settings: AppSettings,
        systemPrompt: String,
        history: List<ChatMessage>,
        onDelta: (String) -> Unit,
    ): String {
        if (settings.apiKey.isBlank()) {
            throw IllegalStateException("还没有填写 API Key")
        }
        val provider = settings.provider
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(48).forEach { msg ->
                val role = if (msg.role == Role.User) "user" else "assistant"
                put(JSONObject().put("role", role).put("content", msg.raw))
            }
        }
        val body = JSONObject()
            .put("model", settings.model.ifBlank { provider.defaultModel })
            .put("stream", true)
            .put("temperature", 0.85)
            .put("messages", messages)
            .toString()

        val request = Request.Builder()
            .url(provider.baseUrl.trimEnd('/') + "/chat/completions")
            .addHeader("Authorization", "Bearer ${settings.apiKey.trim()}")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val err = response.body?.string().orEmpty()
                throw IllegalStateException(humanError(response.code, err))
            }
            val source = response.body?.source() ?: throw IllegalStateException("空响应")
            val acc = StringBuilder()
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (line.isBlank()) continue
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") break
                val piece = extractDelta(data)
                if (piece.isNotEmpty()) {
                    acc.append(piece)
                    onDelta(acc.toString())
                }
            }
            if (acc.isEmpty()) throw IllegalStateException("模型没有返回内容")
            return acc.toString()
        }
    }

    private fun extractDelta(data: String): String {
        return runCatching {
            val root = json.parseToJsonElement(data).jsonObject
            val choices = root["choices"]?.jsonArray ?: return ""
            if (choices.isEmpty()) return ""
            val delta = choices[0].jsonObject["delta"]?.jsonObject ?: return ""
            delta["content"]?.jsonPrimitive?.content ?: ""
        }.getOrDefault("")
    }

    private fun humanError(code: Int, body: String): String {
        val lower = body.lowercase()
        return when {
            code == 401 || lower.contains("invalid api key") || lower.contains("unauthorized") ->
                "API Key 无效，请到设置里检查"
            code == 429 || lower.contains("rate") ->
                "请求太频繁或额度不足，稍后再试"
            code == 402 || lower.contains("credit") || lower.contains("balance") ->
                "账户余额不足"
            else -> "请求失败（$code）${body.take(120)}"
        }
    }
}
