package com.example.openshelf.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.model.AppLang
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

/**
 * Apple PencilKit-style Color, Opacity, and Stroke Width / Eraser Size Picker Sheet.
 * Supports Grid (30 swatches), interactive 2D HSV Spectrum, RGB sliders, Hex readout,
 * and persistent user custom swatches.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfAppleColorPickerSheet(
    selectedColorArgb: Long,
    opacity: Float,
    strokeWidthLevel: Int, // 0..3
    customPaletteArgb: List<Long>,
    showStrokeSizes: Boolean,
    showOpacitySlider: Boolean,
    lang: AppLang,
    onSelectColor: (Long) -> Unit,
    onChangeOpacity: (Float) -> Unit,
    onChangeStrokeLevel: (Int) -> Unit,
    onToggleCustomSwatch: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Grid, 1 = Spectrum, 2 = Sliders

    val initialHsv = remember(selectedColorArgb) { NotebookGeometry.argbToHsv(selectedColorArgb) }
    var hue by remember(selectedColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(selectedColorArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(selectedColorArgb) { mutableFloatStateOf(initialHsv[2]) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.sheetBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(selectedColorArgb).copy(alpha = opacity))
                            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                    Column {
                        Text(
                            text = if (isBn) "কালার ও স্ট্রোক স্টুডিও" else "Colors & Stroke",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = NotebookGeometry.argbToHex(selectedColorArgb),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("color_picker_close_button"),
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                    )
                }
            }

            // Tab selector: Grid / Spectrum / Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    if (isBn) "গ্রিড" else "Grid",
                    if (isBn) "স্পেকট্রাম" else "Spectrum",
                    if (isBn) "স্লাইডার" else "RGB",
                ).forEachIndexed { idx, label ->
                    BoooqdFilterChip(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        fillWidth = true,
                        label = { Text(label) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_tab_$idx"),
                    )
                }
            }

            when (tabIndex) {
                0 -> {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 6,
                    ) {
                        NotebookGeometry.APPLE_COLOR_GRID.forEach { argb ->
                            val isSelected = (argb and 0xFFFFFFL) == (selectedColorArgb and 0xFFFFFFL)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { onSelectColor(argb) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    val lum = Color(argb).let { it.red * 0.3f + it.green * 0.59f + it.blue * 0.11f }
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (lum > 0.6f) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // 2D Saturation x Value square
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                .pointerInput(hue) {
                                    detectTapGestures { pos ->
                                        sat = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        value = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        onSelectColor(NotebookGeometry.hsvToArgb(hue, sat, value))
                                    }
                                }
                                .pointerInput(hue) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        sat = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        value = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        onSelectColor(NotebookGeometry.hsvToArgb(hue, sat, value))
                                    }
                                },
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pureHue = Color(NotebookGeometry.hsvToArgb(hue, 1f, 1f))
                                drawRect(Brush.horizontalGradient(listOf(Color.White, pureHue)))
                                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                                val cx = sat * size.width
                                val cy = (1f - value) * size.height
                                drawCircle(
                                    color = Color.White,
                                    radius = 10.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.5.dp.toPx()),
                                )
                                drawCircle(
                                    color = Color.Black.copy(alpha = 0.45f),
                                    radius = 12.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                        }

                        // Hue bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .pointerInput(Unit) {
                                    detectTapGestures { pos ->
                                        hue = ((pos.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                                        onSelectColor(NotebookGeometry.hsvToArgb(hue, sat, value))
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        hue = ((change.position.x / size.width.toFloat()) * 360f).coerceIn(0f, 360f)
                                        onSelectColor(NotebookGeometry.hsvToArgb(hue, sat, value))
                                    }
                                },
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val rainbow = listOf(
                                    Color.Red, Color.Yellow, Color.Green,
                                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
                                )
                                drawRect(Brush.horizontalGradient(rainbow))
                                val hx = (hue / 360f) * size.width
                                drawCircle(
                                    color = Color.White,
                                    radius = 11.dp.toPx(),
                                    center = Offset(hx, size.height / 2f),
                                    style = Stroke(width = 3.dp.toPx()),
                                )
                            }
                        }
                    }
                }
                else -> {
                    val col = Color(selectedColorArgb)
                    var r = (col.red * 255f).roundToInt()
                    var g = (col.green * 255f).roundToInt()
                    var b = (col.blue * 255f).roundToInt()
                    fun emitRgb(nr: Int, ng: Int, nb: Int) {
                        val packed = (0xFFL shl 24) or ((nr.toLong() and 0xFFL) shl 16) or ((ng.toLong() and 0xFFL) shl 8) or (nb.toLong() and 0xFFL)
                        onSelectColor(packed)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RgbChannelSlider("R", r, Color(0xFFEF4444)) { r = it; emitRgb(r, g, b) }
                        RgbChannelSlider("G", g, Color(0xFF22C55E)) { g = it; emitRgb(r, g, b) }
                        RgbChannelSlider("B", b, Color(0xFF3B82F6)) { b = it; emitRgb(r, g, b) }
                    }
                }
            }

            // Custom Saved Swatches row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isBn) "সংরক্ষিত কালার" else "Saved Swatches",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { onToggleCustomSwatch(selectedColorArgb) },
                        shape = CircleShape,
                        color = glass.pillBg,
                        border = boooqdGlassStroke(width = 0.75.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("save_custom_swatch_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = if (isBn) "কালার যোগ বা সরান" else "Save or remove color",
                            )
                        }
                    }
                    customPaletteArgb.take(7).forEach { swatch ->
                        val active = (swatch and 0xFFFFFFL) == (selectedColorArgb and 0xFFFFFFL)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    if (active) 2.5.dp else 1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape,
                                )
                                .clickable { onSelectColor(swatch) },
                        )
                    }
                }
            }

            if (showOpacitySlider) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isBn) "স্বচ্ছতা (Opacity)" else "Opacity",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = "${(opacity * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Slider(
                        value = opacity.coerceIn(0.15f, 1f),
                        onValueChange = onChangeOpacity,
                        valueRange = 0.15f..1f,
                    )
                }
            }

            if (showStrokeSizes) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) "পেনের পুরুত্ব" else "Stroke Thickness",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val sizes = listOf(2.dp, 5.dp, 9.dp, 14.dp)
                        sizes.forEachIndexed { idx, dotDp ->
                            val selected = strokeWidthLevel == idx
                            Surface(
                                onClick = { onChangeStrokeLevel(idx) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else glass.cardSubtleBg,
                                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else boooqdGlassStroke(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("stroke_size_$idx"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(dotDp)
                                            .clip(CircleShape)
                                            .background(Color(selectedColorArgb).copy(alpha = 0.9f)),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    accent: Color,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(24.dp),
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = MonoFontFamily,
            modifier = Modifier.width(34.dp),
        )
    }
}
