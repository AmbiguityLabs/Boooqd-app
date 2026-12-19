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
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.UserProfile
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import androidx.compose.foundation.layout.defaultMinSize
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.LocalBoooqdGlassFrost
import com.example.openshelf.ui.theme.boooqdGlassHoverPop
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdPrismLensEffect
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
            MenuShortcutId.MOOD -> onOpenMood()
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
                        MenuShortcutId.MOOD,
                        MenuShortcutId.TOGGLE_THEME,
                        MenuShortcutId.APPEARANCE_THEMES,
                    )
                    val discoverShortcuts = shortcutsToShow.filter { it in discoverIds }
                    val toolShortcuts = shortcutsToShow.filter { it in toolsIds }
                    val pinnedTabShortcuts = shortcutsToShow.filter { it !in discoverIds && it !in toolsIds }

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

@Stable
class BoooqdBackdropState(val layer: GraphicsLayer) {
    var rootOffset by mutableStateOf(Offset.Zero)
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
 * Shared Frosted Glass Backdrop supporting two distinct aesthetic variants:
 * - [BottomNavGlassStyle.TRANSPARENT] -> **Clear (iOS)**: crystal-clear translucent optics with curved
 *   chromatic rim dispersion and sharp specular catchlights.
 * - [BottomNavGlassStyle.BLUR] -> **Blur (One UI)**: creamy satin frosted diffusion with subtle warm/cool
 *   atmospheric blend and lightweight tiled frosted micro-grain.
 */
@Composable
fun BoooqdFrostedGlassBackdrop(
    glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    frostLevel: Float = LocalBoooqdGlassFrost.current,
    isPopover: Boolean = false,
    hovered: Boolean = false,
) {
    val isBlur = glassStyle == BottomNavGlassStyle.BLUR
    val glass = LocalBoooqdGlass.current
    val primaryTint = MaterialTheme.colorScheme.primary
    val tertiaryTint = MaterialTheme.colorScheme.tertiary
    val clampedFrost = frostLevel.coerceIn(0.25f, 1.0f)

    val fillTint = when {
        isDark && isPopover -> Color(0xFF0A0A0C).copy(alpha = if (isBlur) 0.96f else 0.90f)
        isDark && isBlur -> Color(0xFF070709).copy(alpha = (0.80f + 0.16f * clampedFrost).coerceIn(0.76f, 0.96f))
        isDark -> Color(0xFF000000).copy(alpha = (0.48f + 0.28f * clampedFrost).coerceIn(0.42f, 0.80f))
        isPopover -> Color(0xFFFFFFFF).copy(alpha = if (isBlur) 0.96f else 0.86f)
        isBlur -> Color(0xFFF6F7FB).copy(alpha = (0.68f + 0.26f * clampedFrost).coerceIn(0.64f, 0.95f))
        else -> Color(0xFFFFFFFF).copy(alpha = (0.20f + 0.26f * clampedFrost).coerceIn(0.18f, 0.52f))
    }

    val borderBrush = if (isBlur) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = if (hovered) 0.30f else if (isPopover) 0.22f else 0.17f),
                    Color.White.copy(alpha = if (isPopover) 0.10f else 0.06f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = if (hovered) 0.96f else 0.86f),
                    Color.Black.copy(alpha = if (isPopover) 0.11f else 0.08f),
                )
            },
        )
    } else {
        // Clear (iOS) chromatic dispersion specular bezel
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    glass.prismCyan.copy(alpha = if (hovered) 0.42f else 0.26f),
                    Color.White.copy(alpha = if (hovered) 0.40f else 0.24f),
                    glass.prismViolet.copy(alpha = if (hovered) 0.36f else 0.20f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = if (hovered) 0.98f else 0.88f),
                    glass.prismCyan.copy(alpha = if (hovered) 0.32f else 0.18f),
                    glass.prismAmber.copy(alpha = if (hovered) 0.22f else 0.12f),
                )
            },
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    val grainBrush = if (isBlur) BoooqdFrostGrainTile.brush else null
    val cornerApprox = if (shape == CircleShape) 30f else 22f

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) {
                    if (isPopover) 12.dp else if (hovered) 6.dp else 0.dp
                } else {
                    if (isPopover) 18.dp else if (hovered) 14.dp else if (isBlur) 10.dp else 6.dp
                },
                shape = shape,
                clip = false,
                spotColor = Color.Black.copy(alpha = if (isDark) 0.60f else if (isPopover) 0.20f else 0.14f),
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else if (isPopover) 0.12f else 0.08f),
            )
            .background(fillTint, shape)
            .then(
                if (isBlur) {
                    Modifier.background(
                        brush = Brush.linearGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = if (hovered) 0.14f else 0.08f),
                                    primaryTint.copy(alpha = 0.05f),
                                    tertiaryTint.copy(alpha = 0.04f),
                                    Color.Transparent,
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = if (hovered) 0.62f else 0.44f),
                                    primaryTint.copy(alpha = 0.05f),
                                    tertiaryTint.copy(alpha = 0.04f),
                                    Color.White.copy(alpha = 0.18f),
                                )
                            },
                            start = Offset.Zero,
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                        ),
                        shape = shape,
                    )
                } else {
                    // Clear (iOS): top meniscus catchlight + optical bottom bounce
                    Modifier.background(
                        brush = Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = if (hovered) 0.16f else 0.08f),
                                    Color.Transparent,
                                    glass.prismCyan.copy(alpha = if (hovered) 0.08f else 0.03f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = if (hovered) 0.56f else 0.34f),
                                    Color.Transparent,
                                    primaryTint.copy(alpha = 0.03f),
                                )
                            },
                        ),
                        shape = shape,
                    )
                },
            )
            .then(
                if (!isBlur && !isPopover) {
                    Modifier.boooqdPrismLensEffect(
                        cornerRadiusDp = cornerApprox,
                        animated = false,
                        prismStrength = if (hovered) 0.56f else 0.36f,
                        borderWidthDp = 0f,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .then(
                if (grainBrush != null) {
                    Modifier.drawBehind {
                        drawRect(brush = grainBrush, alpha = 0.035f + 0.03f * clampedFrost)
                    }
                } else {
                    Modifier
                },
            )
            .border(
                width = if (isPopover) 0.85.dp else if (hovered) 0.9.dp else 0.7.dp,
                brush = borderBrush,
                shape = shape,
            ),
    )
}

@Composable
private fun EdgelessGlassBackdrop(
    glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    isPopover: Boolean = false,
    hovered: Boolean = false,
) {
    BoooqdFrostedGlassBackdrop(
        glassStyle = glassStyle,
        isDark = isDark,
        shape = shape,
        isPopover = isPopover,
        hovered = hovered,
        modifier = modifier,
    )
}

@Composable
fun BoooqdFrostedInteractionPill(
    glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    frostLevel: Float = LocalBoooqdGlassFrost.current,
) {
    val isBlur = glassStyle == BottomNavGlassStyle.BLUR
    val glass = LocalBoooqdGlass.current
    val clampedFrost = frostLevel.coerceIn(0.25f, 1.0f)
    val grainBrush = if (isBlur) BoooqdFrostGrainTile.brush else null

    Box(
        modifier = modifier.clip(shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (isBlur) {
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.24f + 0.08f * clampedFrost),
                                    Color.White.copy(alpha = 0.10f + 0.05f * clampedFrost),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = (0.72f + 0.20f * clampedFrost).coerceAtMost(0.96f)),
                                    Color.White.copy(alpha = (0.48f + 0.18f * clampedFrost).coerceAtMost(0.76f)),
                                )
                            },
                        )
                    } else {
                        Brush.linearGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.20f + 0.06f * clampedFrost),
                                    glass.prismCyan.copy(alpha = 0.10f),
                                    Color.White.copy(alpha = 0.07f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.56f + 0.14f * clampedFrost),
                                    glass.prismCyan.copy(alpha = 0.12f),
                                    Color.White.copy(alpha = 0.22f),
                                )
                            },
                            start = Offset.Zero,
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                        )
                    },
                )
                .then(
                    if (grainBrush != null) {
                        Modifier.drawBehind {
                            drawRect(brush = grainBrush, alpha = 0.045f)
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
                        brush = if (isBlur) {
                            Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = 0.08f),
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.92f),
                                        Color.Black.copy(alpha = 0.08f),
                                    )
                                },
                            )
                        } else {
                            Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(
                                        glass.prismCyan.copy(alpha = 0.52f),
                                        Color.White.copy(alpha = 0.44f),
                                        glass.prismViolet.copy(alpha = 0.36f),
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.92f),
                                        glass.prismCyan.copy(alpha = 0.38f),
                                        Color.White.copy(alpha = 0.45f),
                                    )
                                },
                            )
                        },
                        cornerRadius = corner,
                        style = Stroke(width = 0.75.dp.toPx()),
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
 * Refined raised clear Liquid Glass loupe lens inspired by iOS 26 / concept glass tab bars,
 * intentionally restrained so the edges stay crisp and clean (no extreme chromatic warping)
 * and the vertical lift stays subtle (~2.dp at rest, ~3.5.dp when actively pressed/scrubbed).
 */
@Composable
private fun LiquidGlassSlidingLens(
    glassStyle: BottomNavGlassStyle,
    isDark: Boolean,
    shape: Shape,
    activeMotion: Boolean,
    modifier: Modifier = Modifier,
    cornerRadiusFraction: Float = 0.44f,
    frostLevel: Float = LocalBoooqdGlassFrost.current,
) {
    val isBlur = glassStyle == BottomNavGlassStyle.BLUR
    val clampedFrost = frostLevel.coerceIn(0.25f, 1.0f)
    val grainBrush = if (isBlur) BoooqdFrostGrainTile.brush else null

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) {
                    if (activeMotion) 8.dp else 4.dp
                } else {
                    if (activeMotion) 10.dp else 6.dp
                },
                shape = shape,
                clip = false,
                spotColor = Color.Black.copy(alpha = if (isDark) 0.56f else 0.16f),
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.08f),
            )
            .clip(shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                val cr = CornerRadius(minOf(w, h) * cornerRadiusFraction, minOf(w, h) * cornerRadiusFraction)

                // 1. Clean translucent optical lens body
                val bodyBrush = if (isBlur) {
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.18f + 0.06f * clampedFrost),
                                Color(0xFFFFFFFF).copy(alpha = 0.08f + 0.03f * clampedFrost),
                                Color(0xFFFFFFFF).copy(alpha = 0.12f + 0.04f * clampedFrost),
                            )
                        } else {
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = (0.68f + 0.16f * clampedFrost).coerceAtMost(0.90f)),
                                Color(0xFFF6F8FC).copy(alpha = (0.44f + 0.16f * clampedFrost).coerceAtMost(0.72f)),
                                Color(0xFFFFFFFF).copy(alpha = (0.58f + 0.14f * clampedFrost).coerceAtMost(0.82f)),
                            )
                        },
                    )
                } else {
                    // Crystal-clear optical glass center (minimal tint, crisp depth)
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.16f),
                                Color(0xFFFFFFFF).copy(alpha = 0.03f),
                                Color(0xFF0A0A0D).copy(alpha = 0.08f),
                                Color(0xFFEAF2FF).copy(alpha = 0.12f),
                            )
                        } else {
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.48f),
                                Color(0xFFFFFFFF).copy(alpha = 0.14f),
                                Color(0xFFF4F7FC).copy(alpha = 0.10f),
                                Color(0xFFFFFFFF).copy(alpha = 0.34f),
                            )
                        },
                    )
                }
                drawRoundRect(brush = bodyBrush, cornerRadius = cr)

                // 2. Subtle frosted micro-grain for One UI Blur style only
                if (grainBrush != null) {
                    drawRoundRect(brush = grainBrush, cornerRadius = cr, alpha = 0.035f)
                }

                // 3. Soft curved top meniscus glass highlight (clipped to exact lens shape)
                val topBandH = h * 0.24f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFFEFF5FF).copy(alpha = if (isBlur) 0.22f else 0.30f),
                                Color(0xFFFFFFFF).copy(alpha = if (isBlur) 0.06f else 0.09f),
                                Color.Transparent,
                            )
                        } else {
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = if (isBlur) 0.70f else 0.78f),
                                Color(0xFFEEF4FF).copy(alpha = if (isBlur) 0.22f else 0.26f),
                                Color.Transparent,
                            )
                        },
                        startY = 0f,
                        endY = topBandH,
                    ),
                    size = Size(w, topBandH),
                )

                // 4. Soft curved bottom bounce reflection (clipped to exact lens shape)
                val bottomBandH = h * 0.20f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.Transparent,
                                Color(0xFFE6F0FF).copy(alpha = if (isBlur) 0.10f else 0.15f),
                                Color(0xFFFFFFFF).copy(alpha = if (isBlur) 0.18f else 0.24f),
                            )
                        } else {
                            listOf(
                                Color.Transparent,
                                Color(0xFFDCE6F5).copy(alpha = if (isBlur) 0.14f else 0.18f),
                                Color(0xFFFFFFFF).copy(alpha = if (isBlur) 0.48f else 0.56f),
                            )
                        },
                        startY = h - bottomBandH,
                        endY = h,
                    ),
                    topLeft = Offset(0f, h - bottomBandH),
                    size = Size(w, bottomBandH),
                )

                // 5. Gentle optical side-wall shading so the lens feels convex without edge distortion
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        0.0f to (if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101828).copy(alpha = 0.055f)),
                        0.12f to Color.Transparent,
                        0.88f to Color.Transparent,
                        1.0f to (if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101828).copy(alpha = 0.055f)),
                    ),
                    cornerRadius = cr,
                )

                // 6. Clean razor-fine inner bevel rim (crisp white/silver top & bottom, quiet sides)
                val innerInset = 1.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFFF5F9FF).copy(alpha = 0.38f),
                                Color.Transparent,
                                Color(0xFFEAF2FF).copy(alpha = 0.22f),
                            )
                        } else {
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.72f),
                                Color.Transparent,
                                Color(0xFFFFFFFF).copy(alpha = 0.42f),
                            )
                        },
                    ),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size((w - innerInset * 2f).coerceAtLeast(1f), (h - innerInset * 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(
                        (cr.x - innerInset).coerceAtLeast(1f),
                        (cr.y - innerInset).coerceAtLeast(1f),
                    ),
                    style = Stroke(width = 0.85.dp.toPx()),
                )

                // 7. Crisp outer specular hairline edge (neutral crystal — no harsh rainbow/chromatic blobs)
                val strokeW = 0.9.dp.toPx()
                val halfStroke = strokeW * 0.5f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFFF8FBFF).copy(alpha = if (activeMotion) 0.86f else 0.72f),
                                Color(0xFFFFFFFF).copy(alpha = 0.16f),
                                Color(0xFFDCEBFF).copy(alpha = if (activeMotion) 0.62f else 0.48f),
                            )
                        } else {
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.96f),
                                Color(0xFF0F172A).copy(alpha = 0.10f),
                                Color(0xFFFFFFFF).copy(alpha = 0.78f),
                            )
                        },
                    ),
                    topLeft = Offset(halfStroke, halfStroke),
                    size = Size((w - strokeW).coerceAtLeast(1f), (h - strokeW).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = strokeW),
                )
            },
    )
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

    val tabCount = mainTabs.size.coerceAtLeast(1)
    val maxIdx = (tabCount - 1).coerceAtLeast(0)
    val barHeight = 60.dp

    // Pure neutral foreground colors (zero theme-shift flashing on press/hover)
    val activeContentTint = if (glass.isDark) Color.White else Color(0xFF09090B)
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
                        val popoverShape = RoundedCornerShape(22.dp)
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
                        val menuShape = RoundedCornerShape(22.dp)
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

                // Main Row: [ Sleek Edgeless Floating Capsule ] + [ Detached Hub Orb ]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val capsulePopActive = isCapsuleHovered || pressedSlot != null || isScrubbing
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(barHeight)
                            .boooqdGlassHoverPop(
                                active = capsulePopActive,
                                popScale = 1.018f,
                                velocityBoost = 1.45f,
                            )
                            .pointerInput(mainTabs) {
                                val totalW = size.width.toFloat().coerceAtLeast(1f)
                                val padPx = with(density) { 4.dp.toPx() }
                                val slotPx = ((totalW - padPx * 2f) / tabCount.toFloat()).coerceAtLeast(1f)
                                val maxRel = tabCount.toFloat() - 0.001f
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val firstChange = event.changes.firstOrNull()
                                        when (event.type) {
                                            PointerEventType.Enter, PointerEventType.Move -> {
                                                val pressed = event.changes.firstOrNull { it.pressed }
                                                if (pressed != null) {
                                                    isCapsuleHovered = true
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
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                            .pointerInput(mainTabs) {
                                val totalW = size.width.toFloat().coerceAtLeast(1f)
                                val padPx = with(density) { 4.dp.toPx() }
                                val slotPx = ((totalW - padPx * 2f) / tabCount.toFloat()).coerceAtLeast(1f)
                                val maxRel = tabCount.toFloat() - 0.001f
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        longPressedTabIdx = null
                                        val rel = ((offset.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                        val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                        isScrubbing = true
                                        scrubSlot = nearestIdx
                                        pressedSlot = nearestIdx
                                    },
                                    onHorizontalDrag = { change, _ ->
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
                        val showTabLabels = slotWidth >= 46.dp
                        val lensShape = RoundedCornerShape(percent = 44)
                        val lensRestingOverhang = 2.dp
                        val lensHeight = barHeight + lensRestingOverhang * 2

                        // Smooth sliding target slot for the raised clear glass lens
                        val desiredSlot = when {
                            isScrubbing -> scrubSlot.toFloat()
                            activeMainIdx >= 0 -> activeMainIdx.toFloat()
                            else -> scrubSlot.toFloat().coerceIn(0f, maxIdx.toFloat())
                        }.coerceIn(0f, maxIdx.toFloat())

                        val animatedSlot by animateFloatAsState(
                            targetValue = desiredSlot,
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else {
                                spring(
                                    dampingRatio = if (isScrubbing) 0.86f else 0.80f,
                                    stiffness = if (isScrubbing) 720f else 430f,
                                )
                            },
                            label = "nav_lens_slot",
                        )
                        val lensVisibility by animateFloatAsState(
                            targetValue = if (isHubDestination && !isScrubbing) 0f else 1f,
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            label = "nav_lens_alpha",
                        )
                        val lensActiveLift by animateFloatAsState(
                            targetValue = if (isScrubbing || pressedSlot != null) 1f else 0f,
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else {
                                spring(dampingRatio = 0.82f, stiffness = 480f)
                            },
                            label = "nav_lens_lift",
                        )

                        // Layer 1: Floating Frosted Glass Capsule (Clear iOS or Blur One UI)
                        EdgelessGlassBackdrop(
                            glassStyle = glassStyle,
                            isDark = glass.isDark,
                            shape = CircleShape,
                            hovered = capsulePopActive,
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Layer 2: Subtle raised sliding clear Liquid Glass loupe lens
                        if (lensVisibility > 0.01f) {
                            val padPx = with(density) { horizontalPad.toPx() }
                            val slotPx = with(density) { slotWidth.toPx() }
                            val lensExtraW = 4.dp
                            val lensExtraWPx = with(density) { lensExtraW.toPx() }
                            val lensWidth = slotWidth + lensExtraW

                            LiquidGlassSlidingLens(
                                glassStyle = glassStyle,
                                isDark = glass.isDark,
                                shape = lensShape,
                                activeMotion = isScrubbing || pressedSlot != null,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .requiredSize(width = lensWidth, height = lensHeight)
                                    .graphicsLayer {
                                        val pagerSlot = if (!isScrubbing) pagerSlotFractionProvider() else null
                                        val liveSlot = (pagerSlot ?: animatedSlot).coerceIn(0f, maxIdx.toFloat())
                                        val travel = abs(liveSlot - desiredSlot).coerceIn(0f, 1f)
                                        val liquidStretch = if (reducedMotion) 0f else travel * 0.042f
                                        val liftScaleX = 1f + 0.028f * lensActiveLift + liquidStretch
                                        val liftScaleY = 1f + 0.042f * lensActiveLift

                                        translationX = padPx + liveSlot * slotPx - lensExtraWPx * 0.5f
                                        scaleX = liftScaleX
                                        scaleY = liftScaleY
                                        alpha = lensVisibility
                                    },
                            )
                        }

                        // Layer 3: Crisp tabs — subtle optical magnification under the raised glass lens
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                        ) {
                            mainTabs.forEachIndexed { idx, item ->
                                val selected = if (isScrubbing) scrubSlot == idx else activeTab == item.tab
                                val isInteracting = activeInteractionSlot == idx
                                val popPulse = if (tabPopPulseSlot?.first == idx) tabPopPulseSlot?.second ?: 0 else 0
                                val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                                val contentTint = if (selected || isInteracting) activeContentTint else inactiveContentTint
                                val isProfileWithAvatar = item.tab == OpenShelfTab.PROFILE && !avatarUrl.isNullOrBlank()
                                val secondaryHoverAlpha by animateFloatAsState(
                                    targetValue = if (!selected && isInteracting) 0.30f else 0f,
                                    animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
                                    label = "nav_slot_hover_alpha_$idx",
                                )
                                val contentMagnify by animateFloatAsState(
                                    targetValue = when {
                                        selected && (isScrubbing || pressedSlot == idx) -> 1.08f
                                        selected -> 1.055f
                                        isInteracting -> 1.03f
                                        else -> 1f
                                    },
                                    animationSpec = if (reducedMotion) {
                                        snap()
                                    } else {
                                        spring(dampingRatio = 0.80f, stiffness = 460f)
                                    },
                                    label = "nav_slot_magnify_$idx",
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .boooqdGlassHoverPop(
                                            active = isInteracting && !selected,
                                            popScale = 1.03f,
                                            velocityBoost = 1.25f,
                                            popTrigger = popPulse,
                                        )
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                longPressedTabIdx = null
                                                scrubSlot = idx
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
                                    // Quiet hover/press cue on unselected slots while the main glass lens rests on the active tab
                                    if (secondaryHoverAlpha > 0.01f) {
                                        LiquidGlassInteractionPill(
                                            glassStyle = glassStyle,
                                            isDark = glass.isDark,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { alpha = secondaryHoverAlpha },
                                        )
                                    }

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
                                                    BorderStroke(1.5.dp, activeContentTint)
                                                } else {
                                                    null
                                                },
                                                modifier = Modifier.size(if (showTabLabels) 23.dp else 26.dp),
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
                                                size = if (showTabLabels) 21.dp else 24.dp,
                                                lang = lang,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label,
                                                tint = contentTint,
                                                modifier = Modifier.size(if (showTabLabels) 21.dp else 24.dp),
                                            )
                                        }
                                        if (showTabLabels) {
                                            Spacer(Modifier.height(1.5.dp))
                                            Text(
                                                text = label,
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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

                    // Detached Right Hub ("More") Orb — matching clear glass lens lift when active/pressed
                    val hubLabel = when {
                        activeHubSpec != null -> if (lang == AppLang.BN) activeHubSpec.labelBn else activeHubSpec.labelEn
                        lang == AppLang.BN -> "আরও"
                        else -> "More"
                    }
                    val hubInteraction = remember { MutableInteractionSource() }
                    val hubPressed by hubInteraction.collectIsPressedAsState()
                    val showHubGlass = hubPressed || isHubHovered || hubMenuOpen
                    val hubGlassAlpha by animateFloatAsState(
                        targetValue = if (showHubGlass) 1f else if (isHubActive) 0.92f else 0f,
                        animationSpec = tween(durationMillis = if (showHubGlass) 105 else 155, easing = FastOutSlowInEasing),
                        label = "hub_orb_glass_alpha",
                    )
                    val hubMagnify by animateFloatAsState(
                        targetValue = when {
                            hubPressed || hubMenuOpen -> 1.07f
                            isHubActive -> 1.045f
                            isHubHovered -> 1.03f
                            else -> 1f
                        },
                        animationSpec = if (reducedMotion) {
                            snap()
                        } else {
                            spring(dampingRatio = 0.80f, stiffness = 460f)
                        },
                        label = "hub_orb_magnify",
                    )
                    val hubTint = if (isHubActive || showHubGlass) activeContentTint else inactiveContentTint

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(barHeight)
                            .boooqdGlassHoverPop(
                                active = showHubGlass,
                                popScale = 1.04f,
                                velocityBoost = 1.35f,
                                popTrigger = hubPopCounter,
                            )
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        when (event.type) {
                                            PointerEventType.Enter, PointerEventType.Move -> isHubHovered = true
                                            PointerEventType.Exit -> isHubHovered = false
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
                                    hubPopCounter++
                                    onToggleHubMenu()
                                },
                            ),
                    ) {
                        EdgelessGlassBackdrop(
                            glassStyle = glassStyle,
                            isDark = glass.isDark,
                            shape = CircleShape,
                            hovered = showHubGlass,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (hubGlassAlpha > 0.01f) {
                            LiquidGlassSlidingLens(
                                glassStyle = glassStyle,
                                isDark = glass.isDark,
                                shape = CircleShape,
                                activeMotion = hubPressed || hubMenuOpen,
                                cornerRadiusFraction = 0.50f,
                                modifier = Modifier
                                    .requiredSize(barHeight + 4.dp)
                                    .graphicsLayer {
                                        alpha = hubGlassAlpha
                                        val s = if (hubPressed || hubMenuOpen) 1.03f else 1f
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
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = hubLabel,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = if (isHubActive) FontWeight.SemiBold else FontWeight.Medium,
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


