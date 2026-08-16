package com.douluo.lifesim.data

import kotlinx.serialization.Serializable

@Serializable
enum class Role { User, Assistant }

data class Choice(
    val label: String,
    val cost: String? = null,
)

sealed class ContentBlock {
    data class Narration(val text: String) : ContentBlock()
    data class Dialogue(val speaker: String, val text: String) : ContentBlock()
    data class Panel(val title: String, val tables: List<MdTable>) : ContentBlock()
    data class Notice(val text: String) : ContentBlock()
    data class Choices(val items: List<Choice>) : ContentBlock()
}

data class MdTable(
    val caption: String? = null,
    val headers: List<String>,
    val rows: List<List<String>>,
)

@Serializable
data class ChatMessage(
    val id: String,
    val role: Role,
    val raw: String,
)

data class LlmProvider(
    val id: String,
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val models: List<String>,
    val keyHint: String,
) {
    companion object {
        val SpaceXAI = LlmProvider(
            id = "xai",
            label = "SpaceXAI",
            baseUrl = "https://api.x.ai/v1",
            defaultModel = "grok-4.5",
            models = listOf("grok-4.5", "grok-4.6", "grok-3"),
            keyHint = "在 console.x.ai 创建 XAI_API_KEY",
        )
        val DeepSeek = LlmProvider(
            id = "deepseek",
            label = "DeepSeek",
            baseUrl = "https://api.deepseek.com",
            defaultModel = "deepseek-chat",
            models = listOf("deepseek-chat", "deepseek-reasoner"),
            keyHint = "在 platform.deepseek.com 创建 API Key",
        )

        val all = listOf(SpaceXAI, DeepSeek)

        fun of(id: String): LlmProvider = all.find { it.id == id } ?: SpaceXAI
    }
}

data class AppSettings(
    val providerId: String = LlmProvider.SpaceXAI.id,
    val apiKey: String = "",
    val model: String = LlmProvider.SpaceXAI.defaultModel,
) {
    val provider: LlmProvider get() = LlmProvider.of(providerId)
}

val OPENING_TEXT = """
你好。
你是来史莱克学院报考的新生。
招生测试的棚子前，队伍排得很长。排在你前面的蓝衣少年，手里攥着一株普通的蓝银草；他身边的少女踮着脚，朝队伍最前头张望。
轮到你了。考官把测试水晶推到你面前：
> **考官：** 报上名字。然后，把手放上去。
（请先输入你的名字。若你已有想要的武魂，一并告诉我；否则水晶将替你随机觉醒。）
""".trimIndent()

val PANEL_ACTIONS = listOf("武魂", "任务", "地图", "背包", "拍卖行", "提示")
