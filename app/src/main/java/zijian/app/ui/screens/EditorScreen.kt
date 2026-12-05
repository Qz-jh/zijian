package zijian.app.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zijian.app.data.ThemePresets
import zijian.app.domain.RichAttr
import zijian.app.domain.RichText
import zijian.app.model.AlignKind
import zijian.app.model.BackgroundKind
import zijian.app.model.CardContent
import zijian.app.model.CardRatio
import zijian.app.model.CardStyle
import zijian.app.model.CharStyle
import zijian.app.model.Decoration
import zijian.app.model.FontKind
import zijian.app.ui.CardViewModel
import zijian.app.ui.EditorUiState
import zijian.app.ui.components.CardExporter
import zijian.app.ui.components.CardPreview
import zijian.app.ui.components.ChipFlow
import zijian.app.ui.components.ColorField
import zijian.app.ui.components.ColorPickerDialog
import zijian.app.ui.components.LabeledSlider
import zijian.app.ui.components.OptionChip
import zijian.app.ui.components.SectionLabel
import zijian.app.ui.components.ToggleRow
import zijian.app.ui.theme.Cinnabar
import zijian.app.ui.theme.CinnabarDeep
import zijian.app.ui.theme.FontCatalog
import zijian.app.ui.theme.GoldLeaf
import zijian.app.ui.theme.InkBackground
import zijian.app.ui.theme.InkOutline
import zijian.app.ui.theme.InkSurface
import zijian.app.ui.theme.InkSurface2
import zijian.app.ui.theme.MutedText
import zijian.app.ui.theme.PaperCream
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private val PanelTabs = listOf("主题", "背景", "文字", "装饰", "版式")

@Composable
fun EditorScreen(vm: CardViewModel, state: EditorUiState, fontsReady: Boolean = true) {
    val context = LocalContext.current
    val resolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAiSheet by remember { mutableStateOf(false) }
    var colorTarget by remember { mutableStateOf<String?>(null) }
    var showEaster by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }
    // 入场动画与字体预热解耦：先让界面立刻出现，字形就绪后原地替换即可。
    LaunchedEffect(Unit) { entered = true }
    LaunchedEffect(fontsReady, state.firstLaunch) {
        if (fontsReady && state.firstLaunch) {
            showEaster = true
            vm.acknowledgeFirstLaunch()
        }
    }
    val entrance by androidx.compose.animation.core.animateFloatAsState(
        if (entered) 1f else 0f,
        androidx.compose.animation.core.tween(650, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "entrance"
    )

    fun exportCard(share: Boolean) {
        if (state.content.text.isBlank()) {
            vm.showMessage("请先输入卡片文字")
            selectedTab = 2
            return
        }
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        vm.setExporting(true)
        scope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                CardExporter.renderBitmap(state.style, state.content, resolver)
            }
            if (share) {
                CardExporter.share(context, bitmap)
                    .onSuccess { intent ->
                        context.startActivity(Intent.createChooser(intent, "分享卡片"))
                    }
                    .onFailure { vm.showMessage("分享失败：${it.message}") }
            } else {
                CardExporter.saveToGallery(context, bitmap)
                    .onSuccess {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        vm.showMessage(it)
                    }
                    .onFailure { vm.showMessage("保存失败：${it.message}") }
            }
            bitmap.recycle()
            vm.setExporting(false)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(InkBackground)) {
        val screenH = maxHeight
        var panelHp by rememberSaveable { androidx.compose.runtime.mutableFloatStateOf(396f) }
        var draggingHandle by remember { mutableStateOf(false) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        val minPanel = 300.dp
        val maxPanel = maxOf(screenH * 0.75f, minPanel)
        val panelH = panelHp.dp.coerceIn(minPanel, maxPanel)
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            Box(Modifier.graphicsLayer { alpha = entrance }) {
                EditorTopBar(
                    onRandomize = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        vm.randomize()
                    },
                    onSettings = { vm.setScreen(zijian.app.ui.Screen.SETTINGS) },
                    onIconLongClick = { showEaster = true }
                )
            }
            PreviewArea(
                state = state,
                modifier = Modifier.weight(1f),
                entrance = entrance
            )
            Surface(
                color = InkSurface,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth().height(panelH).graphicsLayer {
                    alpha = entrance
                    translationY = (1f - entrance) * 80f
                }
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.fillMaxWidth().height(20.dp).pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { draggingHandle = true },
                                onDragEnd = { draggingHandle = false },
                                onDragCancel = { draggingHandle = false },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val deltaDp = with(density) { dragAmount.toDp() }.value
                                    panelHp = (panelHp - deltaDp)
                                        .coerceIn(minPanel.value, maxPanel.value)
                                }
                            )
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.width(36.dp).height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (draggingHandle) Cinnabar else InkOutline)
                        )
                    }
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = InkSurface,
                        contentColor = PaperCream,
                        divider = { HorizontalDivider(color = InkOutline, thickness = 0.6.dp) }
                    ) {
                        PanelTabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    selectedTab = index
                                },
                                text = {
                                    Text(
                                        title,
                                        fontSize = 13.sp,
                                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                selectedContentColor = PaperCream,
                                unselectedContentColor = MutedText
                            )
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (selectedTab) {
                            0 -> PresetTab(state) { id ->
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                vm.applyPreset(id)
                            }
                            1 -> BackgroundTab(state, vm) { colorTarget = it }
                            2 -> TextTab(state, vm) { colorTarget = it }
                            3 -> DecorationTab(state, vm) { colorTarget = it }
                            else -> LayoutTab(state, vm)
                        }
                    }
                    ActionBar(
                        exporting = state.exporting,
                        onAi = { showAiSheet = true },
                        onSave = { exportCard(false) },
                        onShare = { exportCard(true) },
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            }
        }
        if (state.exporting) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(16.dp), color = InkSurface2) {
                    Column(
                        Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Cinnabar, strokeWidth = 3.dp)
                        Spacer(Modifier.height(14.dp))
                        Text("正在渲染高清卡片…", fontSize = 13.sp, color = PaperCream)
                    }
                }
            }
        }
    }

    if (showAiSheet) {
        AiSheet(vm, state, onDismiss = { showAiSheet = false })
    }
    state.aiResult?.let { result ->
        AiResultDialog(vm, result, onAdopt = { showAiSheet = false })
    }
    if (showEaster) {
        EasterEggCard(onDismiss = { showEaster = false })
    }
    colorTarget?.let { target ->
        val (title, initial) = when (target) {
            "bg1" -> "背景主色" to state.style.colorBg1
            "bg2" -> "背景辅色" to state.style.colorBg2
            "text" -> "文字颜色" to state.style.colorText
            "sub" -> "次要颜色" to state.style.colorSub
            else -> "强调色" to state.style.colorAccent
        }
        ColorPickerDialog(
            initial = initial,
            title = title,
            onDismiss = { colorTarget = null },
            onPick = { picked ->
                vm.updateStyle { style ->
                    when (target) {
                        "bg1" -> style.copy(colorBg1 = picked)
                        "bg2" -> style.copy(colorBg2 = picked)
                        "text" -> style.copy(colorText = picked)
                        "sub" -> style.copy(colorSub = picked)
                        else -> style.copy(colorAccent = picked)
                    }
                }
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun EditorTopBar(
    onRandomize: () -> Unit,
    onSettings: () -> Unit,
    onIconLongClick: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val noFontPadding = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(CinnabarDeep)
                .combinedClickable(
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onIconLongClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("笺", fontFamily = FontCatalog.kai, fontSize = 19.sp, color = Color(0xFFFFF6F0))
        }
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "字笺",
                style = MaterialTheme.typography.titleLarge.copy(
                    lineHeight = 26.sp,
                    platformStyle = noFontPadding
                ),
                color = PaperCream
            )
            Text(
                "欲寄彩笺兼尺素",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 1.sp,
                    platformStyle = noFontPadding
                ),
                color = MutedText
            )
        }
        IconButton(onClick = onRandomize) {
            Icon(Icons.Filled.Casino, contentDescription = "随机搭配", tint = GoldLeaf)
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "AI 接口设置", tint = MutedText)
        }
    }
}

@Composable
private fun PreviewArea(
    state: EditorUiState,
    modifier: Modifier = Modifier,
    entrance: Float = 1f
) {
    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(state.styleEpoch) {
        if (state.styleEpoch > 0) {
            pop.snapTo(0.955f)
            pop.animateTo(
                1f,
                androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 380f)
            )
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        val ratio = state.style.ratio.aspect
        val targetWidth = minOf(maxWidth, maxHeight * ratio)
        val cardWidth by androidx.compose.animation.core.animateDpAsState(
            targetWidth, androidx.compose.animation.core.tween(260), label = "cardWidth"
        )
        val animRatio by androidx.compose.animation.core.animateFloatAsState(
            ratio, androidx.compose.animation.core.tween(260), label = "cardRatio"
        )
        val dotColor = zijian.app.ui.theme.WorkbenchDot
        // 点阵底纹：把一格 24dp 的小点位图做成重复着色器，一次填充替代数百次 drawCircle。
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val step = 24.dp.toPx()
                val dotRadius = 1.dp.toPx()
                val tile = step.roundToInt().coerceAtLeast(1)
                val bitmap = android.graphics.Bitmap.createBitmap(tile, tile, android.graphics.Bitmap.Config.ARGB_8888)
                android.graphics.Canvas(bitmap).drawCircle(
                    tile / 2f, tile / 2f, dotRadius,
                    android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = dotColor.toArgb()
                    }
                )
                val brush = androidx.compose.ui.graphics.ShaderBrush(
                    androidx.compose.ui.graphics.ImageShader(
                        bitmap.asImageBitmap(),
                        androidx.compose.ui.graphics.TileMode.Repeated,
                        androidx.compose.ui.graphics.TileMode.Repeated
                    )
                )
                onDrawBehind { drawRect(brush) }
            }
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CardPreview(
                style = state.style,
                content = state.content,
                modifier = Modifier
                    .width(cardWidth)
                    .aspectRatio(animRatio)
                    .graphicsLayer {
                        val s = pop.value * (0.94f + 0.06f * entrance)
                        scaleX = s
                        scaleY = s
                    }
            )
        }
    }
}

@Composable
private fun ActionBar(
    exporting: Boolean,
    onAi: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onAi,
            border = BorderStroke(1.dp, GoldLeaf.copy(alpha = 0.7f)),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldLeaf, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("AI 灵感", color = GoldLeaf, fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onSave,
            enabled = !exporting,
            colors = ButtonDefaults.buttonColors(containerColor = Cinnabar),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 9.dp)
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("保存", fontSize = 13.sp)
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onShare,
            enabled = !exporting,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("分享", fontSize = 13.sp)
        }
    }
}

@Composable
private fun PresetTab(state: EditorUiState, onApply: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(ThemePresets.all, key = { it.id }) { preset ->
            val selected = state.style.presetId == preset.id
            // 预设是静态的：样式对象与示例文本只构造一次，不在每次重组时重建
            val thumbStyle = remember(preset.id) { preset.style.copy(shadow = false) }
            val thumbContent = remember(preset.id) { CardContent(text = ThemePresets.SAMPLE_TEXT) }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onApply(preset.id) }
            ) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(0.78f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) Cinnabar else InkOutline,
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    zijian.app.ui.components.PresetThumb(
                        key = preset.id,
                        style = thumbStyle,
                        content = thumbContent,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    preset.name,
                    fontSize = 12.sp,
                    color = if (selected) PaperCream else MutedText,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun PanelScroll(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp)
    ) { content() }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Cinnabar,
    unfocusedBorderColor = InkOutline,
    focusedLabelColor = MutedText,
    unfocusedLabelColor = MutedText,
    cursorColor = Cinnabar,
    focusedTextColor = PaperCream,
    unfocusedTextColor = PaperCream
)

@Composable
private fun BackgroundTab(state: EditorUiState, vm: CardViewModel, onColor: (String) -> Unit) {
    val style = state.style
    PanelScroll {
        SectionLabel("背景样式")
        ChipFlow(
            labels = BackgroundKind.entries.map { it.label },
            selected = setOf(style.background.label),
            onToggle = { label ->
                BackgroundKind.entries.firstOrNull { it.label == label }
                    ?.let { kind -> vm.updateStyle { it.copy(background = kind) } }
            }
        )
        SectionLabel("背景颜色")
        ColorField("主色", style.colorBg1) { onColor("bg1") }
        ColorField("辅色", style.colorBg2) { onColor("bg2") }
        if (style.background == BackgroundKind.GRADIENT || style.background == BackgroundKind.GLOW) {
            LabeledSlider(
                "角度", style.bgAngle, 0f..360f, "${style.bgAngle.toInt()}°"
            ) { v -> vm.updateStyle { it.copy(bgAngle = v) } }
        }
        if (style.background in listOf(BackgroundKind.PAPER, BackgroundKind.STARS, BackgroundKind.MOUNTAINS, BackgroundKind.FILM)) {
            Spacer(Modifier.height(4.dp))
            OptionChip("✦ 换一批纹理", false) {
                vm.updateStyle { it.copy(bgSeed = Random.nextInt(1, 9999)) }
            }
        }
    }
}

@Composable
private fun TextTab(state: EditorUiState, vm: CardViewModel, onColor: (String) -> Unit) {
    val style = state.style
    val text = state.content.text
    val charStyles = state.content.charStyles
    var fieldValue by remember { mutableStateOf(TextFieldValue(text)) }
    LaunchedEffect(text) {
        if (fieldValue.text != text) fieldValue = TextFieldValue(text)
    }
    var charColorTarget by remember { mutableStateOf<String?>(null) }
    var maximized by rememberSaveable { mutableStateOf(false) }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    val selStart = fieldValue.selection.min
    val selEnd = fieldValue.selection.max
    val target: IntRange? = when {
        text.isEmpty() -> null
        selEnd > selStart -> selStart until selEnd
        else -> {
            val i = selStart.coerceIn(0, text.length - 1)
            i..i
        }
    }
    val tStart = target?.first ?: 0
    val tEnd = (target?.last ?: -1) + 1

    val onFieldChange: (TextFieldValue) -> Unit = { nv ->
        fieldValue = nv
        if (nv.text != text) vm.updateText(nv.text)
        if (nv.selection.length > 0) keyboard?.hide()
    }

    PanelScroll {
        RichTextEditor(
            fieldValue = fieldValue,
            onValueChange = onFieldChange,
            charStyles = charStyles,
            target = target,
            expanded = false,
            onToggleExpand = { maximized = true },
            vm = vm,
            onCharColor = { charColorTarget = it }
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.content.signature,
            onValueChange = { sig -> vm.updateContent { it.copy(signature = sig) } },
            label = { Text("落款（可选，如：白居易）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors()
        )

        SectionLabel("字体风格")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FontKind.entries.forEach { kind ->
                val selected = style.font == kind
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                        .clickable { vm.updateStyle { it.copy(font = kind) } }
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(InkSurface2)
                            .border(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) Cinnabar else InkOutline,
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "永",
                            fontFamily = FontCatalog.of(kind),
                            fontSize = 24.sp,
                            color = if (selected) PaperCream else MutedText
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        kind.label,
                        fontSize = 10.sp,
                        color = if (selected) PaperCream else MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        SectionLabel("字号与节奏")
        LabeledSlider(
            "字号", style.fontSize, 12f..40f,
            if (style.fontSize % 1f == 0f) "${style.fontSize.toInt()}" else "%.1f".format(style.fontSize),
            snap = 0.5f
        ) { v ->
            vm.updateStyle { it.copy(fontSize = v) }
        }
        LabeledSlider("行距", style.lineHeight, 1.2f..2.6f, "%.1f".format(style.lineHeight), steps = 13) { v ->
            vm.updateStyle { it.copy(lineHeight = v) }
        }
        LabeledSlider("字距", style.letterSpacing, 0f..8f, "%.1f".format(style.letterSpacing), steps = 15) { v ->
            vm.updateStyle { it.copy(letterSpacing = v) }
        }
        LabeledSlider(
            "起始位置", style.textShift, 0f..1f,
            when {
                style.textShift <= 0.02f -> if (style.vertical) "最右" else "顶部"
                style.textShift >= 0.98f -> if (style.vertical) "最左" else "底部"
                abs(style.textShift - 0.5f) <= 0.02f -> "居中"
                else -> "%.1f".format(style.textShift * 100f) + "%"
            }
        ) { v ->
            vm.updateStyle { it.copy(textShift = v) }
        }
        SectionLabel("对齐与排向")
        ChipFlow(
            labels = AlignKind.entries.map { it.label },
            selected = setOf(style.align.label),
            onToggle = { label ->
                AlignKind.entries.firstOrNull { it.label == label }
                    ?.let { kind -> vm.updateStyle { it.copy(align = kind) } }
            }
        )
        ToggleRow("竖排文字（从右至左）", style.vertical) { v -> vm.updateStyle { it.copy(vertical = v) } }
        ColorField("文字颜色", style.colorText) { onColor("text") }
    }

    charColorTarget?.let {
        ColorPickerDialog(
            initial = RichText.uniformColor(charStyles, tStart, tEnd) ?: style.colorText,
            initial2 = RichText.uniformHighlight(charStyles, tStart, tEnd) ?: 0xFFFFE9A8L,
            title = "逐字颜色",
            switchLabels = "字色" to "底色",
            clearLabel = "继承主色",
            onClear = { vm.setCharColor(target, null) },
            clearLabel2 = "无底色",
            onClear2 = { vm.setCharHighlight(target, null) },
            onDismiss = { charColorTarget = null },
            onPick = { picked -> vm.setCharColor(target, picked) },
            onPick2 = { picked -> vm.setCharHighlight(target, picked) }
        )
    }

    if (maximized) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { maximized = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize(), color = InkBackground) {
                Column(
                    Modifier.fillMaxSize().systemBarsPadding().imePadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("文字编辑", style = MaterialTheme.typography.titleMedium, color = PaperCream)
                        Spacer(Modifier.weight(1f))
                        androidx.compose.material3.TextButton(onClick = { maximized = false }) {
                            Text("完成", color = Cinnabar, fontSize = 14.sp)
                        }
                    }
                    RichTextEditor(
                        fieldValue = fieldValue,
                        onValueChange = onFieldChange,
                        charStyles = charStyles,
                        target = target,
                        expanded = true,
                        onToggleExpand = { maximized = false },
                        vm = vm,
                        onCharColor = { charColorTarget = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** 富文本编辑器：工具栏置顶于输入框内部，支持内联与全屏两种形态，共享同一选择状态。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun RichTextEditor(
    fieldValue: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    charStyles: Map<Int, CharStyle>,
    target: IntRange?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    vm: CardViewModel,
    onCharColor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val text = fieldValue.text
    val tStart = target?.first ?: 0
    val tEnd = (target?.last ?: -1) + 1
    val selStart = fieldValue.selection.min
    val selEnd = fieldValue.selection.max

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = InkSurface2,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, InkOutline)
    ) {
        Column(
            Modifier.fillMaxWidth()
                .then(if (expanded) Modifier.fillMaxSize() else Modifier)
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("卡片文字", fontSize = 12.sp, letterSpacing = 2.sp, color = MutedText)
                Spacer(Modifier.weight(1f))
                if (text.isNotEmpty()) {
                    Text(
                        if (selEnd > selStart) "已选 ${selEnd - selStart} 字"
                        else "光标 · 第 ${selStart.coerceIn(0, text.length - 1) + 1} 字",
                        fontSize = 11.sp,
                        color = if (target != null) GoldLeaf else MutedText
                    )
                    Spacer(Modifier.width(6.dp))
                }
                IconButton(onClick = onToggleExpand, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (expanded) Icons.Filled.CloseFullscreen else Icons.Filled.OpenInFull,
                        contentDescription = if (expanded) "收起编辑器" else "最大化编辑器",
                        tint = MutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = fieldValue,
                onValueChange = onValueChange,
                label = { Text("在此输入") },
                minLines = if (expanded) 8 else 5,
                maxLines = if (expanded) Int.MAX_VALUE else 9,
                modifier = Modifier.fillMaxWidth()
                    .then(if (expanded) Modifier.weight(1f) else Modifier),
                colors = fieldColors(),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, lineHeight = 22.sp)
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormatChip(
                    "B", RichText.hasAttr(charStyles, tStart, tEnd, RichAttr.BOLD), target != null,
                    SpanStyle(fontWeight = FontWeight.Bold)
                ) { vm.toggleAttr(target, RichAttr.BOLD) }
                FormatChip(
                    "I", RichText.hasAttr(charStyles, tStart, tEnd, RichAttr.ITALIC), target != null,
                    SpanStyle(fontStyle = FontStyle.Italic)
                ) { vm.toggleAttr(target, RichAttr.ITALIC) }
                FormatChip(
                    "U", RichText.hasAttr(charStyles, tStart, tEnd, RichAttr.UNDERLINE), target != null,
                    SpanStyle(textDecoration = TextDecoration.Underline)
                ) { vm.toggleAttr(target, RichAttr.UNDERLINE) }
                FormatChip(
                    "S", RichText.hasAttr(charStyles, tStart, tEnd, RichAttr.STRIKE), target != null,
                    SpanStyle(textDecoration = TextDecoration.LineThrough)
                ) { vm.toggleAttr(target, RichAttr.STRIKE) }
                FormatChip(
                    "•", RichText.hasAttr(charStyles, tStart, tEnd, RichAttr.EMPHASIS), target != null,
                    null
                ) { vm.toggleAttr(target, RichAttr.EMPHASIS) }
                val uniformScale = RichText.uniformScale(charStyles, tStart, tEnd)
                FormatChip(
                    if (uniformScale != null && uniformScale != 1f) "${uniformScale}×" else "A+",
                    uniformScale != null && uniformScale != 1f, target != null, null
                ) { vm.cycleScale(target) }
                ColorChip(
                    "字色",
                    RichText.uniformColor(charStyles, tStart, tEnd)
                        ?: RichText.uniformHighlight(charStyles, tStart, tEnd),
                    target != null
                ) { onCharColor("char") }
            }
        }
    }
}

@Composable
private fun FormatChip(
    label: String,
    active: Boolean,
    enabled: Boolean,
    demo: SpanStyle?,
    wide: Boolean = false,
    onClick: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable(enabled = enabled) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(9.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else InkSurface2,
        border = BorderStroke(1.dp, if (active) Cinnabar else InkOutline)
    ) {
        Box(
            if (wide) Modifier.padding(horizontal = 12.dp, vertical = 9.dp) else Modifier.size(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                fontSize = 14.sp,
                style = demo?.let { androidx.compose.ui.text.TextStyle.Default.merge(it) }
                    ?: androidx.compose.ui.text.TextStyle.Default,
                color = when {
                    !enabled -> MutedText.copy(alpha = 0.4f)
                    active -> PaperCream
                    else -> MutedText
                }
            )
        }
    }
}

/** 长按「笺」图标浮出的彩蛋：晓月离愁配色的竖排《蝶恋花》卡片。 */
@Composable
private fun EasterEggCard(onDismiss: () -> Unit) {
    val infinite = androidx.compose.animation.core.rememberInfiniteTransition(label = "eggFloat")
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "eggFloatY"
    )
    var shown by remember { mutableStateOf(false) }
    val enter by androidx.compose.animation.core.animateFloatAsState(
        if (shown) 1f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 210f),
        label = "eggEnter"
    )
    LaunchedEffect(Unit) { shown = true }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            Modifier.fillMaxSize().clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    val s = 0.88f + 0.12f * enter
                    scaleX = s
                    scaleY = s
                    translationY = floatY.dp.toPx()
                }
            ) {
                CardPreview(
                    style = zijian.app.data.SignatureCard.style,
                    content = zijian.app.data.SignatureCard.content,
                    modifier = Modifier.width(290.dp)
                        .aspectRatio(zijian.app.data.SignatureCard.style.ratio.aspect)
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "蝶恋花 · 晏殊",
                    fontFamily = FontCatalog.kai,
                    fontSize = 16.sp,
                    color = PaperCream.copy(alpha = 0.92f),
                    letterSpacing = 4.sp
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    "轻触任意处收起",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.42f),
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun ColorChip(label: String, dot: Long?, enabled: Boolean, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable(enabled = enabled) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(9.dp),
        color = InkSurface2,
        border = BorderStroke(1.dp, if (dot != null) Cinnabar else InkOutline)
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(12.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(dot?.let { Color(it) } ?: InkOutline)
                    .border(1.dp, InkOutline, androidx.compose.foundation.shape.CircleShape)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                fontSize = 13.sp,
                color = if (enabled) PaperCream else MutedText.copy(alpha = 0.4f)
            )
        }
    }
}

@OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)
@Composable
private fun DecorationTab(state: EditorUiState, vm: CardViewModel, onColor: (String) -> Unit) {
    val style = state.style
    var sealDialog by remember { mutableStateOf(false) }
    val sealHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val sealSelected = Decoration.SEAL in style.decorations
    val sealDefault = state.content.signature.trim().firstOrNull()?.toString() ?: "笺"
    val sealChar = style.sealText.ifBlank { sealDefault }
    fun toggleDeco(label: String) {
        Decoration.entries.firstOrNull { it.label == label }?.let { dec ->
            vm.updateStyle {
                it.copy(
                    decorations = if (dec in it.decorations) it.decorations - dec else it.decorations + dec
                )
            }
        }
    }
    // 选中标签集与各分组标签表都是静态推导，按装饰集合缓存，避免每次重组重算 7 遍全表
    val selectedLabels = remember(style.decorations) { style.decorations.map { it.label }.toSet() }
    val groupLabels = remember {
        Decoration.entries.filter { it != Decoration.SEAL }
            .groupBy { it.group }
            .mapValues { (_, list) -> list.map { it.label } }
    }
    fun chipsOf(group: zijian.app.model.DecoGroup) = groupLabels[group] ?: emptyList<String>()
    PanelScroll {
        SectionLabel("装饰组件 · 可多选叠加")
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (sealSelected) MaterialTheme.colorScheme.primaryContainer else InkSurface2,
            border = BorderStroke(1.dp, if (sealSelected) Cinnabar else InkOutline),
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).combinedClickable(
                onClick = {
                    sealHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    vm.updateStyle {
                        it.copy(
                            decorations = if (sealSelected) it.decorations - Decoration.SEAL
                            else it.decorations + Decoration.SEAL
                        )
                    }
                },
                onLongClick = {
                    sealHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    sealDialog = true
                }
            )
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(27.dp).clip(RoundedCornerShape(5.dp)).background(CinnabarDeep),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        sealChar.take(1),
                        fontFamily = FontCatalog.kai,
                        fontSize = 14.sp,
                        color = Color(0xFFFFF6F0)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        "印章",
                        fontSize = 13.sp,
                        color = if (sealSelected) PaperCream else MutedText
                    )
                    Text("长按自定义印文", fontSize = 9.sp, color = MutedText)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ChipFlow(
            labels = chipsOf(zijian.app.model.DecoGroup.BASE),
            selected = selectedLabels,
            onToggle = ::toggleDeco
        )
        SectionLabel("文艺意象")
        ChipFlow(
            labels = chipsOf(zijian.app.model.DecoGroup.ART),
            selected = selectedLabels,
            onToggle = ::toggleDeco
        )
        SectionLabel("四季意象 · 春夏秋冬")
        ChipFlow(
            labels = chipsOf(zijian.app.model.DecoGroup.SEASON),
            selected = selectedLabels,
            onToggle = ::toggleDeco
        )
        SectionLabel("国风意象 · 传统纹样")
        ChipFlow(
            labels = chipsOf(zijian.app.model.DecoGroup.GUOFENG),
            selected = selectedLabels,
            onToggle = ::toggleDeco
        )
        SectionLabel("田园生灵 · 猫犬鱼鸟")
        ChipFlow(
            labels = chipsOf(zijian.app.model.DecoGroup.PASTORAL),
            selected = selectedLabels,
            onToggle = ::toggleDeco
        )
        SectionLabel("天光 · 日月星辰")
        ChipFlow(
            labels = chipsOf(zijian.app.model.DecoGroup.SKY),
            selected = selectedLabels,
            onToggle = ::toggleDeco
        )
        SectionLabel("雅集 · 琴棋书画剑茶")
        ChipFlow(
            labels = chipsOf(zijian.app.model.DecoGroup.ELEGANCE),
            selected = selectedLabels,
            onToggle = ::toggleDeco
        )
        SectionLabel("颜色")
        ColorField("强调色", style.colorAccent) { onColor("accent") }
        ColorField("次要色", style.colorSub) { onColor("sub") }
        SectionLabel("卡片形态")
        LabeledSlider("圆角", style.corner, 0f..0.12f, "${(style.corner * 100).toInt()}%") { v ->
            vm.updateStyle { it.copy(corner = v) }
        }
        LabeledSlider("上边距", style.paddingTop, 0.02f..0.26f, "${(style.paddingTop * 100).toInt()}%") { v ->
            vm.updateStyle { it.copy(paddingTop = v) }
        }
        LabeledSlider("下边距", style.paddingBottom, 0.02f..0.26f, "${(style.paddingBottom * 100).toInt()}%") { v ->
            vm.updateStyle { it.copy(paddingBottom = v) }
        }
        LabeledSlider("左边距", style.paddingLeft, 0.02f..0.26f, "${(style.paddingLeft * 100).toInt()}%") { v ->
            vm.updateStyle { it.copy(paddingLeft = v) }
        }
        LabeledSlider("右边距", style.paddingRight, 0.02f..0.26f, "${(style.paddingRight * 100).toInt()}%") { v ->
            vm.updateStyle { it.copy(paddingRight = v) }
        }
        ToggleRow("卡片投影", style.shadow) { v -> vm.updateStyle { it.copy(shadow = v) } }
    }

    if (sealDialog) {
        var sealInput by remember { mutableStateOf(style.sealText) }
        var sealFreeInput by remember { mutableStateOf(style.sealFree) }
        var sealXInput by remember { androidx.compose.runtime.mutableFloatStateOf(style.sealPosX) }
        var sealYInput by remember { androidx.compose.runtime.mutableFloatStateOf(style.sealPosY) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { sealDialog = false },
            containerColor = InkSurface,
            titleContentColor = PaperCream,
            textContentColor = PaperCream,
            title = { Text("印章设置", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    OutlinedTextField(
                        value = sealInput,
                        onValueChange = { if (it.length <= 2) sealInput = it },
                        label = { Text("印文（至多两字）") },
                        placeholder = { Text(sealDefault, color = MutedText.copy(alpha = 0.6f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "留空默认取落款首字「$sealDefault」；两字时竖排叠放。",
                        fontSize = 11.sp,
                        color = MutedText,
                        lineHeight = 16.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("全局自定义位置", sealFreeInput) { sealFreeInput = it }
                    Column(Modifier.alpha(if (sealFreeInput) 1f else 0.45f)) {
                        val aspect = style.ratio.w.toFloat() / style.ratio.h.toFloat()
                        val sealFrac = 21f / 360f // 印章边长占卡片宽度的比例，与渲染一致
                        var xEdit by remember { mutableStateOf<String?>(null) }
                        var yEdit by remember { mutableStateOf<String?>(null) }

                        Spacer(Modifier.height(2.dp))
                        Text(
                            "拖动矩形内的圆角小方框，或在下方直接输入百分比（矩形比例 = ${style.ratio.label}）",
                            fontSize = 11.sp,
                            color = MutedText,
                            lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        BoxWithConstraints(
                            Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val density = androidx.compose.ui.platform.LocalDensity.current
                            val capW = minOf(maxWidth, 320.dp)
                            val capH = 230.dp
                            var previewW = capW
                            var previewH = capW / aspect
                            if (previewH > capH) {
                                previewH = capH
                                previewW = capH * aspect
                            }
                            val previewWpx = with(density) { previewW.toPx() }
                            val previewHpx = with(density) { previewH.toPx() }
                            val sealSize = previewW * sealFrac
                            val maxXPct = (1f - sealFrac) * 100f
                            val maxYPct = (1f - sealFrac * previewWpx / previewHpx) * 100f

                            fun placeAt(xPx: Float, yPx: Float) {
                                val half = sealFrac * previewWpx / 2f
                                sealXInput = ((xPx - half) / previewWpx).coerceIn(0f, maxXPct / 100f)
                                sealYInput = ((yPx - half) / previewHpx).coerceIn(0f, maxYPct / 100f)
                                xEdit = null
                                yEdit = null
                                sealFreeInput = true
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PaperCream)
                                        .border(1.dp, InkOutline, RoundedCornerShape(4.dp))
                                        .size(width = previewW, height = previewH)
                                        .pointerInput(style.ratio) {
                                            detectDragGestures { change, _ ->
                                                change.consume()
                                                placeAt(change.position.x, change.position.y)
                                            }
                                        }
                                        .pointerInput(style.ratio) {
                                            detectTapGestures { offset -> placeAt(offset.x, offset.y) }
                                        }
                                ) {
                                    // 四边留白参考线，示意纸面内边
                                    Box(
                                        Modifier
                                            .padding(6.dp)
                                            .fillMaxSize()
                                            .border(0.5.dp, InkOutline.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
                                    )
                                    // 可拖动的印章小方块
                                    Box(
                                        Modifier
                                            .offset(x = previewW * sealXInput, y = previewH * sealYInput)
                                            .size(sealSize)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Cinnabar.copy(alpha = 0.9f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            sealInput.ifBlank { sealDefault },
                                            fontSize = 9.sp,
                                            color = Color.White,
                                            lineHeight = 10.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = xEdit ?: (sealXInput * 100f).toInt().toString(),
                                        onValueChange = { s ->
                                            val digits = s.filter { it in '0'..'9' }.take(3)
                                            xEdit = digits
                                            digits.toFloatOrNull()?.let { pct ->
                                                sealXInput = (pct / 100f).coerceIn(0f, maxXPct / 100f)
                                                sealFreeInput = true
                                            }
                                        },
                                        label = { Text("横向 %", fontSize = 11.sp) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        colors = fieldColors()
                                    )
                                    OutlinedTextField(
                                        value = yEdit ?: (sealYInput * 100f).toInt().toString(),
                                        onValueChange = { s ->
                                            val digits = s.filter { it in '0'..'9' }.take(3)
                                            yEdit = digits
                                            digits.toFloatOrNull()?.let { pct ->
                                                sealYInput = (pct / 100f).coerceIn(0f, maxYPct / 100f)
                                                sealFreeInput = true
                                            }
                                        },
                                        label = { Text("纵向 %", fontSize = 11.sp) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        colors = fieldColors()
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "可输入 0–${maxXPct.toInt()}（横向）· 0–${maxYPct.toInt()}（纵向），超出自动收到边界",
                                    fontSize = 10.sp,
                                    color = MutedText,
                                    lineHeight = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "开启后印章浮于所有内容之上，位置由此处拖拽定位；关闭则随落款（横排钤款旁、竖排钤款下）。",
                        fontSize = 11.sp,
                        color = MutedText,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    vm.updateStyle {
                        it.copy(
                            sealText = sealInput.trim(),
                            sealFree = sealFreeInput,
                            sealPosX = sealXInput,
                            sealPosY = sealYInput
                        )
                    }
                    sealDialog = false
                }) { Text("确定", color = Cinnabar) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { sealDialog = false }) {
                    Text("取消", color = MutedText)
                }
            }
        )
    }
}

@Composable
private fun LayoutTab(state: EditorUiState, vm: CardViewModel) {
    val style = state.style
    PanelScroll {
        SectionLabel("画幅比例")
        ChipFlow(
            labels = CardRatio.entries.map { it.label },
            selected = setOf(style.ratio.label),
            onToggle = { label ->
                CardRatio.entries.firstOrNull { it.label == label }
                    ?.let { ratio -> vm.updateStyle { it.copy(ratio = ratio) } }
            }
        )
        SectionLabel("日期")
        ToggleRow("显示日期", state.content.showDate) { v -> vm.updateContent { it.copy(showDate = v) } }
        if (state.content.showDate) {
            ToggleRow("农历日期", state.content.lunarDate) { v -> vm.updateContent { it.copy(lunarDate = v) } }
            if (state.content.lunarDate) {
                Text(
                    "今日农历：" + zijian.app.domain.LunarCalendar.formatToday(),
                    fontSize = 12.sp,
                    color = GoldLeaf,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                OutlinedTextField(
                    value = state.content.dateText,
                    onValueChange = { d -> vm.updateContent { it.copy(dateText = d) } },
                    label = { Text("日期文字") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors()
                )
            }
        }
        SectionLabel("重置")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionChip("恢复默认主题", false, onClick = vm::resetStyle)
            if (style.presetId != null) {
                OptionChip("还原此预设", false) { vm.applyPreset(style.presetId) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "保存导出 1440px 宽高清 PNG，存入相册 Pictures/字笺；分享走系统面板。所有搭配实时预览、自动记忆。",
            fontSize = 11.sp,
            color = MutedText,
            lineHeight = 17.sp
        )
    }
}