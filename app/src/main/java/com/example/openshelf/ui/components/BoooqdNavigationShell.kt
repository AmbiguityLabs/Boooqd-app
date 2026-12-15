@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)

package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.openshelf.data.AppUpdateChecker
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.Book
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.model.UserProfile
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdPrismLensEffect
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.delay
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
        if (activeTab == tab) {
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
    onOpenDrawer: () -> Unit,
    onOpenMoreMenu: () -> Unit = {},
    onBrandClick: () -> Unit,
    onSetSearchOpen: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
) {
    val isBn = lang == AppLang.BN
    val fraction = collapseFraction.coerceIn(0f, 1f)
    val orbSize by animateDpAsState(
        targetValue = if (fraction > 0.5f) 38.dp else 44.dp,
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
                Spacer(Modifier.width(6.dp))
                HeaderThreeDotsOrb(
                    isBn = isBn,
                    orbSize = orbSize,
                    iconSize = if (fraction > 0.5f) 18.dp else 20.dp,
                    onClick = onOpenMoreMenu,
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
                    Spacer(Modifier.width(8.dp))
                    HeaderThreeDotsOrb(
                        isBn = isBn,
                        orbSize = orbSize,
                        iconSize = if (fraction > 0.5f) 18.dp else 20.dp,
                        onClick = onOpenMoreMenu,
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
                            .size(orbSize)
                            .minimumInteractiveComponentSize()
                            .testTag("header_search_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.action_search),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(if (fraction > 0.5f) 18.dp else 20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    HeaderThreeDotsOrb(
                        isBn = isBn,
                        orbSize = orbSize,
                        iconSize = if (fraction > 0.5f) 18.dp else 20.dp,
                        onClick = onOpenMoreMenu,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderThreeDotsOrb(
    isBn: Boolean,
    orbSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val moreInteraction = remember { MutableInteractionSource() }
    BoooqdGlassSurface(
        onClick = onClick,
        shape = CircleShape,
        tone = BoooqdGlassTone.ORB,
        shadowElevation = 4.dp,
        modifier = Modifier
            .boooqdPressScale(moreInteraction)
            .size(orbSize)
            .minimumInteractiveComponentSize()
            .testTag("header_more_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = if (isBn) "দ্রুত সেটিংস ও শর্টকাট" else "Quick settings & shortcuts",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(iconSize),
            )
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
                placeholder = if (isBn) "বই খুঁজছেন?" else "Finding out books?",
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
                    .size(34.dp)
                    .minimumInteractiveComponentSize()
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
    onCustomizeMenu: () -> Unit = {},
) {
    val glass = LocalBoooqdGlass.current
    val isBn = lang == AppLang.BN
    val uriHandler = LocalUriHandler.current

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

/**
 * Full Settings Catalog Sheet triggered from the Top Three-Dots (`header_more_button`),
 * featuring slow silky blur-backed descent and live sync with user-configured Settings shortcuts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopThreeDotsSettingsSheet(
    visible: Boolean,
    state: OpenShelfUiState,
    onDismiss: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectLangSetting: (AppLangSetting) -> Unit,
    onSelectReaderTheme: (ReaderTheme) -> Unit,
    onToggleReaderInvertDark: (Boolean) -> Unit,
    onToggleHomeAnnouncements: (Boolean) -> Unit,
    onClearPdfCache: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onSelectTab: (OpenShelfTab) -> Unit,
    onSelectHubSection: (Int) -> Unit,
    onOpenThumbSearch: () -> Unit,
    onOpenMood: () -> Unit,
    onOpenNotifications: () -> Unit,
    onQuickContinueReading: () -> Unit,
    onToggleDarkLight: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val hasContinue = state.readingProgress.isNotEmpty()
    val shortcuts = remember(state.prefs.feedPrefs.visibleMenuShortcuts, hasContinue) {
        state.prefs.feedPrefs.visibleMenuShortcuts.filter {
            it != MenuShortcutId.CONTINUE_READING || hasContinue
        }
    }

    fun runShortcut(id: MenuShortcutId) {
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
            MenuShortcutId.SETTINGS -> onOpenFullSettings()
            MenuShortcutId.MOOD -> onOpenMood()
            MenuShortcutId.NOTIFICATIONS -> onOpenNotifications()
            MenuShortcutId.CONTINUE_READING -> onQuickContinueReading()
            MenuShortcutId.TOGGLE_THEME -> onToggleDarkLight()
        }
    }

    Box(modifier = Modifier.fillMaxSize().zIndex(75f)) {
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
            enter = slideInVertically(
                initialOffsetY = { -(it * 0.16f).toInt() },
                animationSpec = BoooqdMotion.silkyEnterTween(BoooqdMotion.SheetEnterMs),
            ) + scaleIn(
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0.94f, 0f),
                animationSpec = BoooqdMotion.silkyEnterTween(BoooqdMotion.SheetEnterMs),
            ) + fadeIn(BoooqdMotion.silkyEnterTween(360)),
            exit = slideOutVertically(
                targetOffsetY = { -(it * 0.12f).toInt() },
                animationSpec = BoooqdMotion.silkyExitTween(BoooqdMotion.SheetEnterMs),
            ) + scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.94f, 0f),
                animationSpec = BoooqdMotion.silkyExitTween(BoooqdMotion.SheetEnterMs),
            ) + fadeOut(BoooqdMotion.silkyExitTween(320)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 10.dp, start = 14.dp, end = 14.dp, bottom = 24.dp),
        ) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(28.dp),
                tone = BoooqdGlassTone.SHEET,
                shadowElevation = 24.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .testTag("top_three_dots_settings_sheet"),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (isBn) "কুইক সেটিংস ও মেনু" else "Settings & Shortcuts",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isBn) "তাৎক্ষণিক কন্ট্রোল ও কাস্টম শর্টকাট" else "Instant controls & custom menu catalog",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("more_menu_close_button"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }

                    // Theme + Palette Section
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                Text(
                                    text = if (isBn) "থিম ও কালার" else "Appearance & Palette",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppThemeSetting.entries.forEach { mode ->
                                    val label = when (mode) {
                                        AppThemeSetting.SYSTEM -> if (isBn) "সিস্টেম" else "System"
                                        AppThemeSetting.LIGHT -> if (isBn) "লাইট" else "White"
                                        AppThemeSetting.DARK -> if (isBn) "ডার্ক" else "Black"
                                    }
                                    FilterChip(
                                        selected = state.prefs.themeSetting == mode,
                                        onClick = { onSelectTheme(mode) },
                                        border = null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = glass.orbBg,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        label = { Text(label) },
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val swatches = listOf(
                                    BrandPalette.EVERGREEN to Color(0xFF0F5E54),
                                    BrandPalette.COBALT to Color(0xFF0369A1),
                                    BrandPalette.INDIGO to Color(0xFF364FC7),
                                    BrandPalette.PLUM to Color(0xFF6D28D9),
                                    BrandPalette.CRIMSON to Color(0xFF9F1239),
                                    BrandPalette.AMBER to Color(0xFFB45309),
                                    BrandPalette.ROSE to Color(0xFFBE185D),
                                    BrandPalette.EMERALD to Color(0xFF15803D),
                                )
                                swatches.forEach { (pal, swatchColor) ->
                                    val selected = state.prefs.palette == pal
                                    Surface(
                                        onClick = { onSelectPalette(pal) },
                                        shape = CircleShape,
                                        color = swatchColor,
                                        border = if (selected) BorderStroke(2.5.dp, Color.White) else null,
                                        modifier = Modifier.size(28.dp),
                                    ) {}
                                }
                            }
                        }
                    }

                    // Language + Reader Paper Quick Controls
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                Text(
                                    text = if (isBn) "ভাষা ও রিডার পেপার" else "Language & Reader Paper",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    AppLangSetting.SYSTEM to (if (isBn) "সিস্টেম" else "System"),
                                    AppLangSetting.EN to "English",
                                    AppLangSetting.BN to "বাংলা",
                                ).forEach { (setting, label) ->
                                    FilterChip(
                                        selected = state.prefs.langSetting == setting,
                                        onClick = { onSelectLangSetting(setting) },
                                        border = null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = glass.orbBg,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        label = { Text(label) },
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                ReaderTheme.entries.forEach { theme ->
                                    val label = when (theme) {
                                        ReaderTheme.PAPER -> if (isBn) "কাগজ" else "Paper"
                                        ReaderTheme.SEPIA -> if (isBn) "সেপিয়া" else "Sepia"
                                        ReaderTheme.SLATE -> if (isBn) "স্লেট" else "Slate"
                                        ReaderTheme.DARK -> if (isBn) "ডার্ক" else "Dark"
                                    }
                                    FilterChip(
                                        selected = state.prefs.readerTheme == theme,
                                        onClick = { onSelectReaderTheme(theme) },
                                        border = null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = glass.orbBg,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        label = { Text(label) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isBn) "ডার্ক মোডে PDF ইনভার্ট" else "Invert PDF in Dark mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                AnimatedStretchSwitch(
                                    checked = state.prefs.readerInvertDark,
                                    onCheckedChange = onToggleReaderInvertDark,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isBn) "হোমে ঘোষণা ব্যানার" else "Home Announcement Banner",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                AnimatedStretchSwitch(
                                    checked = state.prefs.feedPrefs.showHomeAnnouncements,
                                    onCheckedChange = onToggleHomeAnnouncements,
                                )
                            }
                        }
                    }

                    // User-configured Shortcuts
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isBn) "আপনার মেনু শর্টকাটসমূহ" else "YOUR CONFIGURED SHORTCUTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            shortcuts.forEach { shortcutId ->
                                val icon = if (shortcutId == MenuShortcutId.TOGGLE_THEME && glass.isDark) {
                                    Icons.Rounded.LightMode
                                } else {
                                    iconForShortcut(shortcutId)
                                }
                                Surface(
                                    onClick = { runShortcut(shortcutId) },
                                    shape = CircleShape,
                                    color = glass.orbBg,
                                    modifier = Modifier.testTag("more_menu_shortcut_${shortcutId.name.lowercase()}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = shortcutId.localizedLabel(isBn),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Storage & Updates quick row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { if (state.cachedPdfCount > 0) onClearPdfCache() },
                            shape = RoundedCornerShape(14.dp),
                            color = glass.orbBg,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = if (state.cachedPdfCount > 0) Icons.Rounded.DeleteSweep else Icons.Rounded.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = if (state.cachedPdfCount > 0) {
                                        if (isBn) "${Formatters.number(state.cachedPdfCount, bnDigits)} ক্যাশ মুছুন" else "Clear ${state.cachedPdfCount} PDFs"
                                    } else {
                                        if (isBn) "ক্যাশ খালি" else "Cache clean"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (AppUpdateChecker.isConfigured()) {
                            val hasUpdate = state.appUpdateInfo?.isUpdateAvailable == true
                            Surface(
                                onClick = onCheckForUpdate,
                                shape = RoundedCornerShape(14.dp),
                                color = if (hasUpdate) MaterialTheme.colorScheme.primaryContainer else glass.orbBg,
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = when {
                                            state.isCheckingUpdate -> if (isBn) "যাচাই..." else "Checking..."
                                            hasUpdate -> {
                                                val v = state.appUpdateInfo?.latestVersionName.orEmpty()
                                                if (isBn) "আপডেট v$v" else "Update v$v"
                                            }
                                            else -> if (isBn) "আপডেট দেখুন" else "Updates"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (hasUpdate) FontWeight.Bold else FontWeight.Normal,
                                        color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenFullSettings()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("more_menu_open_settings_button"),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "সম্পূর্ণ সেটিংস ও ফিড স্টুডিও খুলুন" else "Open Full Settings & Feed Studio")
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
    shortcutsForTab: (OpenShelfTab) -> List<TabLongPressShortcut>,
    onSelectMainTab: (OpenShelfTab) -> Unit,
    onToggleHubMenu: () -> Unit,
    onHubAction: (HubDestinationAction) -> Unit,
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
    var isPointerDown by remember { mutableStateOf(false) }
    var pointerDownAtMs by remember { mutableStateOf(0L) }
    var tapPopActive by remember { mutableStateOf(false) }
    var tapPopToken by remember { mutableIntStateOf(0) }
    var clickBurstActive by remember { mutableStateOf(false) }
    var warpBurstToken by remember { mutableIntStateOf(0) }
    var longPressedTabIdx by remember { mutableStateOf<Int?>(null) }
    var manualUnfoldedAtScroll by remember(activeTab) { mutableStateOf<Float?>(null) }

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

    val cleanCollapse = collapseFraction.coerceIn(0f, 1f)
    if (cleanCollapse < 0.16f && manualUnfoldedAtScroll != null) {
        manualUnfoldedAtScroll = null
    } else {
        val anchor = manualUnfoldedAtScroll
        if (anchor != null && cleanCollapse > anchor + 0.14f) {
            manualUnfoldedAtScroll = null
        }
    }

    val isFolded = cleanCollapse > 0.34f &&
        manualUnfoldedAtScroll == null &&
        !hubMenuOpen &&
        !isScrubbing &&
        !isPointerDown &&
        !tapPopActive &&
        longPressedTabIdx == null

    val visualSlot = if (isScrubbing) scrubSlot else activeMainIdx
    val tabCount = mainTabs.size.coerceAtLeast(1)
    val maxIdx = (tabCount - 1).coerceAtLeast(0)
    val maxFloatIdx = maxIdx.toFloat()
    val isLensPopped = isPointerDown || isScrubbing || tapPopActive
    val isWarpActive = isLensPopped || clickBurstActive

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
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

        // Morph smoothly between full Prism Warp Capsule + Hub Orb and a compact 3-Dot Pill on scroll
        AnimatedContent(
            targetState = isFolded,
            transitionSpec = {
                (fadeIn(BoooqdMotion.entranceTween(200)) + scaleIn(
                    initialScale = 0.86f,
                    animationSpec = BoooqdMotion.spatialSpring(),
                )) togetherWith (fadeOut(BoooqdMotion.exitTween(150)) + scaleOut(
                    targetScale = 0.86f,
                    animationSpec = tween(160),
                )) using SizeTransform(clip = false)
            },
            label = "bottom_bar_fold_morph",
            modifier = Modifier.fillMaxWidth(),
        ) { folded ->
            if (folded) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val foldInteraction = remember { MutableInteractionSource() }
                    val foldPressed by foldInteraction.collectIsPressedAsState()
                    val foldPrismStrength by animateFloatAsState(
                        targetValue = if (foldPressed) 1.0f else 0f,
                        animationSpec = BoooqdMotion.effectsSpring(),
                        label = "fold_dots_prism_strength",
                    )
                    BoooqdGlassSurface(
                        onClick = { manualUnfoldedAtScroll = cleanCollapse },
                        shape = CircleShape,
                        tone = BoooqdGlassTone.BAR,
                        borderWidth = 1.dp,
                        prismStrength = foldPrismStrength,
                        prismAnimated = foldPressed,
                        modifier = Modifier
                            .boooqdPressScale(foldInteraction)
                            .height(50.dp)
                            .widthIn(min = 66.dp)
                            .minimumInteractiveComponentSize()
                            .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                            .testTag("bottom_nav_folded_dots"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = if (lang == AppLang.BN) "নেভিগেশন খুলুন" else "Open navigation",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            } else {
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
                        val slotWidth = (capsuleMaxW - 8.dp) / tabCount.toFloat()
                        val showTabLabels = slotWidth >= 46.dp

                        // Layer 1: Clean frosted dark/light capsule shell (matching reference neutral optical glass)
                        BoooqdGlassSurface(
                            shape = CircleShape,
                            tone = BoooqdGlassTone.BAR,
                            borderColor = if (glass.isDark) Color.White.copy(alpha = 0.16f) else glass.border,
                            topHighlightColor = if (glass.isDark) Color.White.copy(alpha = 0.28f) else glass.topHighlight,
                            prismStrength = 0f,
                            prismAnimated = false,
                            borderWidth = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .shadow(elevation = 12.dp, shape = CircleShape, clip = false),
                        ) {}

                        // Layer 2: Unclipped Optical Liquid Glass Bubble (quiet pill at rest; clear popped loupe when clicked/dragged)
                        val effectiveFloatSlot = when {
                            isPointerDown || isScrubbing -> scrubFloat
                            pagerSlotFraction != null && activeMainIdx >= 0 -> pagerSlotFraction.coerceIn(0f, maxFloatIdx)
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
                            val deltaSlots = abs(targetOffset.value - lensOffset.value) / slotWidth.value.coerceAtLeast(1f)
                            val motionEnergy = if (isLensPopped) 1f else deltaSlots.coerceIn(0f, 1f)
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
                            val lensStretchX by animateFloatAsState(
                                targetValue = 1f + (0.24f * lensPop) + (BoooqdMotion.KnobMovingStretchX - 1f) * motionEnergy * 0.35f,
                                animationSpec = if (isScrubbing) tween(36) else BoooqdMotion.spatialSpring(),
                                label = "capsule_lens_stretch_x",
                            )
                            val lensStretchY by animateFloatAsState(
                                targetValue = 1f + (0.28f * lensPop) - (1f - BoooqdMotion.KnobMovingSquishY) * (1f - lensPop) * motionEnergy,
                                animationSpec = if (isScrubbing) tween(36) else BoooqdMotion.spatialSpring(),
                                label = "capsule_lens_stretch_y",
                            )

                            val restPillBg = if (glass.isDark) {
                                Color.White.copy(alpha = 0.09f)
                            } else {
                                Color.Black.copy(alpha = 0.06f)
                            }
                            val poppedGlassBg = if (glass.isDark) {
                                Color(0x660B0D12)
                            } else {
                                Color(0x78FFFFFF)
                            }
                            val lensFillColor = lerp(restPillBg, poppedGlassBg, lensPop.coerceIn(0f, 1f))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp)
                                    .padding(4.dp)
                                    .zIndex(2f),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = lensFillColor,
                                    shadowElevation = (14f * lensPop).dp,
                                    modifier = Modifier
                                        .offset(x = lensOffset)
                                        .width(slotWidth)
                                        .fillMaxHeight()
                                        .graphicsLayer {
                                            scaleX = lensStretchX
                                            scaleY = lensStretchY
                                        }
                                        .boooqdPrismLensEffect(
                                            cornerRadiusDp = 34f,
                                            animated = isWarpActive,
                                            prismStrength = lensStrength,
                                            borderWidthDp = 1.45f * lensPop,
                                        ),
                                ) {}
                            }
                        }

                        // Layer 3: Crisp Interactive Tab Icons + Compact Labels sitting over the lens
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .padding(4.dp)
                                .zIndex(4f),
                        ) {
                            mainTabs.forEachIndexed { idx, item ->
                                val selected = if (isScrubbing || isPointerDown) scrubSlot == idx else activeTab == item.tab
                                val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                                val tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else if (glass.isDark) {
                                    Color.White.copy(alpha = 0.88f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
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
                                    if (isProfileWithAvatar) {
                                        Surface(
                                            shape = CircleShape,
                                            modifier = Modifier.size(if (showTabLabels) 22.dp else 26.dp),
                                        ) {
                                            SubcomposeAsyncImage(
                                                model = avatarUrl,
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    } else {
                                        BoooqdIconSwap(
                                            icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label,
                                            tint = tint,
                                            size = if (showTabLabels) 21.dp else 24.dp,
                                        )
                                    }
                                    if (showTabLabels) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = tint,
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
                    val hubPopScale by animateFloatAsState(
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

                    BoooqdGlassSurface(
                        onClick = {
                            longPressedTabIdx = null
                            hubBurstToken++
                            onToggleHubMenu()
                        },
                        shape = CircleShape,
                        tone = if (isHubActive) BoooqdGlassTone.SHEET else BoooqdGlassTone.BAR,
                        borderColor = if (isHubActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
                        } else if (glass.isDark) {
                            Color.White.copy(alpha = 0.16f)
                        } else {
                            glass.border
                        },
                        topHighlightColor = if (glass.isDark) Color.White.copy(alpha = 0.28f) else glass.topHighlight,
                        borderWidth = if (hubWarpActive) 1.25.dp else 1.0.dp,
                        prismStrength = hubPrismStrength,
                        prismAnimated = hubWarpActive,
                        modifier = Modifier
                            .boooqdPressScale(hubInteraction)
                            .graphicsLayer {
                                scaleX = hubPopScale
                                scaleY = hubPopScale
                            }
                            .size(62.dp)
                            .shadow(elevation = 12.dp, shape = CircleShape, clip = false)
                            .testTag("nav_tab_hub"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            BoooqdIconSwap(
                                icon = activeHubSpec?.icon ?: Icons.Rounded.GridView,
                                contentDescription = hubLabel,
                                tint = hubTint,
                                size = 21.dp,
                            )
                            Spacer(Modifier.height(2.dp))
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
