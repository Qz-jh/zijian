package zijian.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import zijian.app.domain.ColorUtil
import zijian.app.ui.theme.Cinnabar
import zijian.app.ui.theme.InkOutline
import zijian.app.ui.theme.InkSurface2
import zijian.app.ui.theme.MutedText
import zijian.app.ui.theme.PaperCream
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(12.dp).background(Cinnabar, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 12.sp, letterSpacing = 2.sp, color = MutedText)
    }
}

@Composable
fun OptionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else InkSurface2,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) Cinnabar else InkOutline
        )
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            fontSize = 13.sp,
            color = if (selected) PaperCream else MutedText
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlow(
    labels: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEach { label ->
            OptionChip(label, label in selected) { onToggle(label) }
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    snap: Float = 0f,
    onChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var lastTick by remember { mutableIntStateOf((value * 20).toInt()) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = MutedText, modifier = Modifier.width(44.dp))
        Slider(
            value = value,
            onValueChange = { raw ->
                val v = if (snap > 0f) {
                    (round(raw / snap) * snap).coerceIn(range.start, range.endInclusive)
                } else {
                    raw
                }
                val tick = (v * 20).toInt()
                if (tick != lastTick) {
                    lastTick = tick
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onChange(v)
            },
            valueRange = range,
            steps = steps,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(
                thumbColor = Cinnabar,
                activeTrackColor = Cinnabar,
                inactiveTrackColor = InkOutline
            )
        )
        Text(
            display,
            fontSize = 12.sp,
            color = PaperCream,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(48.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = PaperCream, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = PaperCream,
                checkedTrackColor = Cinnabar,
                uncheckedThumbColor = MutedText,
                uncheckedTrackColor = InkSurface2,
                uncheckedBorderColor = InkOutline
            )
        )
    }
}

@Composable
fun ColorField(
    label: String,
    argb: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = MutedText, modifier = Modifier.width(76.dp))
        Box(
            Modifier.size(26.dp).clip(CircleShape)
                .background(Color(argb))
                .border(1.5.dp, InkOutline, CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            ColorUtil.toHex(argb),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = PaperCream
        )
    }
}

private val HueStops = listOf(
    Color(0xFFFF0000), Color(0xFFFFFF00), Color(0xFF00FF00), Color(0xFF00FFFF),
    Color(0xFF0000FF), Color(0xFFFF00FF), Color(0xFFFF0000)
)

private fun pickWheel(pos: Offset, r: Float, onPick: (Float, Float) -> Unit) {
    val d = pos - Offset(r, r)
    val h = ((atan2(d.y, d.x) * 180f / PI.toFloat()) + 360f) % 360f
    val s = (d.getDistance() / r).coerceIn(0f, 1f)
    onPick(h, s)
}

/** 圆形调色盘：角度 = 色相，半径 = 饱和度（中心浅、边缘艳）。 */
@Composable
private fun ColorWheel(
    hue: Float,
    sat: Float,
    modifier: Modifier = Modifier,
    onPick: (Float, Float) -> Unit
) {
    Canvas(
        modifier
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { pos -> pickWheel(pos, size.width / 2f, onPick) }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos -> pickWheel(pos, size.width / 2f, onPick) },
                    onDrag = { change, _ -> pickWheel(change.position, size.width / 2f, onPick) }
                )
            }
    ) {
        val r = size.minDimension / 2f
        val c = Offset(r, r)
        drawCircle(Brush.sweepGradient(HueStops, center = c), r, c)
        drawCircle(
            Brush.radialGradient(listOf(Color.White, Color.Transparent), center = c, radius = r),
            r, c
        )
        val ang = hue * PI.toFloat() / 180f
        val pos = c + Offset(cos(ang), sin(ang)) * (sat * r)
        drawCircle(Color.Black.copy(alpha = 0.3f), 9.dp.toPx(), pos, style = Stroke(1.dp.toPx()))
        drawCircle(Color.White, 7.dp.toPx(), pos, style = Stroke(2.5.dp.toPx()))
    }
}

/** 渐变取色条：拖动/点按取 0..1 分数，白色圆钮指示当前位置。 */
@Composable
private fun GradientBar(
    label: String,
    fraction: Float,
    colors: List<Color>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label, fontSize = 11.sp, color = MutedText, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(13.dp))
                .border(1.dp, InkOutline, RoundedCornerShape(13.dp))
                .pointerInput(Unit) {
                    detectTapGestures { onChange((it.x / size.width).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { onChange((it.x / size.width).coerceIn(0f, 1f)) },
                        onDrag = { c, _ -> onChange((c.position.x / size.width).coerceIn(0f, 1f)) }
                    )
                }
        ) {
            val barW = maxWidth
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(
                    Brush.horizontalGradient(colors),
                    cornerRadius = CornerRadius(size.height / 2f)
                )
            }
            Box(
                Modifier.align(Alignment.CenterStart)
                    .offset(x = barW * fraction.coerceIn(0f, 1f) - 9.dp)
                    .size(18.dp).clip(CircleShape).background(Color.White)
                    .border(1.5.dp, InkOutline, CircleShape)
            )
        }
    }
}

@Composable
fun ColorPickerDialog(
    initial: Long,
    title: String,
    onDismiss: () -> Unit,
    clearLabel: String? = null,
    onClear: (() -> Unit)? = null,
    onPick: (Long) -> Unit,
    switchLabels: Pair<String, String>? = null,
    initial2: Long = initial,
    clearLabel2: String? = null,
    onClear2: (() -> Unit)? = null,
    onPick2: ((Long) -> Unit)? = null
) {
    var mode by remember { mutableIntStateOf(0) }
    val activeInitial = if (mode == 0) initial else initial2
    val activeClearLabel = if (mode == 0) clearLabel else clearLabel2
    val activeOnClear = if (mode == 0) onClear else onClear2
    val activeOnPick = if (mode == 0) onPick else (onPick2 ?: onPick)

    val initHsv = remember(activeInitial) { ColorUtil.rgbToHsv(activeInitial) }
    var hue by remember(activeInitial) { mutableFloatStateOf(initHsv[0]) }
    var sat by remember(activeInitial) { mutableFloatStateOf(initHsv[1]) }
    var value by remember(activeInitial) { mutableFloatStateOf(initHsv[2]) }
    val current = ColorUtil.hsvToArgb(hue, sat, value)

    var inputText by remember(activeInitial) { mutableStateOf(ColorUtil.toHex(activeInitial)) }
    var inputFocused by remember { mutableStateOf(false) }
    var inputError by remember { mutableStateOf(false) }
    LaunchedEffect(hue, sat, value) {
        if (!inputFocused) {
            inputText = ColorUtil.toHex(ColorUtil.hsvToArgb(hue, sat, value))
            inputError = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                            .background(Color(current))
                            .border(1.dp, InkOutline, RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(title, fontSize = 15.sp, color = PaperCream)
                        Text(
                            "${ColorUtil.toHex(current)} · ${ColorUtil.toRgbString(current)}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MutedText
                        )
                    }
                }
                if (switchLabels != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OptionChip(switchLabels.first, mode == 0) { mode = 0 }
                        OptionChip(switchLabels.second, mode == 1) { mode = 1 }
                    }
                }
                Spacer(Modifier.height(16.dp))
                ColorWheel(
                    hue = hue,
                    sat = sat,
                    modifier = Modifier.align(Alignment.CenterHorizontally).size(216.dp)
                ) { h, s -> hue = h; sat = s }
                Spacer(Modifier.height(16.dp))
                GradientBar(
                    "饱和度 · 浅 → 艳", sat,
                    listOf(Color(ColorUtil.hsvToArgb(hue, 0f, value)), Color(ColorUtil.hsvToArgb(hue, 1f, value)))
                ) { sat = it }
                Spacer(Modifier.height(10.dp))
                GradientBar(
                    "明度 · 明 → 暗", value,
                    listOf(Color(ColorUtil.hsvToArgb(hue, sat, 1f)), Color(ColorUtil.hsvToArgb(hue, sat, 0f)))
                ) { value = it }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { txt ->
                        inputText = txt
                        val parsed = ColorUtil.parseColorInput(txt)
                        if (parsed != null) {
                            val hsv = ColorUtil.rgbToHsv(parsed)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                            inputError = false
                        } else {
                            inputError = txt.isNotBlank()
                        }
                    },
                    label = { Text("手动输入颜色") },
                    placeholder = { Text("#C8402F 或 rgb(200,64,47)", color = MutedText.copy(alpha = 0.6f)) },
                    singleLine = true,
                    isError = inputError,
                    supportingText = if (inputError) {
                        { Text("格式：#RRGGBB 或 rgb(r,g,b)", fontSize = 11.sp) }
                    } else null,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { inputFocused = it.isFocused },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cinnabar,
                        unfocusedBorderColor = InkOutline,
                        cursorColor = Cinnabar,
                        focusedTextColor = PaperCream,
                        unfocusedTextColor = PaperCream,
                        focusedLabelColor = MutedText,
                        unfocusedLabelColor = MutedText
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (activeClearLabel != null && activeOnClear != null) {
                        TextButton(onClick = { activeOnClear(); onDismiss() }) {
                            Text(activeClearLabel, color = MutedText, fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    TextButton(onClick = onDismiss) { Text("取消", color = MutedText) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { activeOnPick(current); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = Cinnabar)
                    ) { Text("确定") }
                }
            }
        }
    }
}