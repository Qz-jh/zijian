package zijian.app.data

import android.content.Context

data class AiSettings(
    val baseUrl: String = "https://api.deepseek.com",
    val apiKey: String = "",
    val model: String = "deepseek-chat"
) {
    val isConfigured: Boolean get() = apiKey.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank()
}

data class AiPreset(val label: String, val baseUrl: String, val model: String)

object AiPresets {
    val all = listOf(
        AiPreset("DeepSeek", "https://api.deepseek.com", "deepseek-chat"),
        AiPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        AiPreset("Kimi", "https://api.moonshot.cn/v1", "moonshot-v1-8k"),
        AiPreset("智谱GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
        AiPreset("通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
        AiPreset("硅基流动", "https://api.siliconflow.cn/v1", "deepseek-ai/DeepSeek-V3")
    )
}

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zijian_ai", Context.MODE_PRIVATE)

    fun load(): AiSettings = AiSettings(
        baseUrl = prefs.getString("base_url", "https://api.deepseek.com") ?: "https://api.deepseek.com",
        apiKey = prefs.getString("api_key", "") ?: "",
        model = prefs.getString("model", "deepseek-chat") ?: "deepseek-chat"
    )

    fun save(settings: AiSettings) {
        prefs.edit()
            .putString("base_url", settings.baseUrl.trim())
            .putString("api_key", settings.apiKey.trim())
            .putString("model", settings.model.trim())
            .apply()
    }
}

class CardStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zijian_card", Context.MODE_PRIVATE)

    fun loadStyleRaw(): String? = prefs.getString("style", null)
    fun loadText(): String = prefs.getString("text", "") ?: ""
    fun loadSignature(): String = prefs.getString("signature", "") ?: ""
    fun loadShowDate(): Boolean = prefs.getBoolean("show_date", false)
    fun loadLunarDate(): Boolean = prefs.getBoolean("lunar_date", false)
    fun loadCharStylesRaw(): String = prefs.getString("char_styles", "") ?: ""
    fun loadThemeMode(): String = prefs.getString("theme_mode", "FOLLOW") ?: "FOLLOW"

    fun save(
        styleRaw: String,
        text: String,
        signature: String,
        showDate: Boolean,
        lunarDate: Boolean,
        charStylesRaw: String,
        themeMode: String
    ) {
        prefs.edit()
            .putString("style", styleRaw)
            .putString("text", text)
            .putString("signature", signature)
            .putBoolean("show_date", showDate)
            .putBoolean("lunar_date", lunarDate)
            .putString("char_styles", charStylesRaw)
            .putString("theme_mode", themeMode)
            .apply()
    }
}