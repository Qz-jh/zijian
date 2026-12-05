package zijian.app.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zijian.app.data.AiClient
import zijian.app.data.AiSettings
import zijian.app.data.AiThemeParser
import zijian.app.data.CardStore
import zijian.app.data.SettingsStore
import zijian.app.data.SignatureCard
import zijian.app.data.ThemePresets
import zijian.app.domain.RichAttr
import zijian.app.domain.RichText
import zijian.app.domain.StyleRandomizer
import zijian.app.model.CardContent
import zijian.app.model.CardStyle
import zijian.app.model.ContentCodec
import zijian.app.model.StyleCodec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Screen { EDITOR, SETTINGS }

enum class ThemeMode(val label: String) {
    FOLLOW("跟随系统"),
    LIGHT("浅色"),
    DARK("深色")
}

enum class AiMode(val label: String) {
    POLISH("润色文字"),
    CREATE("灵感创作"),
    THEME("智能配色")
}

sealed interface AiResult {
    data class TextResult(val mode: AiMode, val text: String) : AiResult
    data class ThemeResult(val style: CardStyle, val mood: String) : AiResult
}

@Immutable
data class EditorUiState(
    val screen: Screen = Screen.EDITOR,
    val style: CardStyle = SignatureCard.style,
    val content: CardContent = SignatureCard.content.copy(
        dateText = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(Date())
    ),
    val aiSettings: AiSettings = AiSettings(),
    val aiBusy: Boolean = false,
    val aiError: String? = null,
    val aiResult: AiResult? = null,
    val exporting: Boolean = false,
    val styleEpoch: Int = 0,
    val themeMode: ThemeMode = ThemeMode.FOLLOW,
    val firstLaunch: Boolean = false,
    val message: String? = null
)

class CardViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val cardStore = CardStore(application)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private fun loadInitialState(): EditorUiState {
        val default = EditorUiState()
        val savedRaw = cardStore.loadStyleRaw()
        val style = savedRaw?.let { StyleCodec.decode(it) } ?: default.style
        val content = if (savedRaw == null) {
            default.content
        } else {
            default.content.copy(
                text = cardStore.loadText(),
                signature = cardStore.loadSignature(),
                showDate = cardStore.loadShowDate(),
                lunarDate = cardStore.loadLunarDate(),
                charStyles = ContentCodec.decode(cardStore.loadCharStylesRaw())
            )
        }
        val themeMode = ThemeMode.entries.firstOrNull { it.name == cardStore.loadThemeMode() }
            ?: ThemeMode.FOLLOW
        return default.copy(
            style = style,
            content = content,
            aiSettings = settingsStore.load(),
            themeMode = themeMode,
            firstLaunch = savedRaw == null
        )
    }

    /** 首启彩蛋弹出即消费：落盘当前状态，后续启动不再自动展示。 */
    fun acknowledgeFirstLaunch() {
        if (!_uiState.value.firstLaunch) return
        _uiState.update { it.copy(firstLaunch = false) }
        persist()
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        persist()
    }

    fun updateStyle(transform: (CardStyle) -> CardStyle) {
        _uiState.update { it.copy(style = transform(it.style).copy(presetId = null)) }
        persist()
    }

    fun applyPreset(id: String) {
        val preset = ThemePresets.byId(id) ?: return
        _uiState.update { it.copy(style = preset.style.copy(presetId = preset.id), styleEpoch = it.styleEpoch + 1) }
        persist()
    }

    fun randomize() {
        _uiState.update { it.copy(style = StyleRandomizer.randomize(it.style), styleEpoch = it.styleEpoch + 1) }
        persist()
    }

    fun resetStyle() {
        _uiState.update {
            it.copy(
                style = SignatureCard.style.copy(ratio = it.style.ratio),
                styleEpoch = it.styleEpoch + 1
            )
        }
        persist()
        showMessage("已恢复默认卡片")
    }

    fun updateContent(transform: (CardContent) -> CardContent) {
        _uiState.update { it.copy(content = transform(it.content)) }
        persist()
    }

    /** 文本编辑：逐字样式按公共前后缀跟随移位。 */
    fun updateText(newText: String) {
        updateContent {
            it.copy(
                text = newText,
                charStyles = RichText.remapOnEdit(it.text, newText, it.charStyles)
            )
        }
    }

    fun toggleAttr(range: IntRange?, attr: RichAttr) {
        range ?: return
        updateContent {
            it.copy(charStyles = RichText.toggleAttr(it.charStyles, range.first, range.last + 1, attr))
        }
    }

    fun setCharColor(range: IntRange?, color: Long?) {
        range ?: return
        updateContent {
            it.copy(charStyles = RichText.setColor(it.charStyles, range.first, range.last + 1, color))
        }
    }

    fun setCharHighlight(range: IntRange?, color: Long?) {
        range ?: return
        updateContent {
            it.copy(charStyles = RichText.setHighlight(it.charStyles, range.first, range.last + 1, color))
        }
    }

    fun cycleScale(range: IntRange?) {
        range ?: return
        updateContent {
            val next = RichText.nextScale(it.charStyles, range.first, range.last + 1)
            it.copy(charStyles = RichText.setScale(it.charStyles, range.first, range.last + 1, next))
        }
    }

    fun clearFormatting(range: IntRange?) {
        range ?: return
        updateContent {
            it.copy(charStyles = RichText.clearRange(it.charStyles, range.first, range.last + 1))
        }
    }

    fun setScreen(screen: Screen) {
        _uiState.update { it.copy(screen = screen) }
    }

    fun setExporting(value: Boolean) {
        _uiState.update { it.copy(exporting = value) }
    }

    fun showMessage(text: String) {
        _uiState.update { it.copy(message = text) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun runAi(mode: AiMode, input: String) {
        val state = _uiState.value
        if (state.aiBusy) return
        if (!state.aiSettings.isConfigured) {
            _uiState.update { it.copy(aiError = "尚未配置 API Key，请先前往右上角「设置」") }
            return
        }
        val userText = when (mode) {
            AiMode.POLISH -> state.content.text
            else -> input
        }
        if (userText.isBlank()) {
            _uiState.update { it.copy(aiError = if (mode == AiMode.POLISH) "卡片文字为空，先写点什么吧" else "请输入关键词或描述") }
            return
        }
        _uiState.update { it.copy(aiBusy = true, aiError = null, aiResult = null) }
        viewModelScope.launch {
            val result = when (mode) {
                AiMode.POLISH -> AiClient.polish(state.aiSettings, userText)
                AiMode.CREATE -> AiClient.create(state.aiSettings, userText)
                AiMode.THEME -> AiClient.designTheme(state.aiSettings, userText)
            }
            result.fold(
                onSuccess = { raw ->
                    val parsed = when (mode) {
                        AiMode.THEME -> AiThemeParser.parse(raw, _uiState.value.style)
                            ?.let { AiResult.ThemeResult(it, userText) }
                        else -> AiResult.TextResult(mode, raw)
                    }
                    if (parsed == null) {
                        _uiState.update { it.copy(aiBusy = false, aiError = "AI 返回的配色方案无法解析，请重试") }
                    } else {
                        _uiState.update { it.copy(aiBusy = false, aiResult = parsed) }
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(aiBusy = false, aiError = e.message ?: "请求失败") }
                }
            )
        }
    }

    fun adoptAiResult() {
        val result = _uiState.value.aiResult ?: return
        when (result) {
            is AiResult.TextResult -> updateContent { it.copy(text = result.text, charStyles = emptyMap()) }
            is AiResult.ThemeResult -> {
                _uiState.update { it.copy(style = result.style, styleEpoch = it.styleEpoch + 1) }
                persist()
            }
        }
        _uiState.update { it.copy(aiResult = null) }
        showMessage(if (result is AiResult.ThemeResult) "已应用 AI 配色" else "已采用 AI 文字")
    }

    fun dismissAiResult() {
        _uiState.update { it.copy(aiResult = null) }
    }

    fun clearAiError() {
        _uiState.update { it.copy(aiError = null) }
    }

    fun saveAiSettings(settings: AiSettings) {
        settingsStore.save(settings)
        _uiState.update { it.copy(aiSettings = settingsStore.load()) }
        showMessage("AI 接口设置已保存")
    }

    fun testAiConnection() {
        val settings = _uiState.value.aiSettings
        if (!settings.isConfigured) {
            showMessage("请先填写完整的接口信息")
            return
        }
        _uiState.update { it.copy(aiBusy = true) }
        viewModelScope.launch {
            AiClient.testConnection(settings).fold(
                onSuccess = { msg -> _uiState.update { it.copy(aiBusy = false) }; showMessage(msg) },
                onFailure = { e ->
                    _uiState.update { it.copy(aiBusy = false) }
                    showMessage("连接失败：${e.message}")
                }
            )
        }
    }

    /**
     * 落盘策略：滑杆拖动、逐字输入这类高频编辑每帧都会产生新 state，
     * 原先一次不落地同步写 SharedPreferences 会把主线程卡出掉帧。
     * 这里合并为「静止 350ms 后写一次」，编码与写入都在后台线程完成；
     * 离开界面（onStop）时调用 [flushPersist] 立即补写，避免丢状态。
     */
    private var persistJob: Job? = null

    private fun persist(delayMs: Long = 350L) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.Default) {
            if (delayMs > 0L) delay(delayMs)
            writeSnapshot(_uiState.value)
        }
    }

    private suspend fun writeSnapshot(state: EditorUiState) {
        val styleRaw = StyleCodec.encode(state.style)
        val charStylesRaw = ContentCodec.encode(state.content.charStyles)
        withContext(Dispatchers.IO) {
            cardStore.save(
                styleRaw = styleRaw,
                text = state.content.text,
                signature = state.content.signature,
                showDate = state.content.showDate,
                lunarDate = state.content.lunarDate,
                charStylesRaw = charStylesRaw,
                themeMode = state.themeMode.name
            )
        }
    }

    /** 界面退出/切后台时立即落盘，抵消上面的 350ms 合并窗口。 */
    fun flushPersist() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.Default) {
            writeSnapshot(_uiState.value)
        }
    }
}