package com.example.openshelf.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.openshelf.model.BOOOQD_NAV_PRESETS
import com.example.openshelf.model.BottomNavPrefs
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.NavBarPreset
import com.example.openshelf.model.NavFontWeightMode
import com.example.openshelf.model.NavSelectedBorderStyle
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class PreviewTabSpec(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val PREVIEW_TABS = listOf(
    PreviewTabSpec("HOME", "Home", "হোম", BoooqdModernIcons.HomeFilled, BoooqdModernIcons.HomeOutline),
    PreviewTabSpec("BROWSE", "Explore", "এক্সপ্লোর", BoooqdModernIcons.ExploreFilled, BoooqdModernIcons.ExploreOutline),
    PreviewTabSpec("UPLOAD", "Upload", "আপলোড", BoooqdModernIcons.UploadFilled, BoooqdModernIcons.UploadOutline),
    PreviewTabSpec("LIBRARY", "Library", "লাইব্রেরি", BoooqdModernIcons.LibraryFilled, BoooqdModernIcons.LibraryOutline),
    PreviewTabSpec("PROFILE", "You", "প্রোফাইল", BoooqdModernIcons.UserFilled, BoooqdModernIcons.UserOutline),
)

private enum class StudioInspectorTab(val labelEn: String, val labelBn: String, val icon: ImageVector) {
    TABS("Tabs", "ট্যাব", Icons.Rounded.ViewCarousel),
    SIZE("Size", "সাইজ", Icons.Rounded.Straighten),
    GLASS("Glass", "গ্লাস", Icons.Rounded.BlurOn),
    BORDER("Border", "বর্ডার", Icons.Rounded.BorderStyle),
}

private fun NavFontWeightMode.toComposeWeight(): FontWeight = when (this) {
    NavFontWeightMode.REGULAR -> FontWeight.Normal
    NavFontWeightMode.MEDIUM -> FontWeight.Medium
    NavFontWeightMode.SEMIBOLD -> FontWeight.SemiBold
    NavFontWeightMode.BOLD -> FontWeight.Bold
    NavFontWeightMode.EXTRABOLD -> FontWeight.ExtraBold
}

/**
 * Interactive reference preview stage that mirrors every single BottomNavPrefs value live.
 * Uses a static sibling backdrop with safe API 31+ Modifier.blur (zero GraphicsLayer recursion).
 * When deblurInsideLens is enabled, only the active pill reveals the sharp unblurred background.
 */
@Composable
fun NavBarLivePreviewStage(
    navPrefs: BottomNavPrefs,
    isDark: Boolean,
    isBn: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val visibleTabs = remember(navPrefs.hiddenTabs) {
        val filtered = PREVIEW_TABS.filter { it.key !in navPrefs.hiddenTabs }
        if (filtered.size >= 2) filtered else PREVIEW_TABS.take(2)
    }
    var activeKey by remember { mutableStateOf("HOME") }
    val activeIdx = visibleTabs.indexOfFirst { it.key == activeKey }.let { if (it >= 0) it else 0 }

    var hoveredIdx by remember { mutableStateOf<Int?>(null) }
    var tapPulse by remember { mutableIntStateOf(0) }
    var tapActive by remember { mutableStateOf(false) }

    LaunchedEffect(tapPulse) {
        if (tapPulse > 0) {
            tapActive = true
            delay(520L)
            tapActive = false
        }
    }

    val stageShape = RoundedCornerShape(24.dp)
    val stageBg = if (isDark) Color(0xFF0A0A0D) else Color(0xFFF3F4F8)
    val barBgBase = if (isDark) Color(0xFF141418) else Color(0xFFFFFFFF)
    val barBorderBase = if (isDark) Color.White else Color.Black
    val barShape = RoundedCornerShape(navPrefs.barRoundnessDp.dp)
    val lensShape = RoundedCornerShape(navPrefs.selectedRoundnessDp.dp)

    val showLens = navPrefs.indicatorAlwaysVisible || hoveredIdx != null || tapActive
    val lensVisibility by animateFloatAsState(
        targetValue = if (showLens) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "preview_lens_vis",
    )
    val lensScale by animateFloatAsState(
        targetValue = if (showLens) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "preview_lens_scale",
    )

    val animatedActiveSlot by animateFloatAsState(
        targetValue = (hoveredIdx ?: activeIdx).toFloat(),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "preview_active_slot",
    )

    val activePresetName = remember(navPrefs.activePresetId, isBn) {
        val found = BOOOQD_NAV_PRESETS.firstOrNull { it.id == navPrefs.activePresetId }
        if (found != null) {
            if (isBn) found.nameBn else found.nameEn
        } else {
            if (isBn) "কাস্টম" else "Custom"
        }
    }

    Surface(
        shape = stageShape,
        color = stageBg,
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("nav_studio_live_preview"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(stageShape),
        ) {
            // 1. Sharp vivid editorial shelf artwork behind the bar
            PreviewEditorialBackdrop(
                isDark = isDark,
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize(),
            )

            // Minimal active preset name tag (no cluttered hints)
            Text(
                text = activePresetName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF111318).copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )

            // 2. Actual miniature floating bottom bar aligned at bottom
            val barHeight = navPrefs.barHeightDp.dp
            val orbGap = if (navPrefs.showHubOrb) 8.dp else 0.dp

            BoxWithConstraints(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                val targetRowW = maxWidth * navPrefs.barWidthFraction
                val orbSize = if (navPrefs.showHubOrb) (barHeight - 2.dp).coerceIn(44.dp, 64.dp) else 0.dp
                val capsuleW = (targetRowW - orbSize - orbGap).coerceAtLeast(150.dp)

                Row(
                    modifier = Modifier.width(targetRowW),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    val isSolid2dPreview = navPrefs.barBgOpacity >= 0.96f && navPrefs.barBlurStrength <= 0.05f
                    // Main capsule bar
                    BoxWithConstraints(
                        modifier = Modifier
                            .width(capsuleW)
                            .height(barHeight)
                            .then(
                                if (!isSolid2dPreview) {
                                    Modifier.shadow(
                                        elevation = if (isDark) 6.dp else 10.dp,
                                        shape = barShape,
                                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                                        spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clip(barShape),
                    ) {
                        val capW = maxWidth
                        val padH = 5.dp
                        val innerW = (capW - padH * 2).coerceAtLeast(40.dp)
                        val slotW = innerW / visibleTabs.size.coerceAtLeast(1)
                        val lensW = slotW.coerceAtLeast(44.dp)
                        val lensH = (barHeight - 8.dp).coerceAtLeast(36.dp)
                        val lensOffsetX = padH + slotW * animatedActiveSlot + (slotW - lensW) * 0.5f

                        // Solid 2D / blurred bar layer with selective DstOut transparent cutout strictly under active lens
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (navPrefs.deblurInsideLens) {
                                        Modifier
                                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                            .drawWithContent {
                                                drawContent()
                                                if (lensVisibility > 0.01f) {
                                                    val cutW = lensW.toPx() * lensScale
                                                    val cutH = lensH.toPx() * lensScale
                                                    val centerX = (lensOffsetX + lensW * 0.5f).toPx()
                                                    val centerY = (barHeight * 0.5f).toPx()
                                                    val cutR = minOf(
                                                        navPrefs.selectedRoundnessDp.dp.toPx() * lensScale,
                                                        minOf(cutW, cutH) * 0.5f,
                                                    ).coerceAtLeast(0f)
                                                    drawRoundRect(
                                                        color = Color.Black.copy(alpha = lensVisibility.coerceIn(0f, 1f)),
                                                        topLeft = Offset(centerX - cutW * 0.5f, centerY - cutH * 0.5f),
                                                        size = Size(cutW, cutH),
                                                        cornerRadius = CornerRadius(cutR, cutR),
                                                        blendMode = BlendMode.DstOut,
                                                    )
                                                }
                                            }
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            if (!isSolid2dPreview) {
                                PreviewEditorialBackdrop(
                                    isDark = isDark,
                                    accentColor = accentColor,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && navPrefs.barBlurStrength > 0.02f) {
                                                Modifier.blur((navPrefs.barBlurStrength * 18f).dp)
                                            } else {
                                                Modifier
                                            },
                                        ),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        (if (isSolid2dPreview && isDark) Color(0xFF121318) else barBgBase)
                                            .copy(alpha = navPrefs.barBgOpacity.coerceIn(0.05f, 1.0f)),
                                    ),
                            )
                            if (!isSolid2dPreview) {
                                // Subtle soft tint without harsh glare on OLED black
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = if (isDark) 0.02f else 0.16f),
                                                Color.Transparent,
                                                accentColor.copy(alpha = if (isDark) 0.04f else 0.03f),
                                            ),
                                        ),
                                    )
                                }
                            }
                            // Capsule outer border (crisp 2D edge)
                            if (navPrefs.barBorderWidthDp > 0.05f && navPrefs.barBorderOpacity > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(
                                            width = navPrefs.barBorderWidthDp.dp,
                                            color = barBorderBase.copy(alpha = navPrefs.barBorderOpacity),
                                            shape = barShape,
                                        ),
                                )
                            }
                        }

                        // Sliding circular lens (deblurs locally when enabled!)
                        if (lensVisibility > 0.01f) {

                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = lensOffsetX.roundToPx(),
                                            y = ((barHeight - lensH) * 0.5f).roundToPx(),
                                        )
                                    }
                                    .size(width = lensW, height = lensH)
                                    .graphicsLayer {
                                        alpha = lensVisibility
                                        scaleX = lensScale
                                        scaleY = lensScale
                                    }
                                    .clip(lensShape)
                                    .background(
                                        if (navPrefs.deblurInsideLens) {
                                            accentColor.copy(alpha = if (isDark) 0.14f else 0.10f)
                                        } else {
                                            (if (isDark) Color.White else accentColor).copy(
                                                alpha = if (isDark) 0.10f else 0.09f,
                                            )
                                        },
                                    ),
                            ) {
                                // Visual sharp local deblur cue (vivid inner refraction rings without harsh white shine)
                                if (navPrefs.deblurInsideLens) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val cx = size.width * 0.5f
                                        val cy = size.height * 0.5f
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    accentColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                                                    Color.Transparent,
                                                ),
                                                center = Offset(cx, cy),
                                                radius = maxOf(size.width, size.height) * 0.65f,
                                            ),
                                            radius = maxOf(size.width, size.height) * 0.65f,
                                            center = Offset(cx, cy),
                                        )
                                    }
                                }

                                // Pixel-identical shared border style renderer!
                                BoooqdSelectedBorderOverlay(
                                    style = navPrefs.selectedBorderStyle,
                                    roundnessDp = navPrefs.selectedRoundnessDp,
                                    borderWidthDp = navPrefs.selectedBorderWidthDp,
                                    borderOpacity = navPrefs.selectedBorderOpacity,
                                    accentTint = accentColor,
                                    isDark = isDark,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        // Tab icons & labels row
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = padH),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            visibleTabs.forEachIndexed { idx, spec ->
                                val isSelected = idx == activeIdx
                                val tint by animateColorAsState(
                                    targetValue = when {
                                        isSelected -> accentColor
                                        isDark -> Color.White.copy(alpha = 0.68f)
                                        else -> Color(0xFF1F2329).copy(alpha = 0.72f)
                                    },
                                    animationSpec = tween(160),
                                    label = "preview_tab_tint",
                                )
                                val showThisLabel = navPrefs.showLabels && (!navPrefs.activeLabelOnly || isSelected)

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(lensShape)
                                        .pointerInput(idx) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    when (event.type) {
                                                        PointerEventType.Enter -> hoveredIdx = idx
                                                        PointerEventType.Exit -> if (hoveredIdx == idx) hoveredIdx = null
                                                    }
                                                }
                                            }
                                        }
                                        .clickable(
                                            interactionSource = remember(spec.key) { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            activeKey = spec.key
                                            tapPulse += 1
                                        },
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) spec.selectedIcon else spec.unselectedIcon,
                                            contentDescription = if (isBn) spec.labelBn else spec.labelEn,
                                            tint = tint,
                                            modifier = Modifier.size(navPrefs.iconSizeDp.dp),
                                        )
                                        if (showThisLabel) {
                                            Spacer(Modifier.height(1.dp))
                                            Text(
                                                text = if (isBn) spec.labelBn else spec.labelEn,
                                                fontSize = navPrefs.labelSizeSp.sp,
                                                lineHeight = (navPrefs.labelSizeSp + 2f).sp,
                                                fontWeight = if (isSelected) navPrefs.fontWeight.toComposeWeight() else FontWeight.Medium,
                                                color = tint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Optional Hub "More" orb preview
                    if (navPrefs.showHubOrb) {
                        Spacer(Modifier.width(orbGap))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(orbSize)
                                .clip(CircleShape)
                                .background(barBgBase.copy(alpha = navPrefs.barBgOpacity))
                                .then(
                                    if (navPrefs.barBorderWidthDp > 0.05f && navPrefs.barBorderOpacity > 0.01f) {
                                        Modifier.border(
                                            width = navPrefs.barBorderWidthDp.dp,
                                            color = barBorderBase.copy(alpha = navPrefs.barBorderOpacity),
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = if (isBn) "আরও" else "More",
                                tint = if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF1F2329),
                                modifier = Modifier.size((navPrefs.iconSizeDp + 1f).dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewEditorialBackdrop(
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val bgTop = if (isDark) Color(0xFF12101A) else Color(0xFFE7ECF8)
    val bgBottom = if (isDark) Color(0xFF0A0A0D) else Color(0xFFF6F7FB)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(listOf(bgTop, bgBottom)),
        )
        // Rich colorful book-spine ribbons so glass opacity & deblur are instantly visible
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = if (isDark) 0.58f else 0.42f), Color.Transparent),
                center = Offset(w * 0.22f, h * 0.72f),
                radius = w * 0.44f,
            ),
            radius = w * 0.44f,
            center = Offset(w * 0.22f, h * 0.72f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38BDF8).copy(alpha = if (isDark) 0.42f else 0.34f), Color.Transparent),
                center = Offset(w * 0.78f, h * 0.65f),
                radius = w * 0.38f,
            ),
            radius = w * 0.38f,
            center = Offset(w * 0.78f, h * 0.65f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF59E0B).copy(alpha = if (isDark) 0.32f else 0.28f), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.85f),
                radius = w * 0.30f,
            ),
            radius = w * 0.30f,
            center = Offset(w * 0.50f, h * 0.85f),
        )
        // Minimal editorial book cover silhouettes positioned behind the floating bar
        val covers = listOf(
            Triple(0.06f, 0.30f, accentColor.copy(alpha = if (isDark) 0.55f else 0.45f)),
            Triple(0.28f, 0.24f, Color(0xFF6366F1).copy(alpha = if (isDark) 0.50f else 0.38f)),
            Triple(0.50f, 0.28f, Color(0xFF0EA5E9).copy(alpha = if (isDark) 0.48f else 0.36f)),
            Triple(0.72f, 0.22f, Color(0xFFEC4899).copy(alpha = if (isDark) 0.46f else 0.34f)),
        )
        covers.forEach { (fx, fy, col) ->
            drawRoundRect(
                color = col,
                topLeft = Offset(w * fx, h * fy),
                size = Size(w * 0.19f, h * 0.64f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            )
            // Tiny title line accents inside each book cover
            drawRoundRect(
                color = Color.White.copy(alpha = if (isDark) 0.30f else 0.55f),
                topLeft = Offset(w * fx + 10.dp.toPx(), h * fy + 14.dp.toPx()),
                size = Size(w * 0.11f, 5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = if (isDark) 0.18f else 0.35f),
                topLeft = Offset(w * fx + 10.dp.toPx(), h * fy + 24.dp.toPx()),
                size = Size(w * 0.08f, 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

/**
 * Horizontal carousel showcasing all 20 distinct navigation bar style presets with visual silhouettes.
 */
@Composable
fun NavBarPresetsCarousel(
    activePresetId: String,
    isDark: Boolean,
    isBn: Boolean,
    useBnDigits: Boolean,
    accentColor: Color,
    onApplyPreset: (NavBarPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (isBn) "স্টাইল" else "Style",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(BOOOQD_NAV_PRESETS, key = { it.id }) { preset ->
                val selected = preset.id == activePresetId
                PresetMiniCard(
                    preset = preset,
                    selected = selected,
                    isDark = isDark,
                    isBn = isBn,
                    accentColor = accentColor,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onApplyPreset(preset)
                    },
                )
            }
        }
    }
}

@Composable
private fun PresetMiniCard(
    preset: NavBarPreset,
    selected: Boolean,
    isDark: Boolean,
    isBn: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val p = preset.prefs
    val cardBg = if (selected) {
        accentColor.copy(alpha = if (isDark) 0.18f else 0.10f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.05f)
    } else {
        Color.Black.copy(alpha = 0.035f)
    }
    val borderColor = if (selected) {
        accentColor.copy(alpha = 0.85f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.07f)
    }
    val miniBarShape = RoundedCornerShape((p.barRoundnessDp * 0.42f).coerceIn(2f, 16f).dp)
    val miniLensShape = RoundedCornerShape((p.selectedRoundnessDp * 0.40f).coerceIn(2f, 12f).dp)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(if (selected) 1.5.dp else 0.75.dp, borderColor),
        modifier = Modifier
            .width(126.dp)
            .minimumInteractiveComponentSize()
            .testTag("nav_preset_${preset.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(4.dp)
                .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            if (isDark) {
                                listOf(accentColor.copy(alpha = 0.22f), Color(0xFF1A1D28))
                            } else {
                                listOf(accentColor.copy(alpha = 0.14f), Color(0xFFE7ECF6))
                            },
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(miniBarShape)
                            .background(
                                (if (isDark) Color(0xFF121216) else Color.White).copy(
                                    alpha = p.barBgOpacity.coerceIn(0.18f, 1.0f),
                                ),
                            )
                            .border(
                                width = (p.barBorderWidthDp * 0.65f).coerceAtLeast(0.4f).dp,
                                color = (if (isDark) Color.White else Color.Black).copy(
                                    alpha = p.barBorderOpacity.coerceIn(0.06f, 0.55f),
                                ),
                                shape = miniBarShape,
                            )
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            repeat(4) { i ->
                                val active = i == 0
                                Box(
                                    modifier = Modifier
                                        .size(width = if (active) 18.dp else 10.dp, height = 14.dp)
                                        .clip(miniLensShape)
                                        .background(
                                            if (active && p.selectedBorderStyle == NavSelectedBorderStyle.FILL_PILL) {
                                                accentColor.copy(alpha = 0.28f)
                                            } else {
                                                Color.Transparent
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (active && p.selectedBorderStyle != NavSelectedBorderStyle.NONE) {
                                        BoooqdSelectedBorderOverlay(
                                            style = p.selectedBorderStyle,
                                            roundnessDp = (p.selectedRoundnessDp * 0.40f).coerceIn(2f, 12f),
                                            borderWidthDp = (p.selectedBorderWidthDp * 0.7f).coerceIn(0.5f, 2.2f),
                                            borderOpacity = p.selectedBorderOpacity.coerceAtLeast(0.5f),
                                            accentTint = accentColor,
                                            isDark = isDark,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(if (active) 6.dp else 4.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) accentColor
                                                else (if (isDark) Color.White else Color.Black).copy(alpha = 0.35f),
                                            ),
                                    )
                                }
                            }
                        }
                    }
                    if (p.showHubOrb) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    (if (isDark) Color(0xFF121216) else Color.White).copy(
                                        alpha = p.barBgOpacity.coerceIn(0.22f, 0.92f),
                                    ),
                                )
                                .border(
                                    width = 0.5.dp,
                                    color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.16f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = if (isBn) preset.nameBn else preset.nameEn,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
        }
    }
}

/**
 * 4-tab insanely detailed navigation bar studio inspector:
 * Tabs (show/hide icons, labels, hub orb, lens mode), Size (height, width, roundness, icon/label size, weight),
 * Glass (opacity, blur, bar border), Border (10 styles, selected roundness, thickness, opacity).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavBarStudioInspector(
    navPrefs: BottomNavPrefs,
    isDark: Boolean,
    isBn: Boolean,
    useBnDigits: Boolean,
    onChange: (BottomNavPrefs) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    var activeTab by remember { mutableStateOf(StudioInspectorTab.TABS) }
    val glass = LocalBoooqdGlass.current

    fun update(block: BottomNavPrefs.() -> BottomNavPrefs) {
        onChange(navPrefs.block().copy(activePresetId = "custom").clamped())
    }

    BoooqdGlassSurface(
        shape = RoundedCornerShape(24.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header row with title + Reset button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = if (isBn) "নেভিগেশন বার স্টাইল" else "Navigation Bar Style",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    onClick = onReset,
                    shape = CircleShape,
                    color = if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nav_studio_reset_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.RestartAlt,
                            contentDescription = if (isBn) "রিসেট করুন" else "Reset",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isBn) "রিসেট" else "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Sleek 4-tab segmented switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StudioInspectorTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        onClick = { activeTab = tab },
                        shape = CircleShape,
                        color = if (selected) accent else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("nav_studio_tab_${tab.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isBn) tab.labelBn else tab.labelEn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Tab body
            when (activeTab) {
                StudioInspectorTab.TABS -> {
                    Text(
                        text = if (isBn) "আইকন" else "Icons",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PREVIEW_TABS.forEach { spec ->
                            val isVisible = spec.key !in navPrefs.hiddenTabs
                            val visibleCount = PREVIEW_TABS.count { it.key !in navPrefs.hiddenTabs }
                            val canToggleOff = !isVisible || visibleCount > 2
                            BoooqdFilterChip(
                                selected = isVisible,
                                onClick = {
                                    if (canToggleOff) {
                                        val nextHidden = navPrefs.hiddenTabs.toMutableSet()
                                        if (isVisible) nextHidden.add(spec.key) else nextHidden.remove(spec.key)
                                        update { copy(hiddenTabs = nextHidden) }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isVisible) spec.selectedIcon else spec.unselectedIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(if (isBn) spec.labelBn else spec.labelEn) },
                                modifier = Modifier
                                    .alpha(if (canToggleOff) 1f else 0.6f)
                                    .testTag("nav_studio_toggle_${spec.key.lowercase()}"),
                            )
                        }
                    }

                    StudioSwitchRow(
                        title = if (isBn) "More বাটন" else "More Orb",
                        checked = navPrefs.showHubOrb,
                        testTag = "nav_studio_hub_orb",
                        onCheckedChange = { update { copy(showHubOrb = it) } },
                    )
                    StudioSwitchRow(
                        title = if (isBn) "লেবেল" else "Labels",
                        checked = navPrefs.showLabels,
                        testTag = "nav_studio_show_labels",
                        onCheckedChange = { update { copy(showLabels = it) } },
                    )
                    if (navPrefs.showLabels) {
                        StudioSwitchRow(
                            title = if (isBn) "শুধু সিলেক্টেড লেবেল" else "Active Label Only",
                            checked = navPrefs.activeLabelOnly,
                            testTag = "nav_studio_active_label_only",
                            onCheckedChange = { update { copy(activeLabelOnly = it) } },
                        )
                    }
                    StudioSwitchRow(
                        title = if (isBn) "শুধু টাচে গ্লাস পপ" else "Touch-Only Lens",
                        checked = !navPrefs.indicatorAlwaysVisible,
                        testTag = "nav_studio_touch_only",
                        onCheckedChange = { update { copy(indicatorAlwaysVisible = !it) } },
                    )
                    StudioSwitchRow(
                        title = if (isBn) "সার্কেলে ডিব্লার" else "Deblur Circle",
                        checked = navPrefs.deblurInsideLens,
                        testTag = "nav_studio_deblur_lens",
                        onCheckedChange = { update { copy(deblurInsideLens = it) } },
                    )
                }

                StudioInspectorTab.SIZE -> {
                    StudioSliderRow(
                        label = if (isBn) "উচ্চতা" else "Height",
                        valueLabel = "${Formatters.number(navPrefs.barHeightDp.roundToInt(), useBnDigits)} dp",
                        value = navPrefs.barHeightDp,
                        range = 48f..74f,
                        testTag = "nav_studio_height_slider",
                        onValueChange = { update { copy(barHeightDp = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "প্রস্থ" else "Width",
                        valueLabel = "${Formatters.number((navPrefs.barWidthFraction * 100f).roundToInt(), useBnDigits)}%",
                        value = navPrefs.barWidthFraction,
                        range = 0.76f..1.0f,
                        testTag = "nav_studio_width_slider",
                        onValueChange = { update { copy(barWidthFraction = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "রাউন্ডনেস" else "Roundness",
                        valueLabel = "${Formatters.number(navPrefs.barRoundnessDp.roundToInt(), useBnDigits)} dp",
                        value = navPrefs.barRoundnessDp,
                        range = 0f..38f,
                        testTag = "nav_studio_roundness_slider",
                        onValueChange = { update { copy(barRoundnessDp = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "আইকন" else "Icon Size",
                        valueLabel = "${Formatters.number(navPrefs.iconSizeDp.roundToInt(), useBnDigits)} dp",
                        value = navPrefs.iconSizeDp,
                        range = 16f..28f,
                        testTag = "nav_studio_icon_size_slider",
                        onValueChange = { update { copy(iconSizeDp = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "লেবেল" else "Label Size",
                        valueLabel = "${String.format("%.1f", navPrefs.labelSizeSp)} sp",
                        value = navPrefs.labelSizeSp,
                        range = 8f..12.5f,
                        testTag = "nav_studio_label_size_slider",
                        onValueChange = { update { copy(labelSizeSp = it) } },
                    )

                    Text(
                        text = if (isBn) "ফন্ট ওয়েট" else "Weight",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NavFontWeightMode.entries.forEach { weightMode ->
                            BoooqdFilterChip(
                                selected = navPrefs.fontWeight == weightMode,
                                onClick = { update { copy(fontWeight = weightMode) } },
                                label = {
                                    Text(
                                        text = if (isBn) weightMode.labelBn else weightMode.labelEn,
                                        fontWeight = weightMode.toComposeWeight(),
                                    )
                                },
                                modifier = Modifier.testTag("nav_studio_weight_${weightMode.name.lowercase()}"),
                            )
                        }
                    }
                }

                StudioInspectorTab.GLASS -> {
                    StudioSliderRow(
                        label = if (isBn) "অপাসিটি" else "Opacity",
                        valueLabel = "${Formatters.number((navPrefs.barBgOpacity * 100f).roundToInt(), useBnDigits)}%",
                        value = navPrefs.barBgOpacity,
                        range = 0.05f..1.0f,
                        testTag = "nav_studio_opacity_slider",
                        onValueChange = { update { copy(barBgOpacity = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "ব্লার" else "Blur",
                        valueLabel = "${Formatters.number((navPrefs.barBlurStrength * 100f).roundToInt(), useBnDigits)}%",
                        value = navPrefs.barBlurStrength,
                        range = 0f..1.0f,
                        testTag = "nav_studio_blur_slider",
                        onValueChange = { update { copy(barBlurStrength = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "বর্ডার পুরুত্ব" else "Border Width",
                        valueLabel = "${String.format("%.2f", navPrefs.barBorderWidthDp)} dp",
                        value = navPrefs.barBorderWidthDp,
                        range = 0f..3.0f,
                        testTag = "nav_studio_bar_border_width_slider",
                        onValueChange = { update { copy(barBorderWidthDp = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "বর্ডার অপাসিটি" else "Border Opacity",
                        valueLabel = "${Formatters.number((navPrefs.barBorderOpacity * 100f).roundToInt(), useBnDigits)}%",
                        value = navPrefs.barBorderOpacity,
                        range = 0f..0.85f,
                        testTag = "nav_studio_bar_border_opacity_slider",
                        onValueChange = { update { copy(barBorderOpacity = it) } },
                    )
                }

                StudioInspectorTab.BORDER -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NavSelectedBorderStyle.entries.forEach { style ->
                            val selected = navPrefs.selectedBorderStyle == style
                            Surface(
                                onClick = { update { copy(selectedBorderStyle = style) } },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    accent.copy(alpha = if (isDark) 0.22f else 0.12f)
                                } else {
                                    if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.4.dp else 0.6.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("nav_studio_border_${style.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(modifier = Modifier.size(width = 24.dp, height = 16.dp)) {
                                        if (style != NavSelectedBorderStyle.NONE) {
                                            BoooqdSelectedBorderOverlay(
                                                style = style,
                                                roundnessDp = 7f,
                                                borderWidthDp = 1.4f,
                                                borderOpacity = 0.92f,
                                                accentTint = accent,
                                                isDark = isDark,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .border(
                                                        0.8.dp,
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                        RoundedCornerShape(7.dp),
                                                    ),
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isBn) style.labelBn else style.labelEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    StudioSliderRow(
                        label = if (isBn) "রাউন্ডনেস" else "Roundness",
                        valueLabel = "${Formatters.number(navPrefs.selectedRoundnessDp.roundToInt(), useBnDigits)} dp",
                        value = navPrefs.selectedRoundnessDp,
                        range = 0f..34f,
                        testTag = "nav_studio_selected_roundness_slider",
                        onValueChange = { update { copy(selectedRoundnessDp = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "পুরুত্ব" else "Thickness",
                        valueLabel = "${String.format("%.1f", navPrefs.selectedBorderWidthDp)} dp",
                        value = navPrefs.selectedBorderWidthDp,
                        range = 0.5f..4.0f,
                        testTag = "nav_studio_selected_width_slider",
                        onValueChange = { update { copy(selectedBorderWidthDp = it) } },
                    )
                    StudioSliderRow(
                        label = if (isBn) "অপাসিটি" else "Opacity",
                        valueLabel = "${Formatters.number((navPrefs.selectedBorderOpacity * 100f).roundToInt(), useBnDigits)}%",
                        value = navPrefs.selectedBorderOpacity,
                        range = 0f..1.0f,
                        testTag = "nav_studio_selected_opacity_slider",
                        onValueChange = { update { copy(selectedBorderOpacity = it) } },
                    )
                    StudioSwitchRow(
                        title = if (isBn) "সবসময় বর্ডার দেখান" else "Always Visible",
                        checked = navPrefs.indicatorAlwaysVisible,
                        testTag = "nav_studio_always_visible",
                        onCheckedChange = { update { copy(indicatorAlwaysVisible = it) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}
