@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)

package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import android.os.Build
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BottomNavGlassStyle
import com.example.openshelf.model.BottomNavPrefs
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.NavFontWeightMode
import com.example.openshelf.model.NavSelectedBorderStyle
import com.example.openshelf.model.UserProfile
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import androidx.compose.foundation.layout.defaultMinSize
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.LocalBoooqdGlassFrost
import com.example.openshelf.ui.theme.PrismWarpTouchState
import com.example.openshelf.ui.theme.boooqdGlassHoverPop
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdPrismLensEffect
import com.example.openshelf.ui.theme.drawPrismWarpGlassInterior
import com.example.openshelf.ui.theme.prismPointerWarp
import com.example.openshelf.ui.theme.rememberPrismShaderHandle
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Shared Transition & Global Shell CompositionLocals
 */
val LocalBoooqdSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalBoooqdAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@Stable
class BoooqdScrollCollapseState {
    var activeTab by mutableStateOf(OpenShelfTab.HOME)
    var collapseFraction by mutableFloatStateOf(0f)
    var collapsedTitle by mutableStateOf("")

    var isActivelyScrolling by mutableStateOf(false)
        private set
    var scrollPulseToken by mutableIntStateOf(0)
        private set
    var isBottomNavHoldRevealed by mutableStateOf(false)
        private set
    var isBottomNavForceRevealed by mutableStateOf(false)
        private set

    @Volatile
    var lastScrollDeltaAtMs: Long = 0L
        private set

    private var accumulatedScrollPx = 0f

    fun reportScroll(tab: OpenShelfTab, title: String, fraction: Float) {
        if (activeTab == tab) {
            if (collapsedTitle != title) collapsedTitle = title
            val clamped = fraction.coerceIn(0f, 1f)
            val crossedThreshold = (collapseFraction > 0.5f) != (clamped > 0.5f) ||
                (collapseFraction > 0.48f) != (clamped > 0.48f)
            if (crossedThreshold || clamped == 0f || clamped == 1f || abs(collapseFraction - clamped) >= 0.04f) {
                collapseFraction = clamped
            }
        }
    }

    fun onVerticalScrollDelta(deltaY: Float) {
        val mag = abs(deltaY)
        if (mag < 0.5f) return
        accumulatedScrollPx += mag
        if (accumulatedScrollPx >= 6f) {
            lastScrollDeltaAtMs = System.nanoTime() / 1_000_000L
            if (isBottomNavHoldRevealed) isBottomNavHoldRevealed = false
            if (isBottomNavForceRevealed) isBottomNavForceRevealed = false
            if (!isActivelyScrolling) {
                isActivelyScrolling = true
                scrollPulseToken++
            }
        }
    }

    fun onVerticalScrollStopped() {
        accumulatedScrollPx = 0f
        if (isActivelyScrolling) {
            isActivelyScrolling = false
        }
    }

    fun revealBottomNav(fromHold: Boolean = false) {
        accumulatedScrollPx = 0f
        isActivelyScrolling = false
        if (fromHold) {
            isBottomNavHoldRevealed = true
        } else {
            isBottomNavForceRevealed = true
        }
    }

    fun onTabChanged(tab: OpenShelfTab, title: String) {
        activeTab = tab
        collapsedTitle = title
        collapseFraction = 0f
        accumulatedScrollPx = 0f
        lastScrollDeltaAtMs = 0L
        isActivelyScrolling = false
        isBottomNavHoldRevealed = false
        isBottomNavForceRevealed = false
    }
}

val LocalBoooqdScrollCollapse = compositionLocalOf<BoooqdScrollCollapseState?> { null }

@Stable
class BoooqdCelebrationController {
    var confettiTrigger by mutableIntStateOf(0)
        private set

    fun fireConfetti() {
        // Sparkling particle burst disabled per user preference
    }
}

val LocalBoooqdCelebration = compositionLocalOf<BoooqdCelebrationController?> { null }

/**
 * Disabled experimental shared-element overlay pass-through: keeps covers strictly anchored in their
 * own layout slots so Home/Top-10 cards can never detach or float over BookDetailScreen.
 */
fun Modifier.boooqdSharedElement(key: String): Modifier = this

fun Modifier.boooqdSharedBounds(key: String): Modifier = this

/**
 * Tab Idea #10: Swipe back anywhere — edge-inward horizontal drag from either left or right bezel
 * that tracks 1:1 with rubber-band feel (`Don't tween while held`) and invokes `onBack` past threshold.
 */
@Composable
fun EdgeSwipeBackWrapper(
    enabled: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }
    var isHeld by remember { mutableStateOf(false) }
    var activeEdgeSign by remember { mutableFloatStateOf(1f) } // +1 from left, -1 from right

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val edgeBezelPx = with(density) { 40.dp.toPx() }
                val triggerPx = with(density) { 96.dp.toPx() }
                val touchSlop = viewConfiguration.touchSlop

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val fromLeft = down.position.x <= edgeBezelPx
                    val fromRight = down.position.x >= size.width - edgeBezelPx
                    if (!fromLeft && !fromRight) return@awaitEachGesture

                    val edgeDir = if (fromLeft) 1f else -1f
                    var totalDx = 0f
                    var totalDy = 0f
                    var draggingBack = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (draggingBack) {
                                isHeld = false
                                val committed = abs(dragOffset.value) >= triggerPx
                                if (committed) {
                                    onBack()
                                }
                                scope.launch {
                                    dragOffset.animateTo(0f, BoooqdMotion.spatialSpring())
                                }
                            }
                            break
                        }
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        if (!draggingBack) {
                            val inward = totalDx * edgeDir
                            if (inward > touchSlop && inward > abs(totalDy) * 1.25f) {
                                draggingBack = true
                                isHeld = true
                                activeEdgeSign = edgeDir
                                change.consume()
                            } else if (abs(totalDy) > touchSlop * 1.4f || totalDx * edgeDir < -touchSlop) {
                                break
                            }
                        } else {
                            change.consume()
                            val inwardPx = (totalDx * edgeDir).coerceAtLeast(0f)
                            val damped = BoooqdMotion.rubberBandOffset(
                                overscrollPx = inwardPx,
                                maxPullPx = 280f,
                                resistance = 0.72f,
                            ) * edgeDir
                            scope.launch { dragOffset.snapTo(damped) }
                        }
                    }
                }
            },
    ) {
        val maxPullPx = with(density) { 140.dp.toPx() }
        val showEdgePill by remember { derivedStateOf { abs(dragOffset.value) > 4f || isHeld } }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val currentOffset = dragOffset.value
                    val progress = (abs(currentOffset) / maxPullPx).coerceIn(0f, 1f)
                    translationX = currentOffset * 0.45f
                    scaleX = 1f - progress * 0.03f
                    scaleY = 1f - progress * 0.03f
                },
        ) {
            content()
        }

        if (showEdgePill) {
            val alignment = if (activeEdgeSign >= 0f) Alignment.CenterStart else Alignment.CenterEnd
            BoooqdGlassSurface(
                shape = CircleShape,
                tone = BoooqdGlassTone.ORB,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(alignment)
                    .size(44.dp)
                    .graphicsLayer {
                        val progress = (abs(dragOffset.value) / maxPullPx).coerceIn(0f, 1f)
                        translationX = if (activeEdgeSign >= 0f) {
                            (-18f + progress * 26f).dp.toPx()
                        } else {
                            (18f - progress * 26f).dp.toPx()
                        }
                        alpha = progress.coerceIn(0.2f, 1f)
                    }
                    .zIndex(90f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Tab Ideas #4 & #5: Header that shrinks vertically on scroll and morphs title smoothly into sticky bar.
 */
@Composable
fun CollapsingLiquidHeader(
    lang: AppLang,
    isWide: Boolean,
    collapseFractionProvider: () -> Float,
    sectionTitleProvider: () -> String?,
    isSearchOpen: Boolean,
    searchQuery: String,
    onOpenDrawer: () -> Unit,
    onBrandClick: () -> Unit,
    onSetSearchOpen: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onOpenRequests: (() -> Unit)? = null,
) {
    val isBn = lang == AppLang.BN
    val isCollapsed by remember(collapseFractionProvider) {
        derivedStateOf { collapseFractionProvider().coerceIn(0f, 1f) > 0.5f }
    }
    val collapsedTitleText by remember(collapseFractionProvider, sectionTitleProvider) {
        derivedStateOf {
            val f = collapseFractionProvider().coerceIn(0f, 1f)
            if (f > 0.48f) sectionTitleProvider()?.takeIf { it.isNotBlank() } else null
        }
    }
    val orbSize = 44.dp
    val verticalPad by animateDpAsState(
        targetValue = if (isCollapsed) 6.dp else 10.dp,
        animationSpec = tween(durationMillis = 160),
        label = "header_vpad",
    )
    val glass = LocalBoooqdGlass.current
    val orbIconTint = if (glass.isDark) Color.White else Color(0xFF09090B)

    val displayTitle = collapsedTitleText ?: stringResource(R.string.app_name)

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = verticalPad),
        ) {
            // Slide-over Side Menu trigger orb
            BoooqdGlassSurface(
                onClick = onOpenDrawer,
                shape = CircleShape,
                tone = BoooqdGlassTone.ORB,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(orbSize)
                    .testTag("header_menu_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = if (isBn) "মেনু খুলুন" else "Open menu",
                        tint = orbIconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            if (isSearchOpen && !isWide) {
                // Compact Top Search Bar ("Finding out books?")
                TopGlassSearchPill(
                    query = searchQuery,
                    isBn = isBn,
                    onQueryChange = onSearchQueryChange,
                    onSubmit = { onSearchSubmit(searchQuery.trim()) },
                    onClose = { onSetSearchOpen(false) },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable(onClick = onBrandClick)
                        .padding(end = 10.dp, top = 2.dp, bottom = 2.dp),
                ) {
                    BoooqdGlassSurface(
                        onClick = onBrandClick,
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(orbSize),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BoooqdBrandLogo(
                                modifier = Modifier.size(if (isCollapsed) 19.dp else 23.dp),
                                contentDescriptionText = stringResource(R.string.cd_brand_logo),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    SwappingStateText(
                        text = displayTitle,
                        style = if (isCollapsed) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (isWide && isSearchOpen) {
                    TopGlassSearchPill(
                        query = searchQuery,
                        isBn = isBn,
                        onQueryChange = onSearchQueryChange,
                        onSubmit = { onSearchSubmit(searchQuery.trim()) },
                        onClose = { onSetSearchOpen(false) },
                        modifier = Modifier
                            .width(360.dp)
                            .height(46.dp),
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onOpenRequests != null) {
                            BoooqdGlassSurface(
                                onClick = onOpenRequests,
                                shape = CircleShape,
                                tone = BoooqdGlassTone.ORB,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(orbSize)
                                    .testTag("header_requests_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = if (isBn) "বইয়ের অনুরোধ" else "Requests",
                                        tint = orbIconTint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        BoooqdGlassSurface(
                            onClick = { onSetSearchOpen(true) },
                            shape = CircleShape,
                            tone = BoooqdGlassTone.ORB,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(orbSize)
                                .testTag("header_search_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.action_search),
                                    tint = orbIconTint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopGlassSearchPill(
    query: String,
    isBn: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoooqdGlassSurface(
        shape = CircleShape,
        tone = BoooqdGlassTone.SHEET,
        shadowElevation = 10.dp,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
        ) {
            DissolvingSearchInput(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = if (isBn) "বই বা লেখক খুঁজুন..." else "Search books or authors...",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 8.dp, end = 6.dp)
                            .size(18.dp),
                    )
                },
                onSubmit = onSubmit,
                testTagName = "spotlight_search_input",
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = onSubmit,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .testTag("spotlight_submit_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = if (isBn) "ডেটাবেসে বই খুঁজুন" else "Query books in database",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            BoooqdGlassSurface(
                onClick = onClose,
                shape = CircleShape,
                tone = BoooqdGlassTone.ORB,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .testTag("spotlight_close_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TopSearchResultsOverlay(
    visible: Boolean,
    isWide: Boolean,
    query: String,
    results: List<Book>,
    isSearching: Boolean,
    lang: AppLang,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible && (query.trim().isNotEmpty() || results.isNotEmpty() || isSearching),
        enter = BoooqdMotion.dropdownEnter(TransformOrigin(if (isWide) 0.9f else 0.5f, 0f)),
        exit = BoooqdMotion.dropdownExit(TransformOrigin(if (isWide) 0.9f else 0.5f, 0f)),
        modifier = modifier,
    ) {
        ThumbSearchResultsCard(
            query = query,
            results = results,
            isSearching = isSearching,
            lang = lang,
            onSelectBook = onSelectBook,
            onQuickRead = onQuickRead,
            onViewAll = onViewAll,
            modifier = if (isWide) Modifier.width(420.dp) else Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ThumbSearchResultsCard(
    query: String,
    results: List<Book>,
    isSearching: Boolean,
    lang: AppLang,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val isBn = lang == AppLang.BN

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.SHEET,
        shadowElevation = 14.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when {
                    isSearching && results.isEmpty() -> {
                        repeat(3) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(glass.cardSubtleBg)
                                        .boooqdOrganicShimmer(),
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(13.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(glass.cardSubtleBg)
                                            .boooqdOrganicShimmer(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.45f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(glass.cardSubtleBg)
                                            .boooqdOrganicShimmer(),
                                    )
                                }
                            }
                        }
                    }
                    results.isEmpty() -> {
                        val trimmedQ = query.trim()
                        Text(
                            text = if (trimmedQ.isEmpty()) {
                                if (isBn) "ডেটাবেস থেকে বই দেখতে Search চাপুন" else "Tap Search to list books from the database"
                            } else {
                                if (isBn) "\"$trimmedQ\"-এর জন্য কোনো বই পাওয়া যায়নি" else "No matching books found for \"$trimmedQ\""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                    else -> {
                        results.take(6).forEach { book ->
                            BoooqdGlassSurface(
                                onClick = { onSelectBook(book) },
                                shape = RoundedCornerShape(14.dp),
                                tone = BoooqdGlassTone.SUBTLE,
                                enableBorderBeam = false,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    BookCoverVisual(
                                        book = book,
                                        modifier = Modifier.width(34.dp),
                                        cornerRadius = 5.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOf(book.author, book.category)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BoooqdGlassSurface(
                                        onClick = { onQuickRead(book) },
                                        shape = CircleShape,
                                        tone = BoooqdGlassTone.ORB,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoStories,
                                                contentDescription = if (isBn) "দ্রুত পড়ুন" else "Quick Read",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = glass.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(glass.cardSubtleBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (isSearching) {
                    ShimmerSweepText(
                        text = if (isBn) "খোঁজা হচ্ছে..." else "Searching...",
                        style = MaterialTheme.typography.labelSmall,
                        baseColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "${results.size} ${if (isBn) "টি বই" else "books"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onViewAll,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (isBn) "সব ফলাফল দেখুন" else "View All",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * Helper to resolve icon & click behavior for any user-configured MenuShortcutId.
 */
private fun iconForShortcut(id: MenuShortcutId): ImageVector = when (id) {
    MenuShortcutId.HOME -> Icons.Rounded.Home
    MenuShortcutId.BROWSE -> Icons.Rounded.Explore
    MenuShortcutId.UPLOAD -> Icons.Rounded.CloudUpload
    MenuShortcutId.LIBRARY -> Icons.Rounded.Bookmarks
    MenuShortcutId.SEARCH -> Icons.Rounded.Search
    MenuShortcutId.EXPLORE_ALL -> Icons.Rounded.Explore
    MenuShortcutId.BOOKLISTS -> Icons.Rounded.CollectionsBookmark
    MenuShortcutId.REQUESTS -> Icons.Rounded.LocalFireDepartment
    MenuShortcutId.AUTHORS -> Icons.Rounded.Group
    MenuShortcutId.PROFILE -> Icons.Rounded.Person
    MenuShortcutId.SETTINGS -> Icons.Rounded.Settings
    MenuShortcutId.MOOD -> Icons.Rounded.Mood
    MenuShortcutId.NOTIFICATIONS -> Icons.Rounded.Notifications
    MenuShortcutId.CONTINUE_READING -> Icons.Rounded.PlayArrow
    MenuShortcutId.TOGGLE_THEME -> Icons.Rounded.DarkMode
    MenuShortcutId.APPEARANCE_THEMES -> Icons.Rounded.Palette
}

private fun isShortcutSelected(
    id: MenuShortcutId,
    activeTab: OpenShelfTab,
    activeHubSection: Int,
): Boolean = when (id) {
    MenuShortcutId.HOME -> activeTab == OpenShelfTab.HOME
    MenuShortcutId.BROWSE -> activeTab == OpenShelfTab.BROWSE
    MenuShortcutId.UPLOAD -> activeTab == OpenShelfTab.UPLOAD
    MenuShortcutId.LIBRARY -> activeTab == OpenShelfTab.LIBRARY
    MenuShortcutId.EXPLORE_ALL -> activeTab == OpenShelfTab.HUB && activeHubSection == 3
    MenuShortcutId.BOOKLISTS -> activeTab == OpenShelfTab.HUB && activeHubSection == 1
    MenuShortcutId.REQUESTS -> activeTab == OpenShelfTab.HUB && activeHubSection == 0
    MenuShortcutId.AUTHORS -> activeTab == OpenShelfTab.HUB && activeHubSection == 2
    MenuShortcutId.PROFILE -> activeTab == OpenShelfTab.PROFILE
    MenuShortcutId.SETTINGS -> activeTab == OpenShelfTab.SETTINGS
    else -> false
}

/**
 * Tab Idea #9: Slide-over Side Menu — Liquid-glass navigation drawer sliding smoothly from the left edge,
 * dynamically rendering the user's Settings-configured shortcuts.
 */
@Composable
fun BoooqdSlideOverDrawer(
    visible: Boolean,
    lang: AppLang,
    activeTab: OpenShelfTab,
    activeHubSection: Int,
    userProfile: UserProfile?,
    unreadNotificationCount: Int,
    isAdminOrMod: Boolean,
    feedPrefs: FeedPreferences = FeedPreferences(),
    hasContinueReading: Boolean = false,
    onDismiss: () -> Unit,
    onSelectTab: (OpenShelfTab) -> Unit,
    onSelectHubSection: (Int) -> Unit,
    onOpenThumbSearch: () -> Unit,
    onOpenMood: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAuth: () -> Unit,
    onQuickContinueReading: () -> Unit = {},
    onToggleDarkLight: () -> Unit = {},
    onOpenThemes: () -> Unit = {},
    onCustomizeMenu: () -> Unit = {},
    crashLogCount: Int = 0,
    onOpenCrashLogs: () -> Unit = {},
) {
    val glass = LocalBoooqdGlass.current
    val isBn = lang == AppLang.BN
    val drawerContext = LocalContext.current

    val shortcutsToShow = remember(feedPrefs.visibleMenuShortcuts, hasContinueReading) {
        feedPrefs.visibleMenuShortcuts.filter { it != MenuShortcutId.CONTINUE_READING || hasContinueReading }
    }

    fun triggerShortcut(id: MenuShortcutId) {
        onDismiss()
        when (id) {
            MenuShortcutId.HOME -> onSelectTab(OpenShelfTab.HOME)
            MenuShortcutId.BROWSE -> onSelectTab(OpenShelfTab.BROWSE)
            MenuShortcutId.UPLOAD -> onSelectTab(OpenShelfTab.UPLOAD)
            MenuShortcutId.LIBRARY -> onSelectTab(OpenShelfTab.LIBRARY)
            MenuShortcutId.SEARCH -> onOpenThumbSearch()
            MenuShortcutId.EXPLORE_ALL -> onSelectHubSection(3)
            MenuShortcutId.BOOKLISTS -> onSelectHubSection(1)
            MenuShortcutId.REQUESTS -> onSelectHubSection(0)
            MenuShortcutId.AUTHORS -> onSelectHubSection(2)
            MenuShortcutId.PROFILE -> onSelectTab(OpenShelfTab.PROFILE)
            MenuShortcutId.SETTINGS -> onSelectTab(OpenShelfTab.SETTINGS)
            MenuShortcutId.MOOD -> onOpenThemes()
            MenuShortcutId.NOTIFICATIONS -> onOpenNotifications()
            MenuShortcutId.CONTINUE_READING -> onQuickContinueReading()
            MenuShortcutId.TOGGLE_THEME -> onToggleDarkLight()
            MenuShortcutId.APPEARANCE_THEMES -> onOpenThemes()
        }
    }

    Box(modifier = Modifier.fillMaxSize().zIndex(70f)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(BoooqdMotion.silkyEnterTween(360)),
            exit = fadeOut(BoooqdMotion.silkyExitTween(360)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (glass.isDark) 0.62f else 0.18f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                initialOffsetX = { -it },
                animationSpec = BoooqdMotion.silkyEnterTween(BoooqdMotion.DrawerEnterMs),
            ) + fadeIn(BoooqdMotion.silkyEnterTween(360)),
            exit = slideOutHorizontally(
                targetOffsetX = { -it },
                animationSpec = BoooqdMotion.silkyExitTween(BoooqdMotion.DrawerEnterMs),
            ) + fadeOut(BoooqdMotion.silkyExitTween(320)),
        ) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                tone = BoooqdGlassTone.SHEET,
                shadowElevation = if (glass.isDark) 0.dp else 18.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 276.dp, max = 316.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (dragAmount < -18f) onDismiss()
                        }
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BoooqdBrandLogo(modifier = Modifier.size(26.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }

                    BoooqdGlassSurface(
                        onClick = {
                            onDismiss()
                            if (userProfile != null) onSelectTab(OpenShelfTab.PROFILE) else onOpenAuth()
                        },
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (!userProfile?.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = userProfile?.avatarUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile?.displayName?.ifBlank { userProfile.username ?: "Reader" }
                                        ?: (if (isBn) "সাইন ইন করুন" else "Sign in to boooqd"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = userProfile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                                        ?: userProfile?.role?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() }
                                        ?: (if (isBn) "বুকমার্ক ও আপলোড সিঙ্ক করুন" else "Sync shelf, notes & uploads"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Helper to render one drawer row cleanly
                    @Composable
                    fun renderShortcut(shortcutId: MenuShortcutId) {
                        val baseLabel = shortcutId.localizedLabel(isBn)
                        val displayLabel = if (shortcutId == MenuShortcutId.NOTIFICATIONS && unreadNotificationCount > 0) {
                            "$baseLabel ($unreadNotificationCount)"
                        } else {
                            baseLabel
                        }
                        val icon = if (shortcutId == MenuShortcutId.TOGGLE_THEME && glass.isDark) {
                            Icons.Rounded.LightMode
                        } else {
                            iconForShortcut(shortcutId)
                        }
                        DrawerMenuItem(
                            icon = icon,
                            label = displayLabel,
                            selected = isShortcutSelected(shortcutId, activeTab, activeHubSection),
                            onClick = { triggerShortcut(shortcutId) },
                            modifier = Modifier.testTag("drawer_shortcut_${shortcutId.name.lowercase()}"),
                        )
                    }

                    val discoverIds = setOf(
                        MenuShortcutId.CONTINUE_READING,
                        MenuShortcutId.BOOKLISTS,
                        MenuShortcutId.AUTHORS,
                        MenuShortcutId.REQUESTS,
                        MenuShortcutId.EXPLORE_ALL,
                    )
                    val toolsIds = setOf(
                        MenuShortcutId.NOTIFICATIONS,
                        MenuShortcutId.TOGGLE_THEME,
                        MenuShortcutId.APPEARANCE_THEMES,
                    )
                    val discoverShortcuts = shortcutsToShow.filter { it in discoverIds }
                    val toolShortcuts = shortcutsToShow.filter { it in toolsIds }
                    val pinnedTabShortcuts = shortcutsToShow.filter {
                        it !in discoverIds && it !in toolsIds && it != MenuShortcutId.MOOD
                    }

                    if (discoverShortcuts.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        DrawerMenuSectionLabel(if (isBn) "অন্বেষণ ও কমিউনিটি" else "Discover")
                        discoverShortcuts.forEach { renderShortcut(it) }
                    }

                    if (toolShortcuts.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(vertical = 2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            DrawerMenuSectionLabel(if (isBn) "টুলস ও সেটিংস" else "Tools & Preferences")
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onCustomizeMenu()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("drawer_customize_menu_button"),
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isBn) "সাজান" else "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        toolShortcuts.forEach { renderShortcut(it) }
                    }

                    if (pinnedTabShortcuts.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(vertical = 2.dp))
                        DrawerMenuSectionLabel(if (isBn) "পিন করা ট্যাব" else "Quick Tabs")
                        pinnedTabShortcuts.forEach { renderShortcut(it) }
                    }

                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(vertical = 2.dp))
                    DrawerMenuSectionLabel(if (isBn) "অ্যাপ" else "App")
                    DrawerMenuItem(
                        icon = Icons.Rounded.Public,
                        label = if (isBn) "ওয়েবসাইট · boooqd.com" else "Web · boooqd.com",
                        selected = false,
                        onClick = {
                            onDismiss()
                            OpenShelfConfig.openExternalWebsite(drawerContext, OpenShelfConfig.WEB_BASE_URL)
                        },
                    )
                    if (crashLogCount > 0 || isAdminOrMod) {
                        DrawerMenuItem(
                            icon = Icons.Rounded.BugReport,
                            label = when {
                                crashLogCount > 0 && isBn -> "ক্র্যাশ লগ ($crashLogCount)"
                                crashLogCount > 0 -> "Crash Logs ($crashLogCount)"
                                isBn -> "ক্র্যাশ লগ"
                                else -> "Crash Logs"
                            },
                            selected = false,
                            onClick = {
                                onDismiss()
                                onOpenCrashLogs()
                            },
                            modifier = Modifier.testTag("drawer_crash_logs_button"),
                        )
                    }
                    if (isAdminOrMod) {
                        DrawerMenuItem(
                            icon = Icons.Rounded.AdminPanelSettings,
                            label = if (isBn) "অ্যাডমিন প্যানেল" else "Admin Queue",
                            selected = activeTab == OpenShelfTab.ADMIN,
                            onClick = { onDismiss(); onSelectTab(OpenShelfTab.ADMIN) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .boooqdPressScale(interaction)
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) glass.lensBg else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Tab Spec & Long-Press Shortcut Models for the upgraded Floating Liquid-Glass Capsule (#1, #3, #7).
 */
data class CapsuleTabItemSpec(
    val tab: OpenShelfTab,
    val labelEn: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

data class TabLongPressShortcut(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

sealed class HubDestinationAction {
    data class Section(val index: Int) : HubDestinationAction()
    data class Tab(val tab: OpenShelfTab) : HubDestinationAction()
}

data class HubMenuItemSpec(
    val action: HubDestinationAction,
    val labelEn: String,
    val labelBn: String,
    val icon: ImageVector,
    val tag: String,
)

class BoooqdOffsetHolder(var value: Offset = Offset.Zero)

@Stable
class BoooqdBackdropState(val layer: GraphicsLayer) {
    val rootOffset: BoooqdOffsetHolder = BoooqdOffsetHolder()
    @Volatile var isFailed: Boolean = false
}

val LocalBoooqdBackdrop = compositionLocalOf<BoooqdBackdropState?> { null }

/**
 * Progressive blurred & tinted bottom scrim rendered beneath the floating bottom navigation
 * bar so scrolling book covers and bold text softly melt into the background and the nav stays
 * unmistakable and crisp at all times.
 */
@Composable
fun BoooqdBottomBackdropFade(
    @Suppress("UNUSED_PARAMETER") glassStyle: BottomNavGlassStyle,
    @Suppress("UNUSED_PARAMETER") isDark: Boolean,
    @Suppress("UNUSED_PARAMETER") backgroundColor: Color,
    @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier,
) {
    // Removed per user request and to eliminate heavy Offscreen + DstIn + BlurEffect GPU passes.
}

/**
 * Zero-overhead cached 64x64 micro-frost noise tile for the frosted Blur (One UI) variant.
 * Built once lazily and repeated via ImageShader without triggering full-screen RenderEffect captures.
 */
private object BoooqdFrostGrainTile {
    val brush: ShaderBrush? by lazy {
        runCatching {
            val size = 64
            val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            val pixels = IntArray(size * size)
            var seed = 0x51A7F39
            for (i in pixels.indices) {
                seed = seed * 1664525 + 1013904223
                val lum = (seed ushr 24) and 0xFF
                val a = if ((i and 1) == 0) (lum ushr 4) + 6 else (lum ushr 5) + 3
                pixels[i] = (a shl 24) or (lum shl 16) or (lum shl 8) or lum
            }
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            val imgBitmap: ImageBitmap = bmp.asImageBitmap()
            ShaderBrush(ImageShader(imgBitmap, TileMode.Repeated, TileMode.Repeated))
        }.getOrNull()
    }
}

/**
 * Draw-phase specification for punching a selective transparent Liquid Glass window
 * out of the surrounding solid/frosted bar without full-screen GraphicsLayer capture.
 */
data class LensCutoutSpec(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val cornerRadiusPx: Float,
    val alpha: Float,
)

/**
 * Shared Navigation Bar Backdrop:
 * - Solid 2D mode (barBgOpacity >= 0.96f, blur <= 0.05f): crisp 100% opaque flat surface with clean 2D edges
 *   and zero drop shadow or frost noise.
 * - Frosted / Glass mode: translucent tint veil with subtle micro-frost grain.
 * - Selective Liquid Glass cutout: when [cutoutLensProvider] returns an active contour, uses
 *   `CompositingStrategy.Offscreen` + `BlendMode.DstOut` to turn ONLY that specific area transparent
 *   while keeping the rest of the bar solid.
 */
@Composable
fun BoooqdFrostedGlassBackdrop(
    @Suppress("UNUSED_PARAMETER") glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    frostLevel: Float = LocalBoooqdGlassFrost.current,
    isPopover: Boolean = false,
    hovered: Boolean = false,
    transparentProgress: Float = if (hovered) 1f else 0f,
    useLiveBackdrop: Boolean = false,
    bgOpacityOverride: Float? = null,
    blurStrengthOverride: Float? = null,
    borderWidthDp: Float? = null,
    borderOpacityOverride: Float? = null,
    cutoutLensProvider: (() -> LensCutoutSpec?)? = null,
) {
    val clampedFrost = frostLevel.coerceIn(0.25f, 1.0f)
    val p = transparentProgress.coerceIn(0f, 1f)
    val backdrop = if (useLiveBackdrop) LocalBoooqdBackdrop.current else null
    val density = LocalDensity.current
    val baseSurfaceBg = MaterialTheme.colorScheme.background
    val canHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null && !backdrop.isFailed && !isPopover
    val selfRootOffset = remember { BoooqdOffsetHolder() }

    val baseBlurFactor = blurStrengthOverride?.coerceIn(0f, 1f) ?: (0.65f + 0.35f * clampedFrost)
    val restOpacity = bgOpacityOverride?.coerceIn(0.05f, 1.0f)
    val isSolid2d = !isPopover && restOpacity != null && restOpacity >= 0.96f && baseBlurFactor <= 0.05f

    val fullBlurDp = 32f * baseBlurFactor
    val activeBlurDp = fullBlurDp * (1f - p)
    val activeBlurPx = with(density) { activeBlurDp.dp.toPx() }
    val quantizedBlurPx = activeBlurPx.toInt().toFloat()
    val blurEffect = if (canHardwareBlur && quantizedBlurPx >= 1f) {
        remember(quantizedBlurPx) {
            runCatching { BlurEffect(quantizedBlurPx, quantizedBlurPx, TileMode.Clamp) }.getOrNull()
        }
    } else {
        null
    }

    // Solid 2D bar uses crisp opaque theme surface color; frosted/glass uses translucent veil
    val fillTint = when {
        isDark && isPopover -> Color(0xFF121216).copy(alpha = 0.90f)
        isPopover -> Color(0xFFFBFBFD).copy(alpha = 0.92f)
        isSolid2d -> {
            val solidCol = if (isDark) {
                Color(0xFF121318)
            } else {
                MaterialTheme.colorScheme.surface
            }
            solidCol.copy(alpha = restOpacity)
        }
        restOpacity != null -> {
            val activeAlpha = (restOpacity * 0.28f).coerceAtLeast(0.05f)
            val baseCol = if (isDark) Color(0xFF0A0A0D) else Color(0xFFF7F8FC)
            baseCol.copy(alpha = restOpacity + (activeAlpha - restOpacity) * p)
        }
        isDark && canHardwareBlur -> {
            val restAlpha = 0.36f + 0.12f * clampedFrost
            val activeAlpha = 0.11f
            Color(0xFF0A0A0D).copy(alpha = restAlpha + (activeAlpha - restAlpha) * p)
        }
        isDark -> {
            val restAlpha = 0.56f + 0.14f * clampedFrost
            val activeAlpha = 0.22f
            Color(0xFF101014).copy(alpha = restAlpha + (activeAlpha - restAlpha) * p)
        }
        canHardwareBlur -> {
            val restAlpha = 0.40f + 0.12f * clampedFrost
            val activeAlpha = 0.14f
            Color(0xFFF7F8FC).copy(alpha = restAlpha + (activeAlpha - restAlpha) * p)
        }
        else -> {
            val restAlpha = 0.62f + 0.14f * clampedFrost
            val activeAlpha = 0.26f
            Color(0xFFF7F8FC).copy(alpha = restAlpha + (activeAlpha - restAlpha) * p)
        }
    }

    // Crisp 2D edge stroke or subtle glass hairline
    val resolvedBorderAlpha = borderOpacityOverride?.coerceIn(0f, 0.95f) ?: if (isDark) {
        if (isPopover) 0.10f else (0.07f + 0.06f * p)
    } else {
        if (isPopover) 0.07f else (0.06f + 0.03f * p)
    }
    val resolvedBorderWidth = (borderWidthDp ?: if (isPopover) 0.75f else 0.65f).coerceAtLeast(0f)
    val borderColor = if (isDark) {
        Color.White.copy(alpha = resolvedBorderAlpha)
    } else {
        Color.Black.copy(alpha = resolvedBorderAlpha)
    }

    val grainBrush = if (baseBlurFactor <= 0.05f || isSolid2d) null else BoooqdFrostGrainTile.brush
    val grainAlpha = if (grainBrush == null) {
        0f
    } else {
        (0.020f + 0.015f * clampedFrost) * (1f - 0.75f * p) * baseBlurFactor.coerceIn(0.15f, 1f)
    }

    val shadowElevation = when {
        isSolid2d -> 0.dp
        isDark && isPopover -> 10.dp
        isDark -> (0f + 5f * p).dp
        isPopover -> 14.dp
        else -> (4f + 5f * p).dp
    }

    Box(
        modifier = modifier
            .then(
                if (useLiveBackdrop) {
                    Modifier.onGloballyPositioned { selfRootOffset.value = it.positionInRoot() }
                } else {
                    Modifier
                },
            )
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        clip = false,
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.44f else if (isPopover) 0.16f else 0.10f),
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.24f else if (isPopover) 0.08f else 0.05f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape),
    ) {
        // Real GPU-blurred backdrop sampled strictly when explicitly opted in (prevents recursion!)
        if (useLiveBackdrop && backdrop != null && !backdrop.isFailed && !isPopover) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = blurEffect
                        clip = true
                        this.shape = shape
                    }
                    .drawBehind {
                        drawRect(baseSurfaceBg)
                        if (!backdrop.isFailed && !backdrop.layer.isReleased &&
                            backdrop.layer.size.width > 0 && backdrop.layer.size.height > 0
                        ) {
                            val dx = backdrop.rootOffset.value.x - selfRootOffset.value.x
                            val dy = backdrop.rootOffset.value.y - selfRootOffset.value.y
                            runCatching {
                                translate(left = dx, top = dy) {
                                    drawLayer(backdrop.layer)
                                }
                            }.onFailure {
                                backdrop.isFailed = true
                            }
                        }
                    },
            )
        }

        // Solid / translucent surface + optional frost grain + 2D border, with selective DstOut transparent cutout
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (cutoutLensProvider != null) {
                        Modifier
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                val cut = cutoutLensProvider()
                                if (cut != null && cut.alpha > 0.005f && cut.widthPx > 0f && cut.heightPx > 0f) {
                                    drawRoundRect(
                                        color = Color.Black.copy(alpha = cut.alpha.coerceIn(0f, 1f)),
                                        topLeft = Offset(cut.leftPx, cut.topPx),
                                        size = Size(cut.widthPx, cut.heightPx),
                                        cornerRadius = CornerRadius(cut.cornerRadiusPx, cut.cornerRadiusPx),
                                        blendMode = BlendMode.DstOut,
                                    )
                                }
                            }
                    } else {
                        Modifier
                    },
                )
                .background(fillTint, shape)
                .then(
                    if (grainBrush != null && grainAlpha > 0.004f) {
                        Modifier.drawBehind {
                            drawRect(brush = grainBrush, alpha = grainAlpha)
                        }
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (resolvedBorderWidth > 0.05f && resolvedBorderAlpha > 0.005f) {
                        Modifier.border(
                            width = resolvedBorderWidth.dp,
                            color = borderColor,
                            shape = shape,
                        )
                    } else {
                        Modifier
                    },
                ),
        )
    }
}

@Composable
private fun EdgelessGlassBackdrop(
    glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    isPopover: Boolean = false,
    hovered: Boolean = false,
    transparentProgress: Float = if (hovered) 1f else 0f,
    useLiveBackdrop: Boolean = false,
    bgOpacityOverride: Float? = null,
    blurStrengthOverride: Float? = null,
    borderWidthDp: Float? = null,
    borderOpacityOverride: Float? = null,
    cutoutLensProvider: (() -> LensCutoutSpec?)? = null,
) {
    BoooqdFrostedGlassBackdrop(
        glassStyle = glassStyle,
        isDark = isDark,
        shape = shape,
        isPopover = isPopover,
        hovered = hovered,
        transparentProgress = transparentProgress,
        useLiveBackdrop = useLiveBackdrop,
        bgOpacityOverride = bgOpacityOverride,
        blurStrengthOverride = blurStrengthOverride,
        borderWidthDp = borderWidthDp,
        borderOpacityOverride = borderOpacityOverride,
        cutoutLensProvider = cutoutLensProvider,
        modifier = modifier,
    )
}

@Composable
fun BoooqdFrostedInteractionPill(
    @Suppress("UNUSED_PARAMETER") glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    frostLevel: Float = LocalBoooqdGlassFrost.current,
) {
    val clampedFrost = frostLevel.coerceIn(0.25f, 1.0f)
    val grainBrush = BoooqdFrostGrainTile.brush

    Box(
        modifier = modifier.clip(shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = if (isDark) {
                        Color.White.copy(alpha = 0.07f + 0.02f * clampedFrost)
                    } else {
                        Color.White.copy(alpha = (0.48f + 0.14f * clampedFrost).coerceAtMost(0.68f))
                    },
                )
                .then(
                    if (grainBrush != null) {
                        Modifier.drawBehind {
                            drawRect(brush = grainBrush, alpha = 0.022f)
                        }
                    } else {
                        Modifier
                    },
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = if (isDark) {
                            Color.White.copy(alpha = 0.12f)
                        } else {
                            Color.Black.copy(alpha = 0.06f)
                        },
                        cornerRadius = corner,
                        style = Stroke(width = 0.6.dp.toPx()),
                    )
                },
        )
    }
}

@Composable
private fun LiquidGlassInteractionPill(
    glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    BoooqdFrostedInteractionPill(
        glassStyle = glassStyle,
        isDark = isDark,
        shape = shape,
        modifier = modifier,
    )
}

/**
 * Shared renderer for all 10 customizable selected-item border & indicator styles.
 * Used identically by both the real bottom navigation bar and the live Settings preview.
 */
@Composable
fun BoooqdSelectedBorderOverlay(
    style: NavSelectedBorderStyle,
    roundnessDp: Float,
    borderWidthDp: Float,
    borderOpacity: Float,
    accentTint: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val alpha = borderOpacity.coerceIn(0f, 1f)
    if (style == NavSelectedBorderStyle.NONE || alpha <= 0.005f) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val strokePx = borderWidthDp.coerceIn(0.5f, 4.0f).dp.toPx()
        val half = strokePx * 0.5f
        val maxR = minOf(w, h) * 0.5f
        val r = roundnessDp.dp.toPx().coerceIn(0f, maxR)
        val innerR = (r - half).coerceAtLeast(0f)
        val cr = CornerRadius(innerR, innerR)

        when (style) {
            NavSelectedBorderStyle.NONE -> Unit
            NavSelectedBorderStyle.SOLID -> {
                drawRoundRect(
                    color = accentTint.copy(alpha = alpha),
                    topLeft = Offset(half, half),
                    size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx),
                )
            }
            NavSelectedBorderStyle.GRADIENT -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentTint.copy(alpha = alpha),
                            Color.White.copy(alpha = (if (isDark) 0.25f else 0.45f) * alpha),
                            glass.prismCyan.copy(alpha = (alpha * 0.85f).coerceIn(0f, 1f)),
                            accentTint.copy(alpha = (alpha * 0.90f).coerceIn(0f, 1f)),
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h),
                    ),
                    topLeft = Offset(half, half),
                    size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx),
                )
            }
            NavSelectedBorderStyle.DASHED -> {
                val dashLen = 6.dp.toPx()
                val gapLen = 4.dp.toPx()
                drawRoundRect(
                    color = accentTint.copy(alpha = alpha),
                    topLeft = Offset(half, half),
                    size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLen, gapLen), 0f),
                    ),
                )
            }
            NavSelectedBorderStyle.DOUBLE -> {
                drawRoundRect(
                    color = accentTint.copy(alpha = alpha),
                    topLeft = Offset(half, half),
                    size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = (strokePx * 0.72f).coerceAtLeast(0.6.dp.toPx())),
                )
                val inset = strokePx + 2.2.dp.toPx()
                val secondR = (r - inset).coerceAtLeast(0f)
                drawRoundRect(
                    color = accentTint.copy(alpha = (alpha * 0.55f).coerceIn(0f, 1f)),
                    topLeft = Offset(inset, inset),
                    size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(secondR, secondR),
                    style = Stroke(width = (strokePx * 0.55f).coerceAtLeast(0.5.dp.toPx())),
                )
            }
            NavSelectedBorderStyle.GLOW -> {
                drawRoundRect(
                    color = accentTint.copy(alpha = (alpha * 0.28f).coerceIn(0f, 1f)),
                    topLeft = Offset(half, half),
                    size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx * 2.6f),
                )
                drawRoundRect(
                    color = accentTint.copy(alpha = alpha),
                    topLeft = Offset(half, half),
                    size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx),
                )
            }
            NavSelectedBorderStyle.BOTTOM_BAR -> {
                val barW = (w * 0.48f).coerceAtLeast(14.dp.toPx())
                val barH = strokePx.coerceIn(1.5.dp.toPx(), 4.5.dp.toPx())
                val barX = (w - barW) * 0.5f
                val barY = h - barH - 2.dp.toPx()
                val barR = (barH * 0.5f).coerceAtMost(roundnessDp.dp.toPx())
                drawRoundRect(
                    color = accentTint.copy(alpha = alpha),
                    topLeft = Offset(barX, barY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barR, barR),
                )
            }
            NavSelectedBorderStyle.TOP_BAR -> {
                val barW = (w * 0.48f).coerceAtLeast(14.dp.toPx())
                val barH = strokePx.coerceIn(1.5.dp.toPx(), 4.5.dp.toPx())
                val barX = (w - barW) * 0.5f
                val barY = 2.dp.toPx()
                val barR = (barH * 0.5f).coerceAtMost(roundnessDp.dp.toPx())
                drawRoundRect(
                    color = accentTint.copy(alpha = alpha),
                    topLeft = Offset(barX, barY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barR, barR),
                )
            }
            NavSelectedBorderStyle.DOT -> {
                val dotRadius = (strokePx * 0.95f + 1.2.dp.toPx()).coerceIn(2.2.dp.toPx(), 4.2.dp.toPx())
                drawCircle(
                    color = accentTint.copy(alpha = alpha),
                    radius = dotRadius,
                    center = Offset(w * 0.5f, h - dotRadius - 2.5.dp.toPx()),
                )
            }
            NavSelectedBorderStyle.FILL_PILL -> {
                drawRoundRect(
                    color = accentTint.copy(alpha = (alpha * 0.24f).coerceIn(0f, 0.45f)),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(r, r),
                )
                drawRoundRect(
                    color = accentTint.copy(alpha = (alpha * 0.48f).coerceIn(0f, 0.7f)),
                    topLeft = Offset(half, half),
                    size = Size((w - strokePx).coerceAtLeast(1f), (h - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = (strokePx * 0.7f).coerceAtLeast(0.6.dp.toPx())),
                )
            }
        }
    }
}

/**
 * Touch/hover-only optical Liquid Glass lens:
 * - Sits directly over the punched-out transparent contour in the solid bar (`deblurInsideLens`)
 *   with zero opaque fill or murky inner shadow so the live content behind shines straight through.
 * - Uses the hardware AGSL optical prism shader on API 33+ (safe gradient meniscus fallback below)
 *   for curved catchlights & convex bevel edges around the transparent window.
 */
@Composable
private fun LiquidGlassSlidingLens(
    @Suppress("UNUSED_PARAMETER") glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    activeMotion: Boolean,
    modifier: Modifier = Modifier,
    cornerRadiusFraction: Float = 0.50f,
    cornerRadiusDp: Float? = null,
    frostLevel: Float = LocalBoooqdGlassFrost.current,
    accentTint: Color = MaterialTheme.colorScheme.primary,
    selectedBorderStyle: NavSelectedBorderStyle = NavSelectedBorderStyle.GRADIENT,
    selectedBorderWidthDp: Float = 1.2f,
    selectedBorderOpacity: Float = 0.45f,
    deblurInsideLens: Boolean = true,
    useLiveBackdrop: Boolean = false,
    originInRootProvider: (() -> Offset)? = null,
) {
    val backdrop = if (useLiveBackdrop && deblurInsideLens) LocalBoooqdBackdrop.current else null
    val glass = LocalBoooqdGlass.current
    val baseSurfaceBg = MaterialTheme.colorScheme.background
    val grainBrush = BoooqdFrostGrainTile.brush
    val prismShader = rememberPrismShaderHandle()
    val prismTouchState = remember { PrismWarpTouchState() }

    Box(
        modifier = modifier
            .then(
                if (!deblurInsideLens) {
                    Modifier.shadow(
                        elevation = if (isDark) {
                            if (activeMotion) 6.dp else 3.dp
                        } else {
                            if (activeMotion) 9.dp else 5.dp
                        },
                        shape = shape,
                        clip = false,
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.44f else 0.15f),
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.22f else 0.07f),
                    )
                } else {
                    Modifier
                },
            )
            .prismPointerWarp(prismTouchState, enabled = true)
            .graphicsLayer {
                clip = true
                this.shape = shape
            }
            .drawBehind {
                val w = size.width
                val h = size.height
                val maxR = minOf(w, h) * 0.5f
                val r = cornerRadiusDp?.dp?.toPx()?.coerceIn(0f, maxR) ?: (minOf(w, h) * cornerRadiusFraction)
                val cr = CornerRadius(r, r)

                // 0. Optional live backdrop layer when explicitly enabled
                if (backdrop != null && !backdrop.isFailed && !backdrop.layer.isReleased &&
                    backdrop.layer.size.width > 0 && backdrop.layer.size.height > 0
                ) {
                    val origin = originInRootProvider?.invoke()
                    if (origin != null) {
                        val dx = backdrop.rootOffset.value.x - origin.x
                        val dy = backdrop.rootOffset.value.y - origin.y
                        drawRect(baseSurfaceBg)
                        runCatching {
                            translate(left = dx, top = dy) {
                                drawLayer(backdrop.layer)
                            }
                        }.onFailure {
                            backdrop.isFailed = true
                        }
                    }
                }

                // 1. Crystal-clear glass interior tint (extra subtle when transparent cutout is active)
                drawRoundRect(
                    color = if (deblurInsideLens) {
                        if (isDark) Color(0xFF0A0A0D).copy(alpha = 0.04f) else Color.White.copy(alpha = 0.08f)
                    } else {
                        if (isDark) Color(0xFF0A0A0D).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.20f)
                    },
                    cornerRadius = cr,
                )

                // 2. Optical AGSL bevel specular rim & curved meniscus catchlights
                drawPrismWarpGlassInterior(
                    glass = glass,
                    cornerRadiusPx = r,
                    phaseRad = if (activeMotion) 1.35f else 0.72f,
                    touchState = prismTouchState,
                    prismStrength = if (activeMotion) 1.15f else 0.90f,
                    cachedShader = prismShader,
                )

                // 3. Whisper-subtle frost grain only when lens isn't pure clear cutout
                if (!deblurInsideLens && grainBrush != null) {
                    drawRoundRect(brush = grainBrush, cornerRadius = cr, alpha = 0.012f * frostLevel.coerceIn(0.25f, 1f))
                }

                // 4. Gentle side depth shading for convex optical dome feel
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        0.0f to (if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF0F172A).copy(alpha = 0.055f)),
                        0.18f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to (if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF0F172A).copy(alpha = 0.055f)),
                    ),
                    cornerRadius = cr,
                )
            },
    ) {
        BoooqdSelectedBorderOverlay(
            style = selectedBorderStyle,
            roundnessDp = cornerRadiusDp ?: 28f,
            borderWidthDp = selectedBorderWidthDp,
            borderOpacity = selectedBorderOpacity,
            accentTint = accentTint,
            isDark = isDark,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun BoooqdUpgradedBottomBar(
    mainTabs: List<CapsuleTabItemSpec>,
    hubItems: List<HubMenuItemSpec>,
    activeTab: OpenShelfTab,
    activeHubSection: Int,
    pagerSlotFractionProvider: () -> Float?,
    collapseFraction: Float,
    avatarUrl: String?,
    lang: AppLang,
    hubMenuOpen: Boolean,
    shortcutsForTab: (OpenShelfTab) -> List<TabLongPressShortcut>,
    onSelectMainTab: (OpenShelfTab) -> Unit,
    onToggleHubMenu: () -> Unit,
    onHubAction: (HubDestinationAction) -> Unit,
    modifier: Modifier = Modifier,
    glassStyle: BottomNavGlassStyle = BottomNavGlassStyle.TRANSPARENT,
    navPrefs: BottomNavPrefs = BottomNavPrefs(),
    isScrollingHiddenProvider: () -> Boolean = { false },
    onHoldReveal: () -> Unit = {},
    isUploadingBook: Boolean = false,
    uploadProgressFlow: StateFlow<Float>? = null,
) {
    val glass = LocalBoooqdGlass.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val activeMainIdx = mainTabs.indexOfFirst { it.tab == activeTab }
    val isHubDestination = activeMainIdx < 0
    val isHubActive = isHubDestination || hubMenuOpen
    val activeHubSpec = if (isHubDestination) {
        hubItems.firstOrNull { spec ->
            when (val a = spec.action) {
                is HubDestinationAction.Section -> activeTab == OpenShelfTab.HUB && activeHubSection == a.index
                is HubDestinationAction.Tab -> activeTab == a.tab
            }
        }
    } else {
        null
    }

    var pressedSlot by remember { mutableStateOf<Int?>(null) }
    var hoveredSlot by remember { mutableStateOf<Int?>(null) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubSlot by remember { mutableIntStateOf(activeMainIdx.coerceAtLeast(0)) }
    var longPressedTabIdx by remember { mutableStateOf<Int?>(null) }
    var isHubHovered by remember { mutableStateOf(false) }
    var isCapsuleHovered by remember { mutableStateOf(false) }
    var tabPopPulseSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var tabPopCounter by remember { mutableIntStateOf(0) }
    var hubPopCounter by remember { mutableIntStateOf(0) }
    var tapLensSlot by remember { mutableStateOf<Int?>(null) }
    var tapLensActive by remember { mutableStateOf(false) }
    var tapLensPulseToken by remember { mutableIntStateOf(0) }
    var hubTapLensActive by remember { mutableStateOf(false) }
    var hubTapLensToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(tapLensPulseToken) {
        if (tapLensPulseToken > 0) {
            tapLensActive = true
            delay(380L)
            tapLensActive = false
        }
    }

    LaunchedEffect(hubTapLensToken) {
        if (hubTapLensToken > 0) {
            hubTapLensActive = true
            delay(380L)
            hubTapLensActive = false
        }
    }

    val activeInteractionSlot: Int? = when {
        isScrubbing -> scrubSlot
        pressedSlot != null -> pressedSlot
        hoveredSlot != null -> hoveredSlot
        else -> null
    }

    val isScrollingHidden by remember(isScrollingHiddenProvider) {
        derivedStateOf { isScrollingHiddenProvider() }
    }
    val shouldShowBar = !isScrollingHidden ||
        hubMenuOpen ||
        isScrubbing ||
        pressedSlot != null ||
        tapLensActive ||
        hubTapLensActive ||
        hoveredSlot != null ||
        isCapsuleHovered ||
        isHubHovered ||
        longPressedTabIdx != null

    val navVisibilityState = animateFloatAsState(
        targetValue = if (shouldShowBar) 1f else 0f,
        animationSpec = tween(durationMillis = if (shouldShowBar) 180 else 130, easing = FastOutSlowInEasing),
        label = "bottom_nav_visibility",
    )
    val isBarMounted by remember(shouldShowBar) {
        derivedStateOf { shouldShowBar || navVisibilityState.value > 0.01f }
    }

    val safeNav = remember(navPrefs) { navPrefs.clamped() }
    val tabCount = mainTabs.size.coerceAtLeast(1)
    val maxIdx = (tabCount - 1).coerceAtLeast(0)
    val barHeight = safeNav.barHeightDp.dp
    val barShape = remember(safeNav.barRoundnessDp) { RoundedCornerShape(safeNav.barRoundnessDp.dp) }
    val selectedShape = remember(safeNav.selectedRoundnessDp) { RoundedCornerShape(safeNav.selectedRoundnessDp.dp) }
    val resolvedActiveFontWeight = remember(safeNav.fontWeight) {
        when (safeNav.fontWeight) {
            NavFontWeightMode.REGULAR -> FontWeight.Normal
            NavFontWeightMode.MEDIUM -> FontWeight.Medium
            NavFontWeightMode.SEMIBOLD -> FontWeight.SemiBold
            NavFontWeightMode.BOLD -> FontWeight.Bold
            NavFontWeightMode.EXTRABOLD -> FontWeight.ExtraBold
        }
    }
    val resolvedInactiveFontWeight = remember(safeNav.fontWeight) {
        when (safeNav.fontWeight) {
            NavFontWeightMode.REGULAR -> FontWeight.Normal
            NavFontWeightMode.MEDIUM -> FontWeight.Normal
            NavFontWeightMode.SEMIBOLD -> FontWeight.Medium
            NavFontWeightMode.BOLD -> FontWeight.Medium
            NavFontWeightMode.EXTRABOLD -> FontWeight.SemiBold
        }
    }
    val resolvedIconSize = safeNav.iconSizeDp.dp
    val resolvedLabelSp = safeNav.labelSizeSp.sp

    // Selected tab uses bold theme accent color; unselected stays calm muted neutral
    val activeContentTint = MaterialTheme.colorScheme.primary
    val interactiveNeutralTint = if (glass.isDark) Color.White else Color(0xFF09090B)
    val inactiveContentTint = if (glass.isDark) {
        Color.White.copy(alpha = 0.62f)
    } else {
        Color(0xFF09090B).copy(alpha = 0.56f)
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = barHeight)
            .pointerInput(shouldShowBar) {
                if (shouldShowBar) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val downPos = down.position
                    val downId = down.id
                    val completedWithoutTimeout = withTimeoutOrNull(170L) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == downId }
                            if (change == null || !change.pressed) {
                                return@withTimeoutOrNull true
                            }
                            val dx = change.position.x - downPos.x
                            val dy = change.position.y - downPos.y
                            if ((dx * dx + dy * dy) > touchSlop * touchSlop) {
                                return@withTimeoutOrNull true
                            }
                        }
                        @Suppress("UNREACHABLE_CODE")
                        true
                    }
                    if (completedWithoutTimeout == null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onHoldReveal()
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                }
            },
    ) {
        if (isBarMounted) {
            val maxSlipPx = with(density) { 40.dp.toPx() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val v = navVisibilityState.value
                        alpha = v
                        translationY = (1f - v) * maxSlipPx
                    },
            ) {
                val shortcutIdx = longPressedTabIdx
                val shortcutItems = if (shortcutIdx != null && shortcutIdx in mainTabs.indices) {
                    shortcutsForTab(mainTabs[shortcutIdx].tab)
                } else {
                    emptyList()
                }

                val popoverItemTint = if (glass.isDark) {
                    Color.White.copy(alpha = 0.92f)
                } else {
                    Color(0xFF09090B).copy(alpha = 0.90f)
                }
                val popoverIconTint = if (glass.isDark) {
                    Color.White.copy(alpha = 0.80f)
                } else {
                    Color(0xFF09090B).copy(alpha = 0.72f)
                }

                val reducedMotion = com.example.openshelf.ui.theme.LocalBoooqdMotionPolicy.current.reducedMotion

                Box(modifier = Modifier.fillMaxWidth()) {
                    // Long-press shortcuts popover (smooth corner-anchored liquid glass spring)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = shortcutIdx != null && shortcutItems.isNotEmpty(),
                        enter = if (reducedMotion) {
                            fadeIn(tween(90))
                        } else {
                            scaleIn(
                                initialScale = 0.84f,
                                transformOrigin = TransformOrigin(0.12f, 1f),
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                            ) + slideInVertically(
                                initialOffsetY = { it / 5 },
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                            ) + fadeIn(tween(150))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(tween(80))
                        } else {
                            scaleOut(
                                targetScale = 0.88f,
                                transformOrigin = TransformOrigin(0.12f, 1f),
                                animationSpec = tween(150, easing = FastOutSlowInEasing),
                            ) + slideOutVertically(
                                targetOffsetY = { it / 7 },
                                animationSpec = tween(150, easing = FastOutSlowInEasing),
                            ) + fadeOut(tween(120))
                        },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 4.dp, bottom = 2.dp)
                            .width(224.dp),
                    ) {
                        val popoverShape = remember { RoundedCornerShape(22.dp) }
                        Box {
                            EdgelessGlassBackdrop(
                                glassStyle = glassStyle,
                                isDark = glass.isDark,
                                shape = popoverShape,
                                isPopover = true,
                                modifier = Modifier.matchParentSize(),
                            )
                            Column(modifier = Modifier.padding(6.dp)) {
                                shortcutItems.forEach { shortcut ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                longPressedTabIdx = null
                                                shortcut.onClick()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Icon(
                                            imageVector = shortcut.icon,
                                            contentDescription = null,
                                            tint = popoverIconTint,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Text(
                                            text = shortcut.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = popoverItemTint,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hub ("More") menu popover — silky liquid glass spring anchored to the More orb
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hubMenuOpen,
                        enter = if (reducedMotion) {
                            fadeIn(tween(90))
                        } else {
                            scaleIn(
                                initialScale = 0.82f,
                                transformOrigin = TransformOrigin(0.92f, 1f),
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                            ) + slideInVertically(
                                initialOffsetY = { it / 5 },
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                            ) + fadeIn(tween(150))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(tween(80))
                        } else {
                            scaleOut(
                                targetScale = 0.88f,
                                transformOrigin = TransformOrigin(0.92f, 1f),
                                animationSpec = tween(150, easing = FastOutSlowInEasing),
                            ) + slideOutVertically(
                                targetOffsetY = { it / 7 },
                                animationSpec = tween(150, easing = FastOutSlowInEasing),
                            ) + fadeOut(tween(120))
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 2.dp)
                            .width(220.dp),
                    ) {
                        val menuShape = remember { RoundedCornerShape(22.dp) }
                        Box {
                            EdgelessGlassBackdrop(
                                glassStyle = glassStyle,
                                isDark = glass.isDark,
                                shape = menuShape,
                                isPopover = true,
                                modifier = Modifier.matchParentSize(),
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(6.dp),
                            ) {
                                hubItems.forEach { item ->
                                    val selected = when (val a = item.action) {
                                        is HubDestinationAction.Section -> activeTab == OpenShelfTab.HUB && activeHubSection == a.index
                                        is HubDestinationAction.Tab -> activeTab == a.tab
                                    }
                                    val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                                    val rowContainerColor = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        Color.Transparent
                                    }
                                    val rowIconTint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        popoverIconTint
                                    }
                                    val rowTextTint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        popoverItemTint
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(rowContainerColor)
                                            .clickable {
                                                onHubAction(item.action)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp)
                                            .testTag(item.tag),
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = rowIconTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = rowTextTint,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Main Row: [ Customizable Floating Capsule ] + [ Optional Detached Hub Orb ]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(safeNav.barWidthFraction),
                ) {
                    val capsuleTouchActive = pressedSlot != null || isScrubbing || tapLensActive
                    val capsuleRootOffset = remember { BoooqdOffsetHolder() }
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(barHeight)
                            .onGloballyPositioned { capsuleRootOffset.value = it.positionInRoot() }
                            .pointerInput(mainTabs) {
                                val padPx = with(density) { 4.dp.toPx() }
                                val maxRel = tabCount.toFloat() - 0.001f
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val totalW = size.width.toFloat().coerceAtLeast(1f)
                                        val slotPx = ((totalW - padPx * 2f) / tabCount.toFloat()).coerceAtLeast(1f)
                                        val firstChange = event.changes.firstOrNull()
                                        when (event.type) {
                                            PointerEventType.Enter, PointerEventType.Move -> {
                                                val pressed = event.changes.firstOrNull { it.pressed }
                                                if (pressed != null) {
                                                    val rel = ((pressed.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                                    val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                                    pressedSlot = nearestIdx
                                                    if (isScrubbing && nearestIdx != scrubSlot) {
                                                        scrubSlot = nearestIdx
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                } else if (firstChange != null) {
                                                    isCapsuleHovered = true
                                                    val rel = ((firstChange.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                                    hoveredSlot = rel.toInt().coerceIn(0, maxIdx)
                                                }
                                            }
                                            PointerEventType.Exit -> {
                                                isCapsuleHovered = false
                                                hoveredSlot = null
                                            }
                                            PointerEventType.Press -> {
                                                val pressed = event.changes.firstOrNull { it.pressed }
                                                if (pressed != null) {
                                                    val rel = ((pressed.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                                    val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                                    pressedSlot = nearestIdx
                                                    scrubSlot = nearestIdx
                                                }
                                            }
                                            PointerEventType.Release -> {
                                                pressedSlot = null
                                                isCapsuleHovered = false
                                                hoveredSlot = null
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                            .pointerInput(mainTabs) {
                                val padPx = with(density) { 4.dp.toPx() }
                                val maxRel = tabCount.toFloat() - 0.001f
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        val totalW = size.width.toFloat().coerceAtLeast(1f)
                                        val slotPx = ((totalW - padPx * 2f) / tabCount.toFloat()).coerceAtLeast(1f)
                                        longPressedTabIdx = null
                                        val rel = ((offset.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                        val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                        isScrubbing = true
                                        scrubSlot = nearestIdx
                                        pressedSlot = nearestIdx
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        val totalW = size.width.toFloat().coerceAtLeast(1f)
                                        val slotPx = ((totalW - padPx * 2f) / tabCount.toFloat()).coerceAtLeast(1f)
                                        change.consume()
                                        val rel = ((change.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                        val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                        if (nearestIdx != scrubSlot) {
                                            scrubSlot = nearestIdx
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        pressedSlot = nearestIdx
                                    },
                                    onDragEnd = {
                                        val finalSlot = scrubSlot.coerceIn(0, maxIdx)
                                        val targetTab = mainTabs[finalSlot].tab
                                        isScrubbing = false
                                        pressedSlot = null
                                        tapLensSlot = finalSlot
                                        tapLensPulseToken++
                                        tabPopCounter++
                                        tabPopPulseSlot = finalSlot to tabPopCounter
                                        onSelectMainTab(targetTab)
                                    },
                                    onDragCancel = {
                                        isScrubbing = false
                                        pressedSlot = null
                                    },
                                )
                            },
                    ) {
                        val capsuleMaxW = maxWidth
                        val horizontalPad = 4.dp
                        val slotWidth = ((capsuleMaxW - horizontalPad * 2) / tabCount.toFloat()).coerceAtLeast(1.dp)
                        val showTabLabels = safeNav.showLabels && slotWidth >= 42.dp
                        val lensShape = selectedShape
                        val lensHeight = (barHeight - horizontalPad * 2).coerceAtLeast(1.dp)

                        // Target slot tracks the finger/cursor while pressing, scrubbing, tapping, or hovering
                        val capsuleGlassActive = capsuleTouchActive || isCapsuleHovered
                        val desiredSlot = when {
                            isScrubbing -> scrubSlot.toFloat()
                            pressedSlot != null -> (pressedSlot ?: 0).toFloat()
                            tapLensActive && tapLensSlot != null -> (tapLensSlot ?: 0).toFloat()
                            isCapsuleHovered && hoveredSlot != null -> (hoveredSlot ?: 0).toFloat()
                            activeMainIdx >= 0 -> activeMainIdx.toFloat()
                            else -> scrubSlot.toFloat().coerceIn(0f, maxIdx.toFloat())
                        }.coerceIn(0f, maxIdx.toFloat())

                        val animatedSlot by animateFloatAsState(
                            targetValue = desiredSlot,
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else {
                                spring(
                                    dampingRatio = if (isScrubbing) 0.90f else 0.86f,
                                    stiffness = if (isScrubbing) 680f else 420f,
                                )
                            },
                            label = "nav_lens_slot",
                        )
                        // Liquid lens pops on touch/hover (deblurs strictly inside the rounded contour!)
                        val lensPopProgress by animateFloatAsState(
                            targetValue = if (capsuleGlassActive) 1f else 0f,
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else if (capsuleGlassActive) {
                                spring(dampingRatio = 0.82f, stiffness = 420f)
                            } else {
                                tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            },
                            label = "nav_lens_pop",
                        )

                        val padPx = with(density) { horizontalPad.toPx() }
                        val slotPx = with(density) { slotWidth.toPx() }
                        val lensHeightPx = with(density) { lensHeight.toPx() }
                        val barHeightPx = with(density) { barHeight.toPx() }
                        val selectedCornerPx = with(density) { safeNav.selectedRoundnessDp.dp.toPx() }

                        // Layer 1: Solid 2D / Blur Capsule with selective DstOut transparent cutout ONLY under active lens
                        EdgelessGlassBackdrop(
                            glassStyle = glassStyle,
                            isDark = glass.isDark,
                            shape = barShape,
                            hovered = false,
                            transparentProgress = 0f,
                            useLiveBackdrop = false,
                            bgOpacityOverride = safeNav.barBgOpacity,
                            blurStrengthOverride = safeNav.barBlurStrength,
                            borderWidthDp = safeNav.barBorderWidthDp,
                            borderOpacityOverride = safeNav.barBorderOpacity,
                            cutoutLensProvider = if (safeNav.deblurInsideLens) {
                                {
                                    val p = lensPopProgress.coerceIn(0f, 1f)
                                    if (p <= 0.01f) {
                                        null
                                    } else {
                                        val liveSlot = animatedSlot.coerceIn(0f, maxIdx.toFloat())
                                        val travel = abs(liveSlot - desiredSlot).coerceIn(0f, 1f)
                                        val liquidStretch = if (reducedMotion) 0f else travel * 0.022f
                                        val uniformPopScale = 0.90f + 0.22f * p
                                        val sx = uniformPopScale + liquidStretch
                                        val sy = uniformPopScale
                                        val cutW = slotPx * sx
                                        val cutH = lensHeightPx * sy
                                        val centerX = padPx + liveSlot * slotPx + slotPx * 0.5f
                                        val centerY = barHeightPx * 0.5f
                                        val cutR = minOf(selectedCornerPx * sy, minOf(cutW, cutH) * 0.5f).coerceAtLeast(0f)
                                        LensCutoutSpec(
                                            leftPx = centerX - cutW * 0.5f,
                                            topPx = centerY - cutH * 0.5f,
                                            widthPx = cutW,
                                            heightPx = cutH,
                                            cornerRadiusPx = cutR,
                                            alpha = p,
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Layer 1.5: Persistent Selected Border/Indicator (when user enables Always Visible)
                        if (safeNav.indicatorAlwaysVisible && activeMainIdx >= 0) {
                            val persistentSlot = if (capsuleGlassActive) animatedSlot else activeMainIdx.toFloat()
                            BoooqdSelectedBorderOverlay(
                                style = safeNav.selectedBorderStyle,
                                roundnessDp = safeNav.selectedRoundnessDp,
                                borderWidthDp = safeNav.selectedBorderWidthDp,
                                borderOpacity = safeNav.selectedBorderOpacity,
                                accentTint = activeContentTint,
                                isDark = glass.isDark,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .size(width = slotWidth, height = lensHeight)
                                    .graphicsLayer {
                                        translationX = padPx + persistentSlot.coerceIn(0f, maxIdx.toFloat()) * slotPx
                                        alpha = (1f - lensPopProgress * 0.85f).coerceIn(0f, 1f)
                                    },
                            )
                        }

                        // Layer 2: Liquid Glass Lens — renders specular meniscus rim right over the transparent hole
                        if (lensPopProgress > 0.01f) {
                            LiquidGlassSlidingLens(
                                glassStyle = glassStyle,
                                isDark = glass.isDark,
                                shape = lensShape,
                                activeMotion = pressedSlot != null || isScrubbing,
                                cornerRadiusDp = safeNav.selectedRoundnessDp,
                                accentTint = activeContentTint,
                                selectedBorderStyle = safeNav.selectedBorderStyle,
                                selectedBorderWidthDp = safeNav.selectedBorderWidthDp,
                                selectedBorderOpacity = safeNav.selectedBorderOpacity,
                                deblurInsideLens = safeNav.deblurInsideLens,
                                useLiveBackdrop = false,
                                originInRootProvider = {
                                    val liveSlot = animatedSlot.coerceIn(0f, maxIdx.toFloat())
                                    Offset(
                                        x = capsuleRootOffset.value.x + padPx + liveSlot * slotPx,
                                        y = capsuleRootOffset.value.y + padPx,
                                    )
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .size(width = slotWidth, height = lensHeight)
                                    .graphicsLayer {
                                        val liveSlot = animatedSlot.coerceIn(0f, maxIdx.toFloat())
                                        val travel = abs(liveSlot - desiredSlot).coerceIn(0f, 1f)
                                        val liquidStretch = if (reducedMotion) 0f else travel * 0.022f
                                        val p = lensPopProgress
                                        val uniformPopScale = 0.90f + 0.22f * p

                                        translationX = padPx + liveSlot * slotPx
                                        scaleX = uniformPopScale + liquidStretch
                                        scaleY = uniformPopScale
                                        alpha = p.coerceIn(0f, 1f)
                                    },
                            )
                        }

                        // Layer 3: Crisp tabs — selected is bold theme accent color; idle has zero pill behind it
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontalPad),
                        ) {
                            mainTabs.forEachIndexed { idx, item ->
                                val selected = if (isScrubbing) scrubSlot == idx else activeTab == item.tab
                                val isInteracting = activeInteractionSlot == idx || (tapLensActive && tapLensSlot == idx)
                                val popPulse = if (tabPopPulseSlot?.first == idx) tabPopPulseSlot?.second ?: 0 else 0
                                val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                                val targetTint = when {
                                    selected -> activeContentTint
                                    isInteracting -> interactiveNeutralTint
                                    else -> inactiveContentTint
                                }
                                val contentTint by animateColorAsState(
                                    targetValue = targetTint,
                                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                                    label = "nav_slot_tint_$idx",
                                )
                                val isProfileWithAvatar = item.tab == OpenShelfTab.PROFILE && !avatarUrl.isNullOrBlank()
                                val contentMagnify by animateFloatAsState(
                                    targetValue = when {
                                        pressedSlot == idx || (isScrubbing && scrubSlot == idx) || (tapLensActive && tapLensSlot == idx) -> 1.055f
                                        isCapsuleHovered && hoveredSlot == idx -> 1.045f
                                        else -> 1f
                                    },
                                    animationSpec = if (reducedMotion) {
                                        snap()
                                    } else {
                                        spring(dampingRatio = 0.84f, stiffness = 400f)
                                    },
                                    label = "nav_slot_magnify_$idx",
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                longPressedTabIdx = null
                                                scrubSlot = idx
                                                tapLensSlot = idx
                                                tapLensPulseToken++
                                                tabPopCounter++
                                                tabPopPulseSlot = idx to tabPopCounter
                                                onSelectMainTab(item.tab)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                longPressedTabIdx = if (longPressedTabIdx == idx) null else idx
                                            },
                                        )
                                        .testTag(item.tag),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = contentMagnify
                                            scaleY = contentMagnify
                                        },
                                    ) {
                                        if (isProfileWithAvatar) {
                                            val context = LocalContext.current
                                            val avatarReq = remember(avatarUrl, context) {
                                                ImageRequest.Builder(context)
                                                    .data(avatarUrl)
                                                    .size(96, 96)
                                                    .precision(Precision.INEXACT)
                                                    .crossfade(false)
                                                    .build()
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                border = if (selected) {
                                                    BorderStroke(1.8.dp, activeContentTint)
                                                } else {
                                                    null
                                                },
                                                modifier = Modifier.size(resolvedIconSize + 1.dp),
                                            ) {
                                                AsyncImage(
                                                    model = avatarReq,
                                                    contentDescription = label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        } else if (item.tab == OpenShelfTab.UPLOAD) {
                                            AnimatedBottomNavUploadIcon(
                                                isUploading = isUploadingBook,
                                                uploadProgressFlow = uploadProgressFlow,
                                                selected = selected,
                                                selectedIcon = item.selectedIcon,
                                                unselectedIcon = item.unselectedIcon,
                                                contentDescription = label,
                                                tint = contentTint,
                                                size = resolvedIconSize,
                                                lang = lang,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label,
                                                tint = contentTint,
                                                modifier = Modifier.size(resolvedIconSize),
                                            )
                                        }
                                        val renderThisLabel = showTabLabels && (!safeNav.activeLabelOnly || selected || isInteracting)
                                        if (renderThisLabel) {
                                            Spacer(Modifier.height(1.5.dp))
                                            Text(
                                                text = label,
                                                fontSize = resolvedLabelSp,
                                                lineHeight = (safeNav.labelSizeSp + 1.5f).sp,
                                                fontWeight = if (selected) resolvedActiveFontWeight else resolvedInactiveFontWeight,
                                                color = contentTint,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Optional Detached Right Hub ("More") Orb
                    if (safeNav.showHubOrb) {
                    val hubLabel = when {
                        activeHubSpec != null -> if (lang == AppLang.BN) activeHubSpec.labelBn else activeHubSpec.labelEn
                        lang == AppLang.BN -> "আরও"
                        else -> "More"
                    }
                    val hubInteraction = remember { MutableInteractionSource() }
                    val hubPressed by hubInteraction.collectIsPressedAsState()
                    val hubTouchActive = hubPressed || hubTapLensActive
                    val hubGlassActive = hubTouchActive || isHubHovered
                    val hubLensPopProgress by animateFloatAsState(
                        targetValue = if (hubGlassActive) 1f else 0f,
                        animationSpec = if (reducedMotion) {
                            snap()
                        } else if (hubGlassActive) {
                            spring(dampingRatio = 0.82f, stiffness = 420f)
                        } else {
                            tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        },
                        label = "hub_orb_lens_pop",
                    )
                    val hubMagnify by animateFloatAsState(
                        targetValue = if (hubGlassActive) 1.05f else 1f,
                        animationSpec = if (reducedMotion) {
                            snap()
                        } else {
                            spring(dampingRatio = 0.84f, stiffness = 400f)
                        },
                        label = "hub_orb_magnify",
                    )
                    val hubTargetTint = when {
                        isHubActive -> activeContentTint
                        hubGlassActive -> interactiveNeutralTint
                        else -> inactiveContentTint
                    }
                    val hubTint by animateColorAsState(
                        targetValue = hubTargetTint,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "hub_orb_tint",
                    )
                    val hubRootOffset = remember { BoooqdOffsetHolder() }
                    val hubPadPx = with(density) { 4.dp.toPx() }
                    val hubShape = barShape
                    val hubLensShape = selectedShape

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(barHeight)
                            .onGloballyPositioned { hubRootOffset.value = it.positionInRoot() }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        when (event.type) {
                                            PointerEventType.Enter, PointerEventType.Move -> {
                                                if (event.changes.none { it.pressed }) {
                                                    isHubHovered = true
                                                }
                                            }
                                            PointerEventType.Exit, PointerEventType.Release -> isHubHovered = false
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                            .testTag("nav_tab_hub")
                            .clickable(
                                interactionSource = hubInteraction,
                                indication = null,
                                onClick = {
                                    longPressedTabIdx = null
                                    hubTapLensToken++
                                    hubPopCounter++
                                    onToggleHubMenu()
                                },
                            ),
                    ) {
                        val hubOrbPx = with(density) { barHeight.toPx() }
                        val hubInnerPx = with(density) { (barHeight - 8.dp).coerceAtLeast(1.dp).toPx() }
                        val hubSelectedCornerPx = with(density) { safeNav.selectedRoundnessDp.dp.toPx() }

                        // Outer orb stays solid 2D (or blurred); only the inner lens turns transparent on click/hover
                        EdgelessGlassBackdrop(
                            glassStyle = glassStyle,
                            isDark = glass.isDark,
                            shape = hubShape,
                            hovered = false,
                            transparentProgress = 0f,
                            useLiveBackdrop = false,
                            bgOpacityOverride = safeNav.barBgOpacity,
                            blurStrengthOverride = safeNav.barBlurStrength,
                            borderWidthDp = safeNav.barBorderWidthDp,
                            borderOpacityOverride = safeNav.barBorderOpacity,
                            cutoutLensProvider = if (safeNav.deblurInsideLens) {
                                {
                                    val p = hubLensPopProgress.coerceIn(0f, 1f)
                                    if (p <= 0.01f) {
                                        null
                                    } else {
                                        val s = 0.90f + 0.22f * p
                                        val cutSize = hubInnerPx * s
                                        val offset = (hubOrbPx - cutSize) * 0.5f
                                        val cutR = minOf(hubSelectedCornerPx * s, cutSize * 0.5f).coerceAtLeast(0f)
                                        LensCutoutSpec(
                                            leftPx = offset,
                                            topPx = offset,
                                            widthPx = cutSize,
                                            heightPx = cutSize,
                                            cornerRadiusPx = cutR,
                                            alpha = p,
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (safeNav.indicatorAlwaysVisible && isHubActive) {
                            BoooqdSelectedBorderOverlay(
                                style = safeNav.selectedBorderStyle,
                                roundnessDp = safeNav.selectedRoundnessDp,
                                borderWidthDp = safeNav.selectedBorderWidthDp,
                                borderOpacity = safeNav.selectedBorderOpacity,
                                accentTint = activeContentTint,
                                isDark = glass.isDark,
                                modifier = Modifier
                                    .size((barHeight - 8.dp).coerceAtLeast(1.dp))
                                    .graphicsLayer {
                                        alpha = (1f - hubLensPopProgress * 0.85f).coerceIn(0f, 1f)
                                    },
                            )
                        }
                        if (hubLensPopProgress > 0.01f) {
                            LiquidGlassSlidingLens(
                                glassStyle = glassStyle,
                                isDark = glass.isDark,
                                shape = hubLensShape,
                                activeMotion = hubPressed,
                                cornerRadiusDp = safeNav.selectedRoundnessDp,
                                accentTint = activeContentTint,
                                selectedBorderStyle = safeNav.selectedBorderStyle,
                                selectedBorderWidthDp = safeNav.selectedBorderWidthDp,
                                selectedBorderOpacity = safeNav.selectedBorderOpacity,
                                deblurInsideLens = safeNav.deblurInsideLens,
                                useLiveBackdrop = false,
                                originInRootProvider = {
                                    Offset(
                                        x = hubRootOffset.value.x + hubPadPx,
                                        y = hubRootOffset.value.y + hubPadPx,
                                    )
                                },
                                modifier = Modifier
                                    .size((barHeight - 8.dp).coerceAtLeast(1.dp))
                                    .graphicsLayer {
                                        val p = hubLensPopProgress
                                        val s = 0.90f + 0.22f * p
                                        alpha = p.coerceIn(0f, 1f)
                                        scaleX = s
                                        scaleY = s
                                    },
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.graphicsLayer {
                                scaleX = hubMagnify
                                scaleY = hubMagnify
                            },
                        ) {
                            Icon(
                                imageVector = activeHubSpec?.icon
                                    ?: if (isHubActive) BoooqdModernIcons.BentoFilled else BoooqdModernIcons.BentoOutline,
                                contentDescription = hubLabel,
                                tint = hubTint,
                                modifier = Modifier.size(resolvedIconSize),
                            )
                            val renderHubLabel = safeNav.showLabels && (!safeNav.activeLabelOnly || isHubActive)
                            if (renderHubLabel) {
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = hubLabel,
                                    fontSize = resolvedLabelSp,
                                    lineHeight = (safeNav.labelSizeSp + 1.5f).sp,
                                    fontWeight = if (isHubActive) resolvedActiveFontWeight else resolvedInactiveFontWeight,
                                    color = hubTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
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

/**
 * Renders the static upload icon at rest, and a crisp progress ring indicator
 * only while an upload is actively running.
 */
@Composable
fun AnimatedBottomNavUploadIcon(
    isUploading: Boolean,
    uploadProgressFlow: StateFlow<Float>?,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    contentDescription: String?,
    tint: Color,
    size: Dp = 22.dp,
    lang: AppLang = AppLang.EN,
    modifier: Modifier = Modifier,
) {
    val activeAccent = MaterialTheme.colorScheme.primary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        if (!isUploading) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size),
            )
        } else {
            val rawProgress = if (uploadProgressFlow != null) {
                uploadProgressFlow.collectAsStateWithLifecycle().value
            } else {
                0f
            }
            val progress = rawProgress.coerceIn(0.08f, 1f)
            val uploadingCd = if (lang == AppLang.BN) "আপলোড হচ্ছে" else "Uploading book"
            val headPath = remember { Path() }
            val trayPath = remember { Path() }
            Canvas(
                modifier = Modifier
                    .size(size + 3.dp)
                    .semantics { this.contentDescription = uploadingCd }
                    .testTag("nav_tab_upload_active_icon"),
            ) {
                val w = this.size.width
                val h = this.size.height
                val strokePx = w * 0.095f
                val inset = strokePx * 0.65f
                val arcSize = Size(w - inset * 2f, h - inset * 2f)
                val arcTopLeft = Offset(inset, inset)

                drawCircle(
                    color = activeAccent.copy(alpha = 0.2f),
                    radius = arcSize.width / 2f,
                    center = Offset(w / 2f, h / 2f),
                    style = Stroke(width = strokePx),
                )
                drawArc(
                    color = activeAccent,
                    startAngle = -90f,
                    sweepAngle = (progress * 360f).coerceIn(36f, 360f),
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )

                val cx = w * 0.5f
                val arrowTopY = h * 0.28f
                val arrowBottomY = h * 0.58f
                val headHalfW = w * 0.145f
                val headDrop = h * 0.135f

                drawLine(
                    color = activeAccent,
                    start = Offset(cx, arrowBottomY),
                    end = Offset(cx, arrowTopY + strokePx * 0.35f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                headPath.reset()
                headPath.moveTo(cx - headHalfW, arrowTopY + headDrop)
                headPath.lineTo(cx, arrowTopY)
                headPath.lineTo(cx + headHalfW, arrowTopY + headDrop)
                drawPath(
                    path = headPath,
                    color = activeAccent,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                val trayY = h * 0.70f
                val trayHalfW = w * 0.21f
                val trayLipH = h * 0.055f
                trayPath.reset()
                trayPath.moveTo(cx - trayHalfW, trayY - trayLipH)
                trayPath.lineTo(cx - trayHalfW, trayY)
                trayPath.lineTo(cx + trayHalfW, trayY)
                trayPath.lineTo(cx + trayHalfW, trayY - trayLipH)
                drawPath(
                    path = trayPath,
                    color = activeAccent,
                    style = Stroke(width = strokePx * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}


