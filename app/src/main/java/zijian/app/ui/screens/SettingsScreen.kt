package zijian.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zijian.app.data.AiPresets
import zijian.app.data.AiSettings
import zijian.app.ui.CardViewModel
import zijian.app.ui.EditorUiState
import zijian.app.ui.Screen
import zijian.app.ui.components.ChipFlow
import zijian.app.ui.components.SectionLabel
import zijian.app.ui.theme.Cinnabar
import zijian.app.ui.theme.GoldLeaf
import zijian.app.ui.theme.InkBackground
import zijian.app.ui.theme.InkOutline
import zijian.app.ui.theme.MutedText
import zijian.app.ui.theme.PaperCream

@Composable
fun SettingsScreen(vm: CardViewModel, state: EditorUiState) {
    var baseUrl by remember(state.aiSettings) { mutableStateOf(state.aiSettings.baseUrl) }
    var apiKey by remember(state.aiSettings) { mutableStateOf(state.aiSettings.apiKey) }
    var model by remember(state.aiSettings) { mutableStateOf(state.aiSettings.model) }
    var keyVisible by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Cinnabar,
        unfocusedBorderColor = InkOutline,
        focusedLabelColor = MutedText,
        unfocusedLabelColor = MutedText,
        cursorColor = Cinnabar,
        focusedTextColor = PaperCream,
        unfocusedTextColor = PaperCream
    )

    Column(
        Modifier.fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.setScreen(Screen.EDITOR) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = PaperCream)
            }
            Text("AI 接口设置", style = MaterialTheme.typography.titleMedium, color = PaperCream)
        }
        Column(
            Modifier.weight(1f)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "字笺可接入任意 OpenAI 兼容接口：DeepSeek、Kimi、智谱、通义千问、OpenAI 或自建服务。" +
                    "API Key 仅保存在本机，用于润色文字、灵感创作与智能配色三种能力。",
                fontSize = 12.sp,
                color = MutedText,
                lineHeight = 19.sp
            )
            SectionLabel("外观")
            ChipFlow(
                labels = zijian.app.ui.ThemeMode.entries.map { it.label },
                selected = setOf(state.themeMode.label),
                onToggle = { label ->
                    zijian.app.ui.ThemeMode.entries.firstOrNull { it.label == label }
                        ?.let { vm.setThemeMode(it) }
                }
            )
            SectionLabel("快速预设")
            ChipFlow(
                labels = AiPresets.all.map { it.label },
                selected = AiPresets.all
                    .filter { it.baseUrl == baseUrl.trim() && it.model == model.trim() }
                    .map { it.label }
                    .toSet(),
                onToggle = { label ->
                    AiPresets.all.firstOrNull { it.label == label }?.let { preset ->
                        baseUrl = preset.baseUrl
                        model = preset.model
                    }
                }
            )
            SectionLabel("接口参数")
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                placeholder = { Text("https://api.deepseek.com", color = MutedText.copy(alpha = 0.6f)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key") },
                placeholder = { Text("sk-…", color = MutedText.copy(alpha = 0.6f)) },
                singleLine = true,
                visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { keyVisible = !keyVisible }) {
                        Icon(
                            if (keyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (keyVisible) "隐藏" else "显示",
                            tint = MutedText
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("模型名称") },
                placeholder = { Text("deepseek-chat", color = MutedText.copy(alpha = 0.6f)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        vm.saveAiSettings(AiSettings(baseUrl, apiKey, model))
                        vm.testAiConnection()
                    },
                    enabled = !state.aiBusy
                ) {
                    if (state.aiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = GoldLeaf, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("测试连接", color = GoldLeaf, fontSize = 13.sp)
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = { vm.saveAiSettings(AiSettings(baseUrl, apiKey, model)) },
                    colors = ButtonDefaults.buttonColors(containerColor = Cinnabar),
                    modifier = Modifier.weight(1f)
                ) { Text("保存设置", fontSize = 14.sp) }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "提示：Base URL 无需带 /chat/completions 后缀，字笺会自动补全。" +
                    "请求超时 120 秒，长文本润色请耐心等待。",
                fontSize = 11.sp,
                color = MutedText.copy(alpha = 0.8f),
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}