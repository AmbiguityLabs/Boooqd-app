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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.input.pointer.PointerEventType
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onOpenRequests != null) {
                            val reqInteraction = remember { MutableInteractionSource() }
                            BoooqdGlassSurface(
                                onClick = onOpenRequests,
                                shape = CircleShape,
                                tone = BoooqdGlassTone.ORB,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .boooqdPressScale(reqInteraction)
                                    .minimumInteractiveComponentSize()
                                    .size(orbSize)
                                    .testTag("header_requests_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = if (isBn) "বইয়ের অনুরোধ" else "Requests",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(if (isCollapsed) 18.dp else 20.dp),
                                    )
                                }
                            }
                        }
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
    var scrubSlot by remember { mutableIntStateOf(activeMainIdx.coerceAtLeast(0)) }
    var isPointerDown by remember { mutableStateOf(false) }
    var longPressedTabIdx by remember { mutableStateOf<Int?>(null) }

    val physics = remember {
        CapsuleHoverPhysicsState(initialSlot = activeMainIdx.coerceAtLeast(0).toFloat())
    }

    val isScrollingHidden by remember(isScrollingHiddenProvider) {
        derivedStateOf { isScrollingHiddenProvider() }
    }
    val shouldShowBar = !isScrollingHidden ||
        hubMenuOpen ||
        isScrubbing ||
        isPointerDown ||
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

    val currentActiveMainIdx by rememberUpdatedState(activeMainIdx)
    val currentPagerProvider by rememberUpdatedState(pagerSlotFractionProvider)
    val tabCount = mainTabs.size.coerceAtLeast(1)
    val maxIdx = (tabCount - 1).coerceAtLeast(0)
    val maxFloatIdx = maxIdx.toFloat()
    val isLensPopped = isPointerDown || isScrubbing

    // Sync target slot when active tab changes outside gestures (tap, back press, etc.)
    LaunchedEffect(activeMainIdx, isPointerDown, isScrubbing) {
        if (!isPointerDown && !isScrubbing) {
            if (activeMainIdx >= 0) {
                val target = activeMainIdx.toFloat().coerceIn(0f, maxFloatIdx)
                if (!physics.wasPillVisible) {
                    physics.visualSlot = target
                    physics.velocitySlotsPerSec = 0f
                }
                physics.targetSlot = target
                physics.wasPillVisible = true
                physics.bump()
            } else {
                physics.wasPillVisible = false
                physics.bump()
            }
        }
    }

    // Also wake the physics loop whenever press/scrub/hover flags toggle
    LaunchedEffect(isLensPopped, isScrubbing, physics.isHovering) {
        physics.isPopped = isLensPopped
        physics.isScrubbing = isScrubbing
        physics.bump()
    }

    // Single frame-synced physics loop: runs ONLY while moving/settling, 0% CPU at rest
    LaunchedEffect(physics, maxFloatIdx) {
        var lastNanos = 0L
        while (true) {
            val frameToken = physics.wakeToken
            var active = true
            lastNanos = 0L
            while (active) {
                withFrameNanos { frameNanos ->
                    val rawDt = if (lastNanos == 0L) 1f / 60f else (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    val dt = rawDt.coerceIn(0.001f, 0.032f)

                    // 1. Check live pager swipe fraction without forcing parent recomposition
                    val liveActiveIdx = currentActiveMainIdx
                    val pagerFrac = currentPagerProvider()?.coerceIn(0f, maxFloatIdx)
                    val pagerDragging = !physics.isScrubbing &&
                        !physics.isPopped &&
                        pagerFrac != null &&
                        liveActiveIdx >= 0 &&
                        abs(pagerFrac - physics.targetSlot) > 0.002f

                    val prevSlot = physics.visualSlot
                    if (pagerDragging && pagerFrac != null) {
                        val nextSlot = pagerFrac
                        physics.velocitySlotsPerSec = ((nextSlot - prevSlot) / dt).coerceIn(-14f, 14f)
                        physics.visualSlot = nextSlot
                        physics.targetSlot = nextSlot
                    } else {
                        // Bouncy liquid-glass spring (slight elastic overshoot so bubble visibly pops)
                        val omega = if (physics.isScrubbing) 28f else 17.5f
                        val zeta = if (physics.isScrubbing) 0.88f else 0.66f
                        var x = physics.visualSlot
                        var v = physics.velocitySlotsPerSec
                        val target = physics.targetSlot.coerceIn(0f, maxFloatIdx)
                        val subDt = dt * 0.5f
                        repeat(2) {
                            val accel = -omega * omega * (x - target) - 2f * zeta * omega * v
                            v += accel * subDt
                            x += v * subDt
                        }
                        if (abs(target - x) < 0.0008f && abs(v) < 0.004f) {
                            physics.visualSlot = target
                            physics.velocitySlotsPerSec = 0f
                        } else {
                            physics.visualSlot = x
                            physics.velocitySlotsPerSec = v.coerceIn(-18f, 18f)
                        }
                    }

                    // 2. Smooth press/scrub pop progress
                    val popTarget = if (physics.isPopped) 1f else 0f
                    val popRate = if (popTarget > physics.popProgress) 26f else 15f
                    val popStep = 1f - exp(-popRate * dt)
                    physics.popProgress = if (abs(popTarget - physics.popProgress) < 0.002f) {
                        popTarget
                    } else {
                        physics.popProgress + (popTarget - physics.popProgress) * popStep
                    }

                    // 3. Smooth pill visibility alpha (handles switching to/from Hub orb)
                    val alphaTarget = if (liveActiveIdx >= 0 || physics.isPopped || physics.isScrubbing) 1f else 0f
                    val alphaStep = 1f - exp(-18f * dt)
                    physics.pillAlpha = if (abs(alphaTarget - physics.pillAlpha) < 0.003f) {
                        alphaTarget
                    } else {
                        physics.pillAlpha + (alphaTarget - physics.pillAlpha) * alphaStep
                    }

                    // 4. Smooth desktop/trackpad hover spotlight
                    val hoverTargetAlpha = if (physics.isHovering && !physics.isPopped) 1f else 0f
                    val hoverAlphaRate = if (hoverTargetAlpha > physics.hoverAlpha) 18f else 12f
                    val hoverAlphaStep = 1f - exp(-hoverAlphaRate * dt)
                    physics.hoverAlpha = if (abs(hoverTargetAlpha - physics.hoverAlpha) < 0.003f) {
                        hoverTargetAlpha
                    } else {
                        physics.hoverAlpha + (hoverTargetAlpha - physics.hoverAlpha) * hoverAlphaStep
                    }
                    val hoverGlideStep = 1f - exp(-22f * dt)
                    val hoverDelta = physics.hoverTargetSlot - physics.hoverVisualSlot
                    physics.hoverVisualSlot = if (abs(hoverDelta) < 0.001f) {
                        physics.hoverTargetSlot
                    } else {
                        physics.hoverVisualSlot + hoverDelta * hoverGlideStep
                    }

                    val moving = abs(physics.targetSlot - physics.visualSlot) >= 0.0008f ||
                        abs(physics.velocitySlotsPerSec) >= 0.004f ||
                        abs(popTarget - physics.popProgress) >= 0.002f ||
                        abs(alphaTarget - physics.pillAlpha) >= 0.003f ||
                        abs(hoverTargetAlpha - physics.hoverAlpha) >= 0.003f ||
                        abs(physics.hoverTargetSlot - physics.hoverVisualSlot) >= 0.001f ||
                        pagerDragging
                    active = moving || physics.isPopped || physics.isScrubbing || physics.isHovering
                }
            }
            // Zero-CPU idle wait until the next wake signal or live pager swipe
            snapshotFlow {
                val pf = currentPagerProvider()
                val pagerMoved = !physics.isScrubbing &&
                    !physics.isPopped &&
                    pf != null &&
                    currentActiveMainIdx >= 0 &&
                    abs(pf.coerceIn(0f, maxFloatIdx) - physics.targetSlot) > 0.002f
                pagerMoved || physics.wakeToken != frameToken
            }.first { it }
        }
    }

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
                                val maxRel = tabCount.toFloat() - 0.001f
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val firstChange = event.changes.firstOrNull()
                                        when (event.type) {
                                            PointerEventType.Enter, PointerEventType.Move -> {
                                                val pressed = event.changes.firstOrNull { it.pressed }
                                                if (pressed != null) {
                                                    val rel = ((pressed.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                                    val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                                    if (!isPointerDown) {
                                                        isPointerDown = true
                                                        physics.isPopped = true
                                                        scrubSlot = nearestIdx
                                                        if (!physics.wasPillVisible) {
                                                            physics.visualSlot = nearestIdx.toFloat()
                                                            physics.wasPillVisible = true
                                                        }
                                                        physics.targetSlot = nearestIdx.toFloat()
                                                        physics.bump()
                                                    } else if (isScrubbing) {
                                                        if (nearestIdx != scrubSlot) {
                                                            scrubSlot = nearestIdx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        physics.targetSlot = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                                        physics.bump()
                                                    }
                                                } else if (firstChange != null) {
                                                    val rel = ((firstChange.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                                    val hoverTarget = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                                    if (!physics.isHovering) {
                                                        physics.hoverVisualSlot = hoverTarget
                                                        physics.isHovering = true
                                                    }
                                                    physics.hoverTargetSlot = hoverTarget
                                                    physics.bump()
                                                }
                                            }
                                            PointerEventType.Exit -> {
                                                if (physics.isHovering) {
                                                    physics.isHovering = false
                                                    physics.bump()
                                                }
                                            }
                                            PointerEventType.Press -> {
                                                val pressed = event.changes.firstOrNull { it.pressed }
                                                if (pressed != null) {
                                                    val rel = ((pressed.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                                    val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                                    isPointerDown = true
                                                    physics.isPopped = true
                                                    scrubSlot = nearestIdx
                                                    if (!physics.wasPillVisible) {
                                                        physics.visualSlot = nearestIdx.toFloat()
                                                        physics.wasPillVisible = true
                                                    }
                                                    // Anchor cleanly to the tapped slot center (never jump off-center)
                                                    physics.targetSlot = nearestIdx.toFloat()
                                                    physics.bump()
                                                }
                                            }
                                            PointerEventType.Release -> {
                                                if (isPointerDown) {
                                                    isPointerDown = false
                                                    physics.isPopped = false
                                                    physics.targetSlot = scrubSlot.toFloat().coerceIn(0f, maxFloatIdx)
                                                    physics.bump()
                                                }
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
                                        physics.isScrubbing = true
                                        physics.isPopped = true
                                        scrubSlot = nearestIdx
                                        if (!physics.wasPillVisible) {
                                            physics.visualSlot = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                            physics.wasPillVisible = true
                                        }
                                        physics.targetSlot = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                        physics.bump()
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val rel = ((change.position.x - padPx) / slotPx).coerceIn(0f, maxRel)
                                        val nearestIdx = rel.toInt().coerceIn(0, maxIdx)
                                        if (nearestIdx != scrubSlot) {
                                            scrubSlot = nearestIdx
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        physics.targetSlot = (rel - 0.5f).coerceIn(0f, maxFloatIdx)
                                        physics.bump()
                                    },
                                    onDragEnd = {
                                        val finalSlot = scrubSlot.coerceIn(0, maxIdx)
                                        val targetTab = mainTabs[finalSlot].tab
                                        isScrubbing = false
                                        isPointerDown = false
                                        physics.isScrubbing = false
                                        physics.isPopped = false
                                        physics.targetSlot = finalSlot.toFloat()
                                        physics.bump()
                                        onSelectMainTab(targetTab)
                                    },
                                    onDragCancel = {
                                        isScrubbing = false
                                        isPointerDown = false
                                        physics.isScrubbing = false
                                        physics.isPopped = false
                                        physics.targetSlot = currentActiveMainIdx.coerceIn(0, maxIdx).toFloat()
                                        physics.bump()
                                    },
                                )
                            },
                    ) {
                        val capsuleMaxW = maxWidth
                        val slotWidth = ((capsuleMaxW - 8.dp) / tabCount.toFloat()).coerceAtLeast(1.dp)
                        val showTabLabels = slotWidth >= 46.dp

                        // Layer 1: True 2D Liquid Glass floating capsule shell with crisp chrome double-bevel rim
                        BoooqdGlassSurface(
                            shape = CircleShape,
                            tone = BoooqdGlassTone.BAR,
                            borderColor = Color.Transparent,
                            topHighlightColor = Color.Transparent,
                            prismStrength = 0f,
                            prismAnimated = false,
                            borderWidth = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .shadow(
                                    elevation = 14.dp,
                                    shape = CircleShape,
                                    clip = false,
                                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.22f),
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawBehind {
                                        val corner = CornerRadius(size.height / 2f, size.height / 2f)
                                        // Deep frosted translucent tint
                                        drawRoundRect(
                                            color = if (glass.isDark) Color(0xCC0A0C11) else Color(0xD8FFFFFF),
                                            cornerRadius = corner,
                                        )
                                        // Top inner meniscus sheen
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = if (glass.isDark) {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.16f),
                                                        Color.Transparent,
                                                        Color.White.copy(alpha = 0.06f),
                                                    )
                                                } else {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.65f),
                                                        Color.Transparent,
                                                        Color.White.copy(alpha = 0.25f),
                                                    )
                                                },
                                            ),
                                            cornerRadius = corner,
                                        )
                                        // Crisp chrome outer glass rim
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = if (glass.isDark) {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.55f),
                                                        Color.White.copy(alpha = 0.16f),
                                                        Color.White.copy(alpha = 0.42f),
                                                    )
                                                } else {
                                                    listOf(
                                                        Color.White.copy(alpha = 0.95f),
                                                        Color(0xFFB8C2D4).copy(alpha = 0.55f),
                                                        Color.White.copy(alpha = 0.85f),
                                                    )
                                                },
                                            ),
                                            topLeft = Offset(0.5f, 0.5f),
                                            size = Size(size.width - 1f, size.height - 1f),
                                            cornerRadius = corner,
                                            style = Stroke(width = 1.15.dp.toPx()),
                                        )
                                        // Outer hairline definition stroke on light backgrounds
                                        if (!glass.isDark) {
                                            drawRoundRect(
                                                color = Color(0x2E09090B),
                                                cornerRadius = corner,
                                                style = Stroke(width = 0.65.dp.toPx()),
                                            )
                                        }
                                    },
                            )
                        }

                        // Layer 2: Zero-recomposition frame-synced Optical Pill + Hover Spotlight
                        CapsuleOpticalLensOverlay(
                            slotWidth = slotWidth,
                            physics = physics,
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
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                    label = "nav_label_tint_$idx",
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
                                                physics.targetSlot = idx.toFloat().coerceIn(0f, maxFloatIdx)
                                                physics.bump()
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
                                            // Continuous proximity breathing tied directly to the gliding pill (zero recomposition)
                                            val proximity = (1f - abs(physics.visualSlot - idx.toFloat())).coerceIn(0f, 1f)
                                            val pillWeight = proximity * physics.pillAlpha
                                            val s = 0.97f + 0.10f * pillWeight
                                            scaleX = s
                                            scaleY = s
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
                    val hubOpenScaleState = animateFloatAsState(
                        targetValue = if (hubMenuOpen) 1.03f else 1f,
                        animationSpec = BoooqdMotion.spatialSpring(),
                        label = "hub_orb_open_scale",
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
                        borderColor = Color.Transparent,
                        topHighlightColor = Color.Transparent,
                        borderWidth = 0.dp,
                        prismStrength = 0f,
                        prismAnimated = false,
                        modifier = Modifier
                            .boooqdPressScale(hubInteraction)
                            .graphicsLayer {
                                val s = hubOpenScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .size(64.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                clip = false,
                                spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.22f),
                            )
                            .testTag("nav_tab_hub"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    val r = size.minDimension / 2f
                                    drawCircle(
                                        color = if (glass.isDark) Color(0xCC0A0C11) else Color(0xD8FFFFFF),
                                        radius = r,
                                    )
                                    // Glossy top & bottom crescent reflections matching capsule
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = if (glass.isDark) {
                                                listOf(Color.White.copy(alpha = 0.20f), Color.Transparent, Color.White.copy(alpha = 0.08f))
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.72f), Color.Transparent, Color.White.copy(alpha = 0.28f))
                                            },
                                        ),
                                        radius = r,
                                    )
                                    // Top caustic pill highlight
                                    drawArc(
                                        color = Color.White.copy(alpha = if (glass.isDark) 0.38f else 0.85f),
                                        startAngle = 225f,
                                        sweepAngle = 90f,
                                        useCenter = false,
                                        topLeft = Offset(size.width * 0.14f, size.height * 0.10f),
                                        size = Size(size.width * 0.72f, size.height * 0.34f),
                                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                                    )
                                    // Chrome rim border
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = if (isHubActive) {
                                                listOf(Color.White.copy(alpha = 0.85f), orbAccent.copy(alpha = 0.65f), Color.White.copy(alpha = 0.70f))
                                            } else if (glass.isDark) {
                                                listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.48f))
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.96f), Color(0xFFB8C2D4).copy(alpha = 0.62f), Color.White.copy(alpha = 0.86f))
                                            },
                                        ),
                                        radius = r - 0.6.dp.toPx(),
                                        style = Stroke(width = 1.2.dp.toPx()),
                                    )
                                    if (!glass.isDark) {
                                        drawCircle(
                                            color = Color(0x2E09090B),
                                            radius = r - 0.2.dp.toPx(),
                                            style = Stroke(width = 0.65.dp.toPx()),
                                        )
                                    }
                                },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                            SlickAnimatedNavIcon(
                                selected = isHubActive,
                                selectedIcon = activeHubSpec?.icon ?: BoooqdModernIcons.BentoFilled,
                                unselectedIcon = activeHubSpec?.icon ?: BoooqdModernIcons.BentoOutline,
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

@Stable
private class CapsuleHoverPhysicsState(initialSlot: Float) {
    var targetSlot by mutableFloatStateOf(initialSlot)
    var visualSlot by mutableFloatStateOf(initialSlot)
    var velocitySlotsPerSec by mutableFloatStateOf(0f)
    var popProgress by mutableFloatStateOf(0f)
    var pillAlpha by mutableFloatStateOf(1f)
    var isHovering by mutableStateOf(false)
    var hoverTargetSlot by mutableFloatStateOf(initialSlot)
    var hoverVisualSlot by mutableFloatStateOf(initialSlot)
    var hoverAlpha by mutableFloatStateOf(0f)
    var isPopped by mutableStateOf(false)
    var isScrubbing by mutableStateOf(false)
    var wasPillVisible by mutableStateOf(true)
    var wakeToken by mutableIntStateOf(0)
        private set

    fun bump() {
        wakeToken++
    }
}

@Composable
private fun CapsuleOpticalLensOverlay(
    slotWidth: Dp,
    physics: CapsuleHoverPhysicsState,
) {
    val glass = LocalBoooqdGlass.current
    val accent = MaterialTheme.colorScheme.primary
    val hoverSpotlightBg = if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val shadowSpot = Color.Black.copy(alpha = if (glass.isDark) 0.65f else 0.28f)

    // Subtle 2D animated sketch liquid sheen drifting smoothly across the glass droplet
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_glass_loupe_shimmer")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "liquid_glass_phase",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(4.dp)
            .zIndex(3f),
    ) {
        // Subtle hover spotlight pill
        Box(
            modifier = Modifier
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    val slotPx = slotWidth.toPx()
                    translationX = physics.hoverVisualSlot * slotPx
                    alpha = physics.hoverAlpha
                }
                .drawBehind {
                    drawRoundRect(
                        color = hoverSpotlightBg,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                },
        )

        // 2D Animated Liquid Glass Pop-Up Droplet Loupe (visibly pops taller & wider than the capsule bar!)
        Box(
            modifier = Modifier
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    val slotPx = slotWidth.toPx()
                    val pop = physics.popProgress.coerceIn(0f, 1f)
                    val speed = abs(physics.velocitySlotsPerSec)
                    val stretch = (speed * 0.022f).coerceIn(0f, 0.20f)
                    val breathe = sin(shimmerPhase * 2f * PI.toFloat()) * 0.015f
                    translationX = physics.visualSlot * slotPx
                    // Always popped taller above/below capsule just like the reference liquid-glass screenshot
                    scaleX = 1.12f + (0.14f * pop) + stretch + breathe
                    scaleY = 1.22f + (0.14f * pop) - (stretch * 0.32f) - (breathe * 0.5f)
                    alpha = physics.pillAlpha.coerceIn(0f, 1f)
                    shadowElevation = (12f + 8f * pop).dp.toPx()
                    shape = CircleShape
                    clip = false
                    spotShadowColor = shadowSpot
                }
                .drawBehind {
                    val pop = physics.popProgress.coerceIn(0f, 1f)
                    val w = size.width
                    val h = size.height
                    val corner = CornerRadius(h / 2f, h / 2f)
                    val waveX = sin(shimmerPhase * 2f * PI.toFloat()) * (w * 0.08f)

                    // 1. Crystal-clear optical convex body fill
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (glass.isDark) {
                                listOf(
                                    Color(0x5A1C212D),
                                    Color(0x33080A0F),
                                    Color(0x4E1B202C),
                                )
                            } else {
                                listOf(
                                    Color(0xDDF4F8FF),
                                    Color(0xA6FFFFFF),
                                    Color(0xD8EEF4FC),
                                )
                            },
                        ),
                        cornerRadius = corner,
                    )

                    // 2. Subtle inner caustic glow tinted softly with primary accent when moving/pressed
                    if (pop > 0.02f || !glass.isDark) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = (if (glass.isDark) 0.14f else 0.10f) + pop * 0.08f),
                                    Color.Transparent,
                                ),
                                center = Offset(w * 0.5f + waveX, h * 0.5f),
                                radius = w * 0.62f,
                            ),
                            center = Offset(w * 0.5f + waveX, h * 0.5f),
                            radius = w * 0.62f,
                        )
                    }

                    // 3. Dark inner depth shadow rim (gives real glass thickness like the screenshot!)
                    drawRoundRect(
                        color = if (glass.isDark) Color.Black.copy(alpha = 0.45f) else Color(0x1809090B),
                        topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                        size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
                        cornerRadius = CornerRadius(h / 2f, h / 2f),
                        style = Stroke(width = 2.6.dp.toPx()),
                    )

                    // 4. Iconic top glossy meniscus pill-arc reflection (exact liquid-glass pop-up highlight)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (glass.isDark) 0.72f else 0.96f),
                                Color.White.copy(alpha = if (glass.isDark) 0.32f else 0.55f),
                                Color.Transparent,
                            ),
                            startX = w * 0.12f + waveX,
                            endX = w * 0.88f + waveX,
                        ),
                        topLeft = Offset(w * 0.18f, 3.2.dp.toPx()),
                        size = Size(w * 0.64f, 6.5.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )

                    // 5. Iconic bottom inverted caustic crescent highlight
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (glass.isDark) 0.56f else 0.86f),
                                Color.Transparent,
                            ),
                            startX = w * 0.16f - waveX * 0.6f,
                            endX = w * 0.84f - waveX * 0.6f,
                        ),
                        topLeft = Offset(w * 0.22f, h - 9.4.dp.toPx()),
                        size = Size(w * 0.56f, 5.8.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx()),
                    )

                    // 6. Outer razor-sharp chrome silver rim (gives unmistakable 2D animated sketch liquid-glass edge)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (glass.isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    Color(0xFFB5C7E0).copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.84f),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 1f),
                                    Color(0xFF94A3B8).copy(alpha = 0.58f),
                                    Color.White.copy(alpha = 0.96f),
                                )
                            },
                        ),
                        topLeft = Offset(0.5f, 0.5f),
                        size = Size(w - 1f, h - 1f),
                        cornerRadius = corner,
                        style = Stroke(width = (1.45f + 0.4f * pop).dp.toPx()),
                    )

                    // Outer dark sketch outline on light background so bubble pops crisply against white
                    if (!glass.isDark) {
                        drawRoundRect(
                            color = Color(0x3609090B),
                            cornerRadius = corner,
                            style = Stroke(width = 0.75.dp.toPx()),
                        )
                    }
                },
        )
    }
}

