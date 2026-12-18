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
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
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
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.UserProfile
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import androidx.compose.foundation.layout.defaultMinSize
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdPrismLensEffect
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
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
        confettiTrigger++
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
    val orbSize by animateDpAsState(
        targetValue = if (isCollapsed) 38.dp else 44.dp,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "header_orb_size",
    )
    val verticalPad by animateDpAsState(
        targetValue = if (isCollapsed) 5.dp else 10.dp,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "header_vpad",
    )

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
            // Slide-over Side Menu trigger orb (#9)
            val menuInteraction = remember { MutableInteractionSource() }
            BoooqdGlassSurface(
                onClick = onOpenDrawer,
                shape = CircleShape,
                tone = BoooqdGlassTone.ORB,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .boooqdPressScale(menuInteraction)
                    .minimumInteractiveComponentSize()
                    .size(orbSize)
                    .testTag("header_menu_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = if (isBn) "মেনু খুলুন" else "Open menu",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (isCollapsed) 18.dp else 20.dp),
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
                    val searchInteraction = remember { MutableInteractionSource() }
                    BoooqdGlassSurface(
                        onClick = { onSetSearchOpen(true) },
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .boooqdPressScale(searchInteraction)
                            .minimumInteractiveComponentSize()
                            .size(orbSize)
                            .testTag("header_search_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.action_search),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (isCollapsed) 18.dp else 20.dp),
                            )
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
                    .background(Color.Black.copy(alpha = if (glass.isDark) 0.24f else 0.14f))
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
                shadowElevation = 24.dp,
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

                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DrawerMenuSectionLabel(if (isBn) "কনফিগার করা শর্টকাট" else "Menu Shortcuts")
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

                    shortcutsToShow.forEach { shortcutId ->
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

                    HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    DrawerMenuItem(
                        icon = Icons.Rounded.Public,
                        label = if (isBn) "ওয়েবসাইট · boooqd.com" else "Web · boooqd.com",
                        selected = false,
                        onClick = {
                            onDismiss()
                            OpenShelfConfig.openExternalWebsite(drawerContext, OpenShelfConfig.WEB_BASE_URL)
                        },
                    )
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

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubSlot by remember { mutableIntStateOf(0) }
    var scrubFloat by remember { mutableFloatStateOf(0f) }
    var isPointerDown by remember { mutableStateOf(false) }
    var pointerDownAtMs by remember { mutableStateOf(0L) }
    var tapPopActive by remember { mutableStateOf(false) }
    var tapPopToken by remember { mutableIntStateOf(0) }
    var clickBurstActive by remember { mutableStateOf(false) }
    var warpBurstToken by remember { mutableIntStateOf(0) }
    var longPressedTabIdx by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(tapPopToken) {
        if (tapPopToken > 0) {
            tapPopActive = true
            delay(110L)
            tapPopActive = false
        }
    }

    LaunchedEffect(warpBurstToken) {
        if (warpBurstToken > 0) {
            clickBurstActive = true
            delay(260L)
            clickBurstActive = false
        }
    }

    val isScrollingHidden by remember(isScrollingHiddenProvider) {
        derivedStateOf { isScrollingHiddenProvider() }
    }
    val shouldShowBar = !isScrollingHidden ||
        hubMenuOpen ||
        isScrubbing ||
        isPointerDown ||
        tapPopActive ||
        longPressedTabIdx != null

    val navVisibilityState = animateFloatAsState(
        targetValue = if (shouldShowBar) 1f else 0f,
        animationSpec = if (shouldShowBar) {
            BoooqdMotion.silkyEnterTween(210)
        } else {
            tween(durationMillis = 140, easing = BoooqdMotion.EmphasizedAccelerateEasing)
        },
        label = "bottom_nav_scroll_visibility",
    )
    val isBarMounted by remember(shouldShowBar) {
        derivedStateOf { shouldShowBar || navVisibilityState.value > 0.01f }
    }

    val visualSlot = if (isScrubbing) scrubSlot else activeMainIdx
    val tabCount = mainTabs.size.coerceAtLeast(1)
    val maxIdx = (tabCount - 1).coerceAtLeast(0)
    val maxFloatIdx = maxIdx.toFloat()
    val isLensPopped = isPointerDown || isScrubbing || tapPopActive
    val isWarpActive = isLensPopped || clickBurstActive

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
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
            val maxSlipPx = with(density) { 44.dp.toPx() }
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
                // Tab Idea #7: Long-press Shortcut Popover anchored directly above the held tab slot
                val shortcutIdx = longPressedTabIdx
                val shortcutItems = if (shortcutIdx != null && shortcutIdx in mainTabs.indices) {
                    shortcutsForTab(mainTabs[shortcutIdx].tab)
                } else {
                    emptyList()
                }
                val anchorOriginX = if (shortcutIdx != null) ((shortcutIdx + 0.5f) / tabCount.toFloat()).coerceIn(0.12f, 0.88f) else 0.5f

                Box(modifier = Modifier.fillMaxWidth()) {
                    MorphingGlassDropdown(
                        visible = shortcutIdx != null && shortcutItems.isNotEmpty(),
                        origin = TransformOrigin(anchorOriginX, 1f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 8.dp, bottom = 2.dp)
                            .widthIn(min = 210.dp, max = 260.dp),
                    ) {
                        shortcutItems.forEach { shortcut ->
                            val itemInteraction = remember { MutableInteractionSource() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .boooqdPressScale(itemInteraction)
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(interactionSource = itemInteraction, indication = null) {
                                        longPressedTabIdx = null
                                        shortcut.onClick()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = shortcut.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    // Hub Popover Menu (#16 MorphingGlassDropdown, 200ms enter / 160ms exit, origin at orb)
                    MorphingGlassDropdown(
                        visible = hubMenuOpen,
                        origin = TransformOrigin(1f, 1f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 2.dp)
                            .widthIn(min = 196.dp),
                    ) {
                        hubItems.forEach { item ->
                            val selected = when (val a = item.action) {
                                is HubDestinationAction.Section -> activeTab == OpenShelfTab.HUB && activeHubSection == a.index
                                is HubDestinationAction.Tab -> activeTab == a.tab
                            }
                            val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                            val rowInteraction = remember { MutableInteractionSource() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .boooqdPressScale(rowInteraction)
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) glass.lensBg else Color.Transparent)
                                    .clickable(interactionSource = rowInteraction, indication = null) {
                                        onHubAction(item.action)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                                    .testTag(item.tag),
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // Bottom Row: [ 5-Tab Clean Liquid-Glass Capsule + Pop-Up Optical Loupe ] + [ Detached Hub Orb (62.dp) ]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(mainTabs) {
                                val totalW = size.width.toFloat().coerceAtLeast(1f)
                                val padPx = with(density) { 4.dp.toPx() }
                                val slotPx = ((totalW - padPx * 2f) / tabCount.toFloat()).coerceAtLeast(1f)
                                val maxRel = tabCount.toFloat() - 0.01f
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val pressedChange = event.changes.firstOrNull { it.pressed }
                                        if (pressedChange != null) {
                                            val rel = ((pressedChange.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                            if (!isPointerDown) {
                                                pointerDownAtMs = System.currentTimeMillis()
                                            }
                                            isPointerDown = true
                                            scrubSlot = rel.toInt().coerceIn(0, maxIdx)
                                            scrubFloat = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                        } else if (isPointerDown) {
                                            val heldMs = System.currentTimeMillis() - pointerDownAtMs
                                            isPointerDown = false
                                            if (heldMs < 130L && !isScrubbing) {
                                                tapPopToken++
                                            }
                                            warpBurstToken++
                                        }
                                    }
                                }
                            }
                            .pointerInput(mainTabs) {
                                val totalW = size.width.toFloat().coerceAtLeast(1f)
                                val padPx = with(density) { 4.dp.toPx() }
                                val slotPx = ((totalW - padPx * 2f) / tabCount.toFloat()).coerceAtLeast(1f)
                                val maxRel = tabCount.toFloat() - 0.01f
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        longPressedTabIdx = null
                                        val rel = ((offset.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                        isScrubbing = true
                                        scrubFloat = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                        scrubSlot = rel.toInt().coerceIn(0, maxIdx)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val rel = ((change.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                        scrubFloat = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                        scrubSlot = rel.toInt().coerceIn(0, maxIdx)
                                    },
                                    onDragEnd = {
                                        val targetTab = mainTabs[scrubSlot.coerceIn(0, maxIdx)].tab
                                        isScrubbing = false
                                        warpBurstToken++
                                        onSelectMainTab(targetTab)
                                    },
                                    onDragCancel = {
                                        isScrubbing = false
                                        warpBurstToken++
                                    },
                                )
                            },
                    ) {
                        val capsuleMaxW = maxWidth
                        val slotWidth = ((capsuleMaxW - 8.dp) / tabCount.toFloat()).coerceAtLeast(1.dp)
                        val showTabLabels = slotWidth >= 46.dp

                        // Layer 1: Upgraded multi-layer liquid-glass capsule shell with caustic rim & depth sheen
                        val shellPrimaryGlow = MaterialTheme.colorScheme.primary
                        BoooqdGlassSurface(
                            shape = CircleShape,
                            tone = BoooqdGlassTone.BAR,
                            borderColor = if (glass.isDark) Color.White.copy(alpha = 0.22f) else glass.border.copy(alpha = 0.9f),
                            topHighlightColor = if (glass.isDark) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.92f),
                            prismStrength = if (isWarpActive) 0.38f else 0f,
                            prismAnimated = isWarpActive,
                            borderWidth = 1.15.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .shadow(
                                    elevation = if (glass.isDark) 18.dp else 14.dp,
                                    shape = CircleShape,
                                    clip = false,
                                    ambientColor = shellPrimaryGlow.copy(alpha = if (glass.isDark) 0.22f else 0.14f),
                                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.52f else 0.18f),
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawBehind {
                                        val r = CornerRadius(size.height / 2f, size.height / 2f)
                                        // Top specular meniscus band simulating curved optical glass
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = if (glass.isDark) {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.15f),
                                                        Color.White.copy(alpha = 0.04f),
                                                        Color.Transparent,
                                                        shellPrimaryGlow.copy(alpha = 0.05f),
                                                    )
                                                } else {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.68f),
                                                        Color.White.copy(alpha = 0.12f),
                                                        Color.Transparent,
                                                        shellPrimaryGlow.copy(alpha = 0.05f),
                                                    )
                                                },
                                            ),
                                            cornerRadius = r,
                                        )
                                        // Delicate inner hairline refraction rim
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = if (glass.isDark) {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.28f),
                                                        Color.White.copy(alpha = 0.06f),
                                                        shellPrimaryGlow.copy(alpha = 0.18f),
                                                    )
                                                } else {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.85f),
                                                        Color.Black.copy(alpha = 0.05f),
                                                        shellPrimaryGlow.copy(alpha = 0.14f),
                                                    )
                                                },
                                            ),
                                            topLeft = Offset(1.5f, 1.5f),
                                            size = Size(size.width - 3f, size.height - 3f),
                                            cornerRadius = r,
                                            style = Stroke(width = 1.dp.toPx()),
                                        )
                                    },
                            )
                        }

                        // Layer 2: Isolated Optical Liquid Glass Bubble (reads pager offset locally so swipe
                        // gestures never recompose OpenShelfApp or the icon bar)
                        CapsuleOpticalLensOverlay(
                            slotWidth = slotWidth,
                            activeMainIdx = activeMainIdx,
                            visualSlot = visualSlot,
                            maxFloatIdx = maxFloatIdx,
                            isPointerDown = isPointerDown,
                            isScrubbing = isScrubbing,
                            scrubFloat = scrubFloat,
                            isLensPopped = isLensPopped,
                            isWarpActive = isWarpActive,
                            pagerSlotFractionProvider = pagerSlotFractionProvider,
                        )

                        // Layer 3: Crisp Interactive Tab Icons + Compact Labels sitting over the lens
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .padding(4.dp)
                                .zIndex(4f),
                        ) {
                            mainTabs.forEachIndexed { idx, item ->
                                val selected = if (isScrubbing || isPointerDown) scrubSlot == idx else activeTab == item.tab
                                val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                                val targetTint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else if (glass.isDark) {
                                    Color.White.copy(alpha = 0.84f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val animatedLabelTint by animateColorAsState(
                                    targetValue = targetTint,
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                    label = "nav_label_tint_$idx",
                                )
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.12f else 0.94f,
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                                    label = "nav_icon_scale_$idx",
                                )
                                val iconLiftDp by animateDpAsState(
                                    targetValue = if (selected) (-1.5).dp else 0.5.dp,
                                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
                                    label = "nav_icon_lift_$idx",
                                )
                                val isProfileWithAvatar = item.tab == OpenShelfTab.PROFILE && !avatarUrl.isNullOrBlank()
                                val slotInteraction = remember { MutableInteractionSource() }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .boooqdPressScale(slotInteraction)
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            interactionSource = slotInteraction,
                                            indication = null,
                                            onClick = {
                                                longPressedTabIdx = null
                                                scrubSlot = idx
                                                scrubFloat = idx.toFloat().coerceIn(0f, maxFloatIdx)
                                                warpBurstToken++
                                                onSelectMainTab(item.tab)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                longPressedTabIdx = if (longPressedTabIdx == idx) null else idx
                                            },
                                        )
                                        .testTag(item.tag),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                            translationY = iconLiftDp.toPx()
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
                                                    BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
                                                } else {
                                                    BorderStroke(0.75.dp, glass.border)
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
                                                tint = animatedLabelTint,
                                                size = if (showTabLabels) 21.dp else 24.dp,
                                                lang = lang,
                                            )
                                        } else {
                                            SlickAnimatedNavIcon(
                                                selected = selected,
                                                selectedIcon = item.selectedIcon,
                                                unselectedIcon = item.unselectedIcon,
                                                contentDescription = label,
                                                tint = animatedLabelTint,
                                                size = if (showTabLabels) 21.dp else 24.dp,
                                                showActivePill = false,
                                            )
                                        }
                                    }
                                    if (showTabLabels) {
                                        Spacer(Modifier.height(1.5.dp))
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = animatedLabelTint,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Detached Right Circular Liquid-Glass Hub Orb (clean frosted glass at rest; pops only on click/open)
                    val hubLabel = when {
                        activeHubSpec != null -> if (lang == AppLang.BN) activeHubSpec.labelBn else activeHubSpec.labelEn
                        lang == AppLang.BN -> "আরও"
                        else -> "More"
                    }
                    val hubTint = if (isHubActive) {
                        MaterialTheme.colorScheme.primary
                    } else if (glass.isDark) {
                        Color.White.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val hubInteraction = remember { MutableInteractionSource() }
                    val hubPressed by hubInteraction.collectIsPressedAsState()
                    var hubBurstActive by remember { mutableStateOf(false) }
                    var hubBurstToken by remember { mutableIntStateOf(0) }
                    LaunchedEffect(hubBurstToken) {
                        if (hubBurstToken > 0) {
                            hubBurstActive = true
                            delay(240L)
                            hubBurstActive = false
                        }
                    }
                    val hubWarpActive = hubPressed || hubMenuOpen || hubBurstActive
                    val hubPopScaleState = animateFloatAsState(
                        targetValue = when {
                            hubPressed -> 1.12f
                            hubMenuOpen -> 1.06f
                            else -> 1f
                        },
                        animationSpec = BoooqdMotion.spatialSpring(),
                        label = "hub_orb_pop",
                    )
                    val hubPrismStrength by animateFloatAsState(
                        targetValue = if (hubWarpActive) 1.0f else 0f,
                        animationSpec = BoooqdMotion.effectsSpring(),
                        label = "hub_prism_strength",
                    )

                    val orbAccent = MaterialTheme.colorScheme.primary
                    BoooqdGlassSurface(
                        onClick = {
                            longPressedTabIdx = null
                            hubBurstToken++
                            onToggleHubMenu()
                        },
                        shape = CircleShape,
                        tone = if (isHubActive) BoooqdGlassTone.SHEET else BoooqdGlassTone.BAR,
                        borderColor = if (isHubActive) {
                            orbAccent.copy(alpha = 0.58f)
                        } else if (glass.isDark) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            glass.border.copy(alpha = 0.9f)
                        },
                        topHighlightColor = if (glass.isDark) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.92f),
                        borderWidth = if (hubWarpActive) 1.35.dp else 1.15.dp,
                        prismStrength = hubPrismStrength,
                        prismAnimated = hubWarpActive,
                        modifier = Modifier
                            .boooqdPressScale(hubInteraction)
                            .graphicsLayer {
                                val s = hubPopScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .size(64.dp)
                            .shadow(
                                elevation = if (glass.isDark) 18.dp else 14.dp,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = orbAccent.copy(alpha = if (isHubActive) 0.34f else 0.14f),
                                spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.52f else 0.18f),
                            )
                            .testTag("nav_tab_hub"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    // Curved specular meniscus + subtle active radial aura
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = if (glass.isDark) {
                                                listOf(
                                                    Color.White.copy(alpha = 0.18f),
                                                    Color.Transparent,
                                                    orbAccent.copy(alpha = if (isHubActive) 0.20f else 0.06f),
                                                )
                                            } else {
                                                listOf(
                                                    Color.White.copy(alpha = 0.72f),
                                                    Color.Transparent,
                                                    orbAccent.copy(alpha = if (isHubActive) 0.16f else 0.06f),
                                                )
                                            },
                                        ),
                                    )
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = if (isHubActive) {
                                                listOf(orbAccent.copy(alpha = 0.55f), Color.White.copy(alpha = 0.16f))
                                            } else if (glass.isDark) {
                                                listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.05f))
                                            },
                                        ),
                                        radius = (size.minDimension / 2f) - 1.5f,
                                        style = Stroke(width = 1.dp.toPx()),
                                    )
                                },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                            SlickAnimatedNavIcon(
                                selected = isHubActive,
                                selectedIcon = activeHubSpec?.icon ?: Icons.Filled.Apps,
                                unselectedIcon = activeHubSpec?.icon ?: Icons.Outlined.Apps,
                                contentDescription = hubLabel,
                                tint = hubTint,
                                size = 22.dp,
                                showActivePill = false,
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
}

/**
 * Smoothly pops the resting `+` upload tab icon into a continuously animated
 * YouTube-style upload icon (upward-gliding arrow inside a progress ring + tray)
 * while an upload is active, then pops smoothly back to `+` once finished.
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
    val secondaryAccent = MaterialTheme.colorScheme.tertiary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        AnimatedContent(
            targetState = isUploading,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.45f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
                ) + fadeIn(tween(durationMillis = 220, easing = FastOutSlowInEasing))).togetherWith(
                    scaleOut(
                        targetScale = 0.48f,
                        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                    ) + fadeOut(tween(durationMillis = 170, easing = FastOutSlowInEasing)),
                )
            },
            label = "bottom_nav_upload_morph",
        ) { uploading ->
            if (!uploading) {
                SlickAnimatedNavIcon(
                    selected = selected,
                    selectedIcon = selectedIcon,
                    unselectedIcon = unselectedIcon,
                    contentDescription = contentDescription,
                    tint = tint,
                    size = size,
                    showActivePill = false,
                )
            } else {
                val rawProgress = if (uploadProgressFlow != null) {
                    uploadProgressFlow.collectAsStateWithLifecycle().value
                } else {
                    0f
                }
                val smoothProgress by animateFloatAsState(
                    targetValue = rawProgress.coerceIn(0.08f, 1f),
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "nav_upload_ring_progress",
                )

                val infiniteTransition = rememberInfiniteTransition(label = "nav_upload_youtube_loop")
                val arrowBobPhase by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1100, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "nav_upload_arrow_bob",
                )
                val ringRotation by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1700, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "nav_upload_ring_spin",
                )
                val pulseScale by infiniteTransition.animateFloat(
                    initialValue = 0.96f,
                    targetValue = 1.07f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "nav_upload_pulse",
                )

                val uploadingCd = if (lang == AppLang.BN) "আপলোড হচ্ছে" else "Uploading book"
                val headPath = remember { Path() }
                val trayPath = remember { Path() }
                Canvas(
                    modifier = Modifier
                        .size(size + 3.dp)
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                        }
                        .semantics { this.contentDescription = uploadingCd }
                        .testTag("nav_tab_upload_active_icon"),
                ) {
                    val w = this.size.width
                    val h = this.size.height
                    val ringStrokePx = w * 0.095f
                    val iconStrokePx = w * 0.095f
                    val inset = ringStrokePx * 0.65f
                    val arcSize = Size(w - inset * 2f, h - inset * 2f)
                    val arcTopLeft = Offset(inset, inset)
                    val trackStroke = Stroke(width = ringStrokePx)
                    val roundRingStroke = Stroke(width = ringStrokePx, cap = StrokeCap.Round)
                    val shimmerStroke = Stroke(width = ringStrokePx * 0.85f, cap = StrokeCap.Round)
                    val arrowHeadStroke = Stroke(width = iconStrokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val trayStroke = Stroke(width = iconStrokePx * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)

                    // Soft circular track
                    drawCircle(
                        color = activeAccent.copy(alpha = 0.18f),
                        radius = arcSize.width / 2f,
                        center = Offset(w / 2f, h / 2f),
                        style = trackStroke,
                    )

                    // Live determinate progress arc
                    drawArc(
                        color = activeAccent,
                        startAngle = -90f,
                        sweepAngle = (smoothProgress * 360f).coerceIn(42f, 360f),
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = roundRingStroke,
                    )

                    // Secondary kinetic shimmer sweep so the ring visibly keeps moving
                    drawArc(
                        color = secondaryAccent.copy(alpha = 0.72f),
                        startAngle = ringRotation,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = shimmerStroke,
                    )

                    // Continuous upward-gliding YouTube-style arrow inside the ring
                    val liftWave = sin(arrowBobPhase * 2f * PI.toFloat())
                    val arrowShiftY = -w * 0.065f * liftWave - w * 0.025f
                    val cx = w * 0.5f
                    val arrowTopY = h * 0.27f + arrowShiftY
                    val arrowBottomY = h * 0.59f + arrowShiftY
                    val headHalfW = w * 0.145f
                    val headDrop = h * 0.135f

                    // Arrow stem
                    drawLine(
                        color = activeAccent,
                        start = Offset(cx, arrowBottomY),
                        end = Offset(cx, arrowTopY + iconStrokePx * 0.35f),
                        strokeWidth = iconStrokePx,
                        cap = StrokeCap.Round,
                    )

                    // Arrow head (chevron pointing upward)
                    headPath.reset()
                    headPath.moveTo(cx - headHalfW, arrowTopY + headDrop)
                    headPath.lineTo(cx, arrowTopY)
                    headPath.lineTo(cx + headHalfW, arrowTopY + headDrop)
                    drawPath(
                        path = headPath,
                        color = activeAccent,
                        style = arrowHeadStroke,
                    )

                    // YouTube-style upload tray bracket along the lower inside edge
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
                        style = trayStroke,
                    )
                }
            }
        }
    }
}

@Composable
private fun CapsuleOpticalLensOverlay(
    slotWidth: Dp,
    activeMainIdx: Int,
    visualSlot: Int,
    maxFloatIdx: Float,
    isPointerDown: Boolean,
    isScrubbing: Boolean,
    scrubFloat: Float,
    isLensPopped: Boolean,
    isWarpActive: Boolean,
    pagerSlotFractionProvider: () -> Float?,
) {
    val glass = LocalBoooqdGlass.current
    val pagerSlotFraction = pagerSlotFractionProvider()
    val effectiveFloatSlot = when {
        isPointerDown || isScrubbing -> scrubFloat
        pagerSlotFraction != null && activeMainIdx >= 0 -> pagerSlotFraction.coerceIn(0f, maxFloatIdx)
        visualSlot >= 0 -> visualSlot.toFloat()
        else -> -1f
    }
    if (effectiveFloatSlot < 0f) return

    val targetOffset = slotWidth * effectiveFloatSlot
    val directTracking = isScrubbing || (pagerSlotFraction != null && abs(pagerSlotFraction - activeMainIdx) > 0.01f)
    val lensOffsetState = animateDpAsState(
        targetValue = targetOffset,
        animationSpec = if (directTracking) tween(16) else BoooqdMotion.spatialSpring(),
        label = "capsule_lens_offset",
    )
    val motionEnergy = if (isLensPopped || directTracking) 1f else 0f
    val lensPop by animateFloatAsState(
        targetValue = if (isLensPopped) 1f else 0f,
        animationSpec = BoooqdMotion.spatialSpring(),
        label = "capsule_lens_pop",
    )
    val lensStrength by animateFloatAsState(
        targetValue = if (isLensPopped) 1.05f else 0f,
        animationSpec = BoooqdMotion.effectsSpring(),
        label = "capsule_lens_strength",
    )
    val lensStretchXState = animateFloatAsState(
        targetValue = 1f + (0.24f * lensPop) + (BoooqdMotion.KnobMovingStretchX - 1f) * motionEnergy * 0.35f,
        animationSpec = if (isScrubbing) tween(36) else BoooqdMotion.spatialSpring(),
        label = "capsule_lens_stretch_x",
    )
    val lensStretchYState = animateFloatAsState(
        targetValue = 1f + (0.28f * lensPop) - (1f - BoooqdMotion.KnobMovingSquishY) * (1f - lensPop) * motionEnergy,
        animationSpec = if (isScrubbing) tween(36) else BoooqdMotion.spatialSpring(),
        label = "capsule_lens_stretch_y",
    )

    val accent = MaterialTheme.colorScheme.primary
    val restPillBg = if (glass.isDark) accent.copy(alpha = 0.16f) else accent.copy(alpha = 0.10f)
    val poppedGlassBg = if (glass.isDark) Color(0x7A0B0D12) else Color(0x94FFFFFF)
    val lensFillColor = lerp(restPillBg, poppedGlassBg, lensPop.coerceIn(0f, 1f))
    val safeLensPop = lensPop.coerceAtLeast(0f)
    val safeLensStrength = lensStrength.coerceAtLeast(0f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(4.dp)
            .zIndex(2f),
    ) {
        Surface(
            shape = CircleShape,
            color = lensFillColor,
            shadowElevation = (16f * safeLensPop + 2f).dp,
            modifier = Modifier
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = lensOffsetState.value.toPx()
                    scaleX = lensStretchXState.value.coerceAtLeast(0.5f)
                    scaleY = lensStretchYState.value.coerceAtLeast(0.5f)
                }
                .drawBehind {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    // Liquid-glass inner meniscus sheen visible both at rest and when stretched
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (glass.isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.22f + 0.16f * safeLensPop),
                                    Color.Transparent,
                                    accent.copy(alpha = 0.22f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.80f),
                                    Color.White.copy(alpha = 0.12f),
                                    accent.copy(alpha = 0.14f),
                                )
                            },
                        ),
                        cornerRadius = corner,
                    )
                    // Crisp dual-stop Fresnel rim border around the active glass bubble
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (glass.isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    accent.copy(alpha = 0.34f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.95f),
                                    accent.copy(alpha = 0.28f),
                                )
                            },
                        ),
                        topLeft = Offset(0.75f, 0.75f),
                        size = Size(size.width - 1.5f, size.height - 1.5f),
                        cornerRadius = corner,
                        style = Stroke(width = (1.0f + 0.45f * safeLensPop).dp.toPx()),
                    )
                    // Subtle optical bottom highlight dot centered beneath the active tab
                    drawRoundRect(
                        color = accent.copy(alpha = 0.72f),
                        topLeft = Offset((size.width - 18.dp.toPx()) / 2f, size.height - 5.dp.toPx()),
                        size = Size(18.dp.toPx(), 2.5.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
                .boooqdPrismLensEffect(
                    cornerRadiusDp = 34f,
                    animated = isWarpActive,
                    prismStrength = safeLensStrength,
                    borderWidthDp = 1.45f * safeLensPop,
                ),
        ) {}
    }
}

