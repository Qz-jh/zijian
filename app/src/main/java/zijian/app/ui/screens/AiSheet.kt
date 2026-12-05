package zijian.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import zijian.app.model.CardContent
import zijian.app.ui.AiMode
import zijian.app.ui.AiResult
import zijian.app.ui.CardViewModel
import zijian.app.ui.EditorUiState
import zijian.app.ui.Screen
import zijian.app.ui.components.CardPreview
import zijian.app.ui.theme.Cinnabar
import zijian.app.ui.theme.GoldLeaf
import zijian.app.ui.theme.InkOutline
import zijian.app.ui.theme.InkSurface
import zijian.app.ui.theme.InkSurface2
import zijian.app.ui.theme.MutedText
import zijian.app.ui.theme.PaperCream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSheet(vm: CardViewModel, state: EditorUiState, onDismiss: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(AiMode.POLISH) }
    var input by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = InkSurface,
        contentColor = PaperCream,
        dragHandle = null
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Spacer(Modifier.height(18.dp))
            Text("AI 灵感", style = MaterialTheme.typography.titleMedium, color = PaperCream)
            Text(
                "由你配置的大模型驱动 · 结果先预览再采用",
                fontSize = 11.sp,
                color = MutedText,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(12.dp))
            TabRow(
                selectedTabIndex = mode.ordinal,
                containerColor = InkSurface,
                contentColor = PaperCream
            ) {
                AiMode.entries.forEach { m ->
                    Tab(
                        selected = mode == m,
                        onClick = { mode = m; vm.clearAiError() },
                        text = { Text(m.label, fontSize = 13.sp) },
                        selectedContentColor = GoldLeaf,
                        unselectedContentColor = MutedText
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            if (!state.aiSettings.isConfigured) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InkSurface2
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "尚未配置 API Key",
                            fontSize = 13.sp,
                            color = PaperCream,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onDismiss(); vm.setScreen(Screen.SETTINGS) }) {
                            Text("前往设置", color = GoldLeaf, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            when (mode) {
                AiMode.POLISH -> {
                    Text(
                        "把卡片文字交给 AI 润色：保持原意与断行，措辞更凝练优美。",
                        fontSize = 12.sp,
                        color = MutedText,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = InkSurface2) {
                        Text(
                            state.content.text.ifBlank { "（卡片文字为空）" },
                            modifier = Modifier.fillMaxWidth().heightIn(max = 110.dp).padding(12.dp),
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = PaperCream,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                AiMode.CREATE -> {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("关键词 / 心境") },
                        placeholder = { Text("如：冬夜 围炉 故人", color = MutedText.copy(alpha = 0.6f)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        colors = sheetFieldColors()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("AI 将创作 2–4 行适合印在卡片上的短句。", fontSize = 11.sp, color = MutedText)
                }
                AiMode.THEME -> {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("描述想要的氛围") },
                        placeholder = { Text("如：雨后的江南茶园", color = MutedText.copy(alpha = 0.6f)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        colors = sheetFieldColors()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("AI 将返回一套完整配色与风格方案，预览后一键应用。", fontSize = 11.sp, color = MutedText)
                }
            }

            Spacer(Modifier.height(14.dp))
            if (state.aiBusy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = GoldLeaf,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("AI 正在思考…", fontSize = 13.sp, color = MutedText)
                }
            } else {
                Button(
                    onClick = { vm.runAi(mode, input) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Cinnabar),
                    enabled = state.aiSettings.isConfigured
                ) {
                    Text(
                        when (mode) {
                            AiMode.POLISH -> "开始润色"
                            AiMode.CREATE -> "生成短句"
                            AiMode.THEME -> "生成配色方案"
                        },
                        fontSize = 14.sp
                    )
                }
            }
            state.aiError?.let { err ->
                Spacer(Modifier.height(10.dp))
                Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.error, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun sheetFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Cinnabar,
    unfocusedBorderColor = InkOutline,
    focusedLabelColor = MutedText,
    unfocusedLabelColor = MutedText,
    cursorColor = Cinnabar,
    focusedTextColor = PaperCream,
    unfocusedTextColor = PaperCream
)

@Composable
fun AiResultDialog(vm: CardViewModel, result: AiResult, onAdopt: () -> Unit = {}) {
    when (result) {
        is AiResult.TextResult -> {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = vm::dismissAiResult,
                containerColor = InkSurface,
                titleContentColor = PaperCream,
                textContentColor = PaperCream,
                title = {
                    Text(
                        if (result.mode == AiMode.POLISH) "润色结果" else "创作结果",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                text = {
                    Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                        Text(result.text, fontSize = 15.sp, lineHeight = 25.sp, color = PaperCream)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { vm.adoptAiResult(); onAdopt() }) {
                        Text("采用", color = Cinnabar, fontSize = 14.sp)
                    }
                },
                dismissButton = {
                    TextButton(onClick = vm::dismissAiResult) {
                        Text("取消", color = MutedText, fontSize = 14.sp)
                    }
                }
            )
        }
        is AiResult.ThemeResult -> {
            Dialog(onDismissRequest = vm::dismissAiResult) {
                Surface(shape = RoundedCornerShape(18.dp), color = InkSurface) {
                    Column(
                        Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("AI 配色方案", style = MaterialTheme.typography.titleMedium, color = PaperCream)
                        Text(
                            "「${result.mood}」",
                            fontSize = 11.sp,
                            color = MutedText
                        )
                        Spacer(Modifier.height(14.dp))
                        Box(Modifier.width(210.dp), contentAlignment = Alignment.Center) {
                            CardPreview(
                                style = result.style.copy(shadow = false),
                                content = CardContent(text = "山川异域\n风月同天"),
                                modifier = Modifier.fillMaxWidth().aspectRatio(result.style.ratio.aspect)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row {
                            TextButton(onClick = vm::dismissAiResult) {
                                Text("取消", color = MutedText)
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = { vm.adoptAiResult(); onAdopt() },
                                colors = ButtonDefaults.buttonColors(containerColor = Cinnabar)
                            ) { Text("采用此方案") }
                        }
                    }
                }
            }
        }
    }
}