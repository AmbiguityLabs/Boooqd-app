@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)

package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.UserProfile
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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

    fun reportScroll(tab: OpenShelfTab, title: String, fraction: Float) {
        if (activeTab == tab || collapseFraction == 0f) {
            activeTab = tab
            collapsedTitle = title
            collapseFraction = fraction.coerceIn(0f, 1f)
        }
    }

    fun onTabChanged(tab: OpenShelfTab, title: String) {
        activeTab = tab
        collapsedTitle = title
        collapseFraction = 0f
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
 * Motion #20: Shared layoutId helper that gracefully no-ops when outside AnimatedContent/Visibility.
 */
fun Modifier.boooqdSharedElement(key: String): Modifier = composed {
    val shared = LocalBoooqdSharedTransitionScope.current
    val vis = LocalBoooqdAnimatedVisibilityScope.current
    if (shared != null && vis != null) {
        with(shared) {
            this@composed.sharedElement(
                state = rememberSharedContentState(key = key),
                animatedVisibilityScope = vis,
            )
        }
    } else {
        this
    }
}

fun Modifier.boooqdSharedBounds(key: String): Modifier = composed {
    val shared = LocalBoooqdSharedTransitionScope.current
    val vis = LocalBoooqdAnimatedVisibilityScope.current
    if (shared != null && vis != null) {
        with(shared) {
            this@composed.sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = vis,
            )
        }
    } else {
        this
    }
}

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
        val currentOffset = dragOffset.value
        val progress = (abs(currentOffset) / with(density) { 140.dp.toPx() }).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = currentOffset * 0.45f
                    scaleX = 1f - progress * 0.03f
                    scaleY = 1f - progress * 0.03f
                },
        ) {
            content()
        }

        if (abs(currentOffset) > 4f || isHeld) {
            val alignment = if (activeEdgeSign >= 0f) Alignment.CenterStart else Alignment.CenterEnd
            val pillOffset = if (activeEdgeSign >= 0f) (-18 + progress * 26).dp else (18 - progress * 26).dp
            BoooqdGlassSurface(
                shape = CircleShape,
                tone = BoooqdGlassTone.ORB,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(alignment)
                    .offset(x = pillOffset)
                    .size(44.dp)
                    .alpha(progress.coerceIn(0.2f, 1f))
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
    collapseFraction: Float,
    sectionTitle: String?,
    isSearchOpen: Boolean,
    searchQuery: String,
    searchResults: List<Book>,
    isSearching: Boolean,
    onOpenDrawer: () -> Unit,
    onBrandClick: () -> Unit,
    onSetSearchOpen: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSelectSearchBook: (Book) -> Unit,
    onQuickReadBook: (Book) -> Unit,
) {
    val isBn = lang == AppLang.BN
    val fraction = collapseFraction.coerceIn(0f, 1f)
    val orbSize by animateDpAsState(
        targetValue = if (fraction > 0.5f) 36.dp else 44.dp,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "header_orb_size",
    )
    val verticalPad by animateDpAsState(
        targetValue = if (fraction > 0.5f) 5.dp else 10.dp,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "header_vpad",
    )

    val displayTitle = if (fraction > 0.48f && !sectionTitle.isNullOrBlank()) {
        sectionTitle
    } else {
        stringResource(R.string.app_name)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = verticalPad),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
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
                        .size(orbSize)
                        .minimumInteractiveComponentSize()
                        .testTag("header_menu_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = if (isBn) "মেনু খুলুন" else "Open menu",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(if (fraction > 0.5f) 18.dp else 20.dp),
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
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
                                modifier = Modifier.size(if (fraction > 0.5f) 19.dp else 23.dp),
                                contentDescriptionText = stringResource(R.string.cd_brand_logo),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    SwappingStateText(
                        text = displayTitle,
                        style = if (fraction > 0.5f) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (isWide && isSearchOpen) {
                BoooqdGlassSurface(
                    shape = CircleShape,
                    tone = BoooqdGlassTone.BAR,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .width(390.dp)
                        .height(46.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                    ) {
                        DissolvingSearchInput(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = if (isBn) "বই বা লেখক খুঁজুন..." else "Search books, authors...",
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
                            onSubmit = { onSearchSubmit(searchQuery.trim()) },
                            testTagName = "spotlight_search_input",
                            modifier = Modifier.weight(1f),
                        )
                        BoooqdGlassSurface(
                            onClick = { onSetSearchOpen(false) },
                            shape = CircleShape,
                            tone = BoooqdGlassTone.ORB,
                            modifier = Modifier
                                .size(34.dp)
                                .minimumInteractiveComponentSize()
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
            } else {
                val searchInteraction = remember { MutableInteractionSource() }
                BoooqdGlassSurface(
                    onClick = { onSetSearchOpen(!isSearchOpen) },
                    shape = CircleShape,
                    tone = if (isSearchOpen) BoooqdGlassTone.SHEET else BoooqdGlassTone.ORB,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .boooqdPressScale(searchInteraction)
                        .size(orbSize)
                        .minimumInteractiveComponentSize()
                        .testTag("header_search_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BoooqdIconSwap(
                            icon = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = if (isSearchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            size = if (fraction > 0.5f) 18.dp else 20.dp,
                        )
                    }
                }
            }
        }

        if (isWide && isSearchOpen && searchQuery.trim().isNotEmpty()) {
            ThumbSearchResultsCard(
                query = searchQuery,
                results = searchResults,
                isSearching = isSearching,
                lang = lang,
                onSelectBook = onSelectSearchBook,
                onQuickRead = onQuickReadBook,
                onViewAll = { onSearchSubmit(searchQuery.trim()) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 62.dp, end = 16.dp)
                    .width(420.dp)
                    .zIndex(50f),
            )
        }
    }
}

/**
 * Tab Idea #2: Search by your thumb — Lower-third Search Bar docked right above the bottom nav pill,
 * featuring `#11 Input clear with dissolve` and floating live results above it.
 */
@Composable
fun ThumbDockedSearchPanel(
    isOpen: Boolean,
    collapseFraction: Float,
    query: String,
    results: List<Book>,
    isSearching: Boolean,
    lang: AppLang,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val compactHeight by animateDpAsState(
        targetValue = if (collapseFraction > 0.55f) 38.dp else 44.dp,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "thumb_pill_height",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        // Floating search results panel appearing smoothly above the thumb search bar
        AnimatedVisibility(
            visible = isOpen && query.trim().isNotEmpty(),
            enter = BoooqdMotion.dropdownEnter(TransformOrigin(0.5f, 1f)),
            exit = BoooqdMotion.dropdownExit(TransformOrigin(0.5f, 1f)),
        ) {
            ThumbSearchResultsCard(
                query = query,
                results = results,
                isSearching = isSearching,
                lang = lang,
                onSelectBook = onSelectBook,
                onQuickRead = onQuickRead,
                onViewAll = { onSubmit(query.trim()) },
            )
        }

        if (isOpen) {
            BoooqdGlassSurface(
                shape = CircleShape,
                tone = BoooqdGlassTone.SHEET,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                ) {
                    DissolvingSearchInput(
                        query = query,
                        onQueryChange = onQueryChange,
                        placeholder = if (isBn) "হাতের নাগালে বই খুঁজুন..." else "Search books, authors...",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 8.dp, end = 6.dp)
                                    .size(19.dp),
                            )
                        },
                        onSubmit = { onSubmit(query.trim()) },
                        testTagName = "spotlight_search_input",
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = { onSubmit(query.trim()) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = if (isBn) "খুঁজুন" else "Search",
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    BoooqdGlassSurface(
                        onClick = onCloseSearch,
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("spotlight_close_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
        } else {
            val pillInteraction = remember { MutableInteractionSource() }
            BoooqdGlassSurface(
                onClick = onOpenSearch,
                shape = CircleShape,
                tone = BoooqdGlassTone.BAR,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .boooqdPressScale(pillInteraction)
                    .fillMaxWidth()
                    .height(compactHeight)
                    .testTag("bottom_thumb_search_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (isBn) "বই, লেখক বা বিভাগ খুঁজুন..." else "Search books, authors...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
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
                        Text(
                            text = if (isBn) "\"$query\"-এর জন্য কোনো বই পাওয়া যায়নি" else "No matching books found for \"$query\"",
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
                                            .size(38.dp)
                                            .minimumInteractiveComponentSize(),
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
 * Tab Idea #9: Slide-over Side Menu — Liquid-glass navigation drawer sliding smoothly from the left edge.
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
    onDismiss: () -> Unit,
    onSelectTab: (OpenShelfTab) -> Unit,
    onSelectHubSection: (Int) -> Unit,
    onOpenThumbSearch: () -> Unit,
    onOpenMood: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val isBn = lang == AppLang.BN
    val uriHandler = LocalUriHandler.current

    Box(modifier = Modifier.fillMaxSize().zIndex(70f)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(BoooqdMotion.entranceTween(220)),
            exit = fadeOut(BoooqdMotion.exitTween(220)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.25f))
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
                animationSpec = BoooqdMotion.entranceTween(240),
            ) + fadeIn(BoooqdMotion.entranceTween(200)),
            exit = slideOutHorizontally(
                targetOffsetX = { -it },
                animationSpec = BoooqdMotion.exitTween(240),
            ) + fadeOut(BoooqdMotion.exitTween(200)),
        ) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                tone = BoooqdGlassTone.SHEET,
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 272.dp, max = 312.dp)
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
                                        SubcomposeAsyncImage(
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
                    DrawerMenuSectionLabel(if (isBn) "নেভিগেশন" else "Browse & Navigate")
                    DrawerMenuItem(
                        icon = Icons.Rounded.Home,
                        label = if (isBn) "হোম" else "Home",
                        selected = activeTab == OpenShelfTab.HOME,
                        onClick = { onDismiss(); onSelectTab(OpenShelfTab.HOME) },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Explore,
                        label = if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog",
                        selected = activeTab == OpenShelfTab.BROWSE,
                        onClick = { onDismiss(); onSelectTab(OpenShelfTab.BROWSE) },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Search,
                        label = if (isBn) "দ্রুত থাম্ব অনুসন্ধান" else "Quick Thumb Search",
                        selected = false,
                        onClick = { onDismiss(); onOpenThumbSearch() },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Bookmarks,
                        label = if (isBn) "আমার লাইব্রেরি" else "Library",
                        selected = activeTab == OpenShelfTab.LIBRARY,
                        onClick = { onDismiss(); onSelectTab(OpenShelfTab.LIBRARY) },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.CloudUpload,
                        label = if (isBn) "বই আপলোড করুন" else "Upload Book",
                        selected = activeTab == OpenShelfTab.UPLOAD,
                        onClick = { onDismiss(); onSelectTab(OpenShelfTab.UPLOAD) },
                    )

                    HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    DrawerMenuSectionLabel(if (isBn) "কমিউনিটি হাব" else "Community Hub")
                    DrawerMenuItem(
                        icon = Icons.Rounded.CollectionsBookmark,
                        label = if (isBn) "বুকলিস্ট" else "Booklists",
                        selected = activeTab == OpenShelfTab.HUB && activeHubSection == 1,
                        onClick = { onDismiss(); onSelectHubSection(1) },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = if (isBn) "বইয়ের চাহিদা" else "Requests",
                        selected = activeTab == OpenShelfTab.HUB && activeHubSection == 0,
                        onClick = { onDismiss(); onSelectHubSection(0) },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Group,
                        label = if (isBn) "লেখক ও অবদানকারী" else "Authors",
                        selected = activeTab == OpenShelfTab.HUB && activeHubSection == 2,
                        onClick = { onDismiss(); onSelectHubSection(2) },
                    )

                    HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    DrawerMenuSectionLabel(if (isBn) "অ্যাকাউন্ট ও সেটিংস" else "Account & Settings")
                    DrawerMenuItem(
                        icon = Icons.Rounded.Person,
                        label = if (isBn) "প্রোফাইল" else "Profile",
                        selected = activeTab == OpenShelfTab.PROFILE,
                        onClick = { onDismiss(); onSelectTab(OpenShelfTab.PROFILE) },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Settings,
                        label = if (isBn) "সেটিংস ও থিম" else "Settings",
                        selected = activeTab == OpenShelfTab.SETTINGS,
                        onClick = { onDismiss(); onSelectTab(OpenShelfTab.SETTINGS) },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Mood,
                        label = if (isBn) "মুড চেক-ইন" else "Mood Check-In",
                        selected = false,
                        onClick = { onDismiss(); onOpenMood() },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Notifications,
                        label = if (unreadNotificationCount > 0) {
                            "${if (isBn) "নোটিফিকেশন" else "Notifications"} ($unreadNotificationCount)"
                        } else {
                            if (isBn) "নোটিফিকেশন" else "Notifications"
                        },
                        selected = false,
                        onClick = { onDismiss(); onOpenNotifications() },
                    )
                    DrawerMenuItem(
                        icon = Icons.Rounded.Public,
                        label = if (isBn) "ওয়েবসাইট · boooqd.com" else "Web · boooqd.com",
                        selected = false,
                        onClick = {
                            onDismiss()
                            runCatching { uriHandler.openUri("https://boooqd.com") }
                        },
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
    onClick: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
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
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
    pagerSlotFraction: Float?,
    collapseFraction: Float,
    avatarUrl: String?,
    lang: AppLang,
    hubMenuOpen: Boolean,
    isThumbSearchOpen: Boolean,
    searchQuery: String,
    searchResults: List<Book>,
    isSearching: Boolean,
    shortcutsForTab: (OpenShelfTab) -> List<TabLongPressShortcut>,
    onSelectMainTab: (OpenShelfTab) -> Unit,
    onToggleHubMenu: () -> Unit,
    onHubAction: (HubDestinationAction) -> Unit,
    onOpenThumbSearch: () -> Unit,
    onCloseThumbSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSelectSearchBook: (Book) -> Unit,
    onQuickReadBook: (Book) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val haptic = LocalHapticFeedback.current
    val activeMainIdx = mainTabs.indexOfFirst { it.tab == activeTab }
    val isHubDestination = activeMainIdx < 0
    val isHubActive = isHubDestination || hubMenuOpen
    val activeHubSpec = hubItems.firstOrNull { spec ->
        when (val a = spec.action) {
            is HubDestinationAction.Section -> activeTab == OpenShelfTab.HUB && activeHubSection == a.index
            is HubDestinationAction.Tab -> activeTab == a.tab
        }
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubSlot by remember { mutableIntStateOf(0) }
    var scrubFloat by remember { mutableFloatStateOf(0f) }
    var longPressedTabIdx by remember { mutableStateOf<Int?>(null) }

    val visualSlot = if (isScrubbing) scrubSlot else activeMainIdx

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        // Tab Idea #7: Long-press Shortcut Popover anchored directly above the held tab slot
        val shortcutIdx = longPressedTabIdx
        val shortcutItems = if (shortcutIdx != null && shortcutIdx in mainTabs.indices) {
            shortcutsForTab(mainTabs[shortcutIdx].tab)
        } else {
            emptyList()
        }
        val anchorOriginX = if (shortcutIdx != null) ((shortcutIdx + 0.5f) / 4f).coerceIn(0.15f, 0.85f) else 0.5f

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

        // Tab Idea #2: Lower-Third Thumb Search Pill docked directly above the bottom capsule
        ThumbDockedSearchPanel(
            isOpen = isThumbSearchOpen,
            collapseFraction = collapseFraction,
            query = searchQuery,
            results = searchResults,
            isSearching = isSearching,
            lang = lang,
            onOpenSearch = {
                longPressedTabIdx = null
                onOpenThumbSearch()
            },
            onCloseSearch = onCloseThumbSearch,
            onQueryChange = onSearchQueryChange,
            onSubmit = onSearchSubmit,
            onSelectBook = onSelectSearchBook,
            onQuickRead = onQuickReadBook,
        )

        // Bottom Row: [ 4-Tab Floating Pill Capsule (Full width) ] + [ Detached Hub Orb (60.dp) ]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoxWithConstraints(
                modifier = Modifier.weight(1f),
            ) {
                val density = LocalDensity.current
                val capsuleMaxW = maxWidth

                // Floating Hold / Slide Popup Pill positioned accurately over scrubbed tab slot
                if (isScrubbing) {
                    val scrubbedSpec = mainTabs[scrubSlot.coerceIn(0, 3)]
                    val scrubLabel = if (lang == AppLang.BN) scrubbedSpec.labelBn else scrubbedSpec.labelEn
                    val slotW = (capsuleMaxW - 8.dp) / 4f
                    BoooqdGlassSurface(
                        shape = CircleShape,
                        tone = BoooqdGlassTone.SHEET,
                        borderColor = glass.lensBorder,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .offset(x = slotW * scrubFloat.coerceIn(0f, 3f), y = (-54).dp)
                            .widthIn(min = 84.dp)
                            .zIndex(20f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = scrubbedSpec.selectedIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = scrubLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // 4-Tab Floating Pill Capsule
                BoooqdGlassSurface(
                    shape = CircleShape,
                    tone = BoooqdGlassTone.BAR,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .shadow(elevation = 12.dp, shape = CircleShape, clip = false)
                        .pointerInput(mainTabs) {
                            val totalW = size.width.toFloat().coerceAtLeast(1f)
                            val padPx = with(density) { 4.dp.toPx() }
                            val slotPx = ((totalW - padPx * 2f) / 4f).coerceAtLeast(1f)
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    longPressedTabIdx = null
                                    val rel = ((offset.x - padPx) / slotPx).coerceIn(0f, 3.99f)
                                    isScrubbing = true
                                    scrubFloat = (rel - 0.5f).coerceIn(0f, 3f)
                                    scrubSlot = rel.toInt().coerceIn(0, 3)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val rel = ((change.position.x - padPx) / slotPx).coerceIn(0f, 3.99f)
                                    scrubFloat = (rel - 0.5f).coerceIn(0f, 3f)
                                    scrubSlot = rel.toInt().coerceIn(0, 3)
                                },
                                onDragEnd = {
                                    val targetTab = mainTabs[scrubSlot.coerceIn(0, 3)].tab
                                    isScrubbing = false
                                    onSelectMainTab(targetTab)
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                },
                            )
                        },
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                    ) {
                        val slotWidth = maxWidth / 4f
                        val effectiveFloatSlot = when {
                            isScrubbing -> scrubFloat
                            pagerSlotFraction != null && activeMainIdx >= 0 -> pagerSlotFraction.coerceIn(0f, 3f)
                            visualSlot >= 0 -> visualSlot.toFloat()
                            else -> -1f
                        }

                        if (effectiveFloatSlot >= 0f) {
                            val targetOffset = slotWidth * effectiveFloatSlot
                            val directTracking = isScrubbing || (pagerSlotFraction != null && abs(pagerSlotFraction - activeMainIdx) > 0.01f)
                            val lensOffset by animateDpAsState(
                                targetValue = targetOffset,
                                animationSpec = if (directTracking) tween(16) else BoooqdMotion.spatialSpring(),
                                label = "capsule_lens_offset",
                            )
                            // Motion #5: Stretch moving knob 12% horizontally when traveling between slots
                            val deltaSlots = abs(targetOffset.value - lensOffset.value) / slotWidth.value.coerceAtLeast(1f)
                            val motionEnergy = if (isScrubbing) 1f else deltaSlots.coerceIn(0f, 1f)
                            val lensStretchX by animateFloatAsState(
                                targetValue = 1f + (BoooqdMotion.KnobMovingStretchX - 1f) * motionEnergy,
                                animationSpec = if (isScrubbing) tween(40) else BoooqdMotion.effectsSpring(),
                                label = "capsule_lens_stretch_x",
                            )
                            val lensSquishY by animateFloatAsState(
                                targetValue = 1f - (1f - BoooqdMotion.KnobMovingSquishY) * motionEnergy,
                                animationSpec = if (isScrubbing) tween(40) else BoooqdMotion.effectsSpring(),
                                label = "capsule_lens_squish_y",
                            )

                            Surface(
                                shape = CircleShape,
                                color = glass.lensBg,
                                modifier = Modifier
                                    .offset(x = lensOffset)
                                    .width(slotWidth)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        scaleX = lensStretchX
                                        scaleY = lensSquishY
                                    },
                            ) {}
                        }

                        Row(modifier = Modifier.fillMaxSize()) {
                            mainTabs.forEachIndexed { idx, item ->
                                val selected = if (isScrubbing) scrubSlot == idx else activeTab == item.tab
                                val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                                val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                val isProfileWithAvatar = item.tab == OpenShelfTab.PROFILE && !avatarUrl.isNullOrBlank()
                                val slotInteraction = remember { MutableInteractionSource() }

                                Box(
                                    contentAlignment = Alignment.Center,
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
                                                onSelectMainTab(item.tab)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                longPressedTabIdx = if (longPressedTabIdx == idx) null else idx
                                            },
                                        )
                                        .testTag(item.tag),
                                ) {
                                    if (isProfileWithAvatar) {
                                        Surface(
                                            shape = CircleShape,
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            SubcomposeAsyncImage(
                                                model = avatarUrl,
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    } else {
                                        // Icon-only capsule slot (zero text label underneath)
                                        BoooqdIconSwap(
                                            icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label,
                                            tint = tint,
                                            size = 24.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Detached Right Circular Liquid-Glass Hub Orb (icon-only, borderless)
            val hubLabel = when {
                activeHubSpec != null -> if (lang == AppLang.BN) activeHubSpec.labelBn else activeHubSpec.labelEn
                lang == AppLang.BN -> "আরও"
                else -> "More"
            }
            val hubTint = if (isHubActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            val hubInteraction = remember { MutableInteractionSource() }

            Surface(
                onClick = {
                    longPressedTabIdx = null
                    onToggleHubMenu()
                },
                interactionSource = hubInteraction,
                shape = CircleShape,
                color = if (isHubActive) glass.lensBg else glass.orbBg,
                modifier = Modifier
                    .boooqdPressScale(hubInteraction)
                    .size(58.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                    .testTag("nav_tab_hub"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BoooqdIconSwap(
                        icon = activeHubSpec?.icon ?: Icons.Rounded.GridView,
                        contentDescription = hubLabel,
                        tint = hubTint,
                        size = 24.dp,
                    )
                }
            }
        }
    }
}
