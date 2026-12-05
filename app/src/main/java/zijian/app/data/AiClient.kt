package zijian.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiClient {

    suspend fun polish(settings: AiSettings, text: String): Result<String> =
        chat(
            settings,
            system = "你是文字编辑助手。请润色用户给出的文字，使其更凝练优美、适合印在文字卡片上：" +
                "保持原意与原语言，不改变人称与事实，可调整措辞与断行。保留原有换行结构。" +
                "只输出润色后的文字本身，不要任何解释、引号或标题。",
            user = text,
            temperature = 0.7
        )

    suspend fun create(settings: AiSettings, keywords: String): Result<String> =
        chat(
            settings,
            system = "你是短句创作助手。根据用户给出的关键词或心境，创作适合印在明信片上的中文短句：" +
                "2 至 4 行，总字数不超过 60 字，意境优美凝练，可用换行分节。" +
                "只输出短句本身，不要任何解释、引号或标题。",
            user = keywords,
            temperature = 0.95
        )

    suspend fun designTheme(settings: AiSettings, mood: String): Result<String> =
        chat(
            settings,
            system = "你是视觉设计师。根据用户描述的氛围，为文字卡片设计配色与风格，" +
                "只输出一个 JSON 对象，不要 markdown 代码块、不要解释。字段：" +
                "bg1、bg2、text、sub、accent（均为 #RRGGBB 颜色）；" +
                "background（SOLID/GRADIENT/GLOW/PAPER/DOTS/GRID/STARS/WAVES/MOUNTAINS/FILM 之一）；" +
                "font（SANS/SERIF/KAI/DISPLAY/MONO 之一）；" +
                "vertical（布尔，是否竖排）；" +
                "decorations（数组，元素取自 BORDER/CORNERS/QUOTE/SEAL/DIVIDER/POSTMARK/TAPE，0 到 3 个）。" +
                "务必保证 text 与 bg1 有充足对比度，深色背景配浅色文字，浅色背景配深色文字。",
            user = mood,
            temperature = 0.9
        )

    suspend fun testConnection(settings: AiSettings): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("model", settings.model)
                put("max_tokens", 8)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "user").put("content", "回复 ok 两个字母即可"))
                })
            }
            val code = post(settings, body)
            "连接成功（HTTP $code）"
        }
    }

    private suspend fun chat(
        settings: AiSettings,
        system: String,
        user: String,
        temperature: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(settings.isConfigured) { "请先在设置中配置 AI 接口（API Key）" }
            require(user.isNotBlank()) { "内容不能为空" }
            val body = JSONObject().apply {
                put("model", settings.model)
                put("temperature", temperature)
                put("stream", false)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", system))
                    put(JSONObject().put("role", "user").put("content", user))
                })
            }
            val text = post(settings, body)
            val content = JSONObject(text)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
            if (content.isEmpty()) error("接口返回内容为空")
            content
        }
    }

    /** 返回响应体文本；非 2xx 时抛出带服务端消息的异常。 */
    private fun post(settings: AiSettings, body: JSONObject): String {
        val conn = (URL(normalizeEndpoint(settings.baseUrl)).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 120_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = runCatching {
                    JSONObject(text).getJSONObject("error").getString("message")
                }.getOrNull()
                error("接口返回 $code：${msg ?: text.take(200)}")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun normalizeEndpoint(baseUrl: String): String {
        var url = baseUrl.trim().trimEnd('/')
        if (!url.endsWith("/chat/completions")) url += "/chat/completions"
        return url
    }
}