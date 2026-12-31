package com.pornweb.android.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.LibraryItem
import com.pornweb.android.data.MediaItem
import com.pornweb.android.data.User
import com.pornweb.android.ui.components.AccessExpiredErrorPanel
import com.pornweb.android.ui.components.AccessRenewDialog
import com.pornweb.android.ui.components.AccessStatusBanner
import com.pornweb.android.ui.components.BrandLogo
import com.pornweb.android.ui.components.ContinueWatchingCard
import com.pornweb.android.ui.components.PosterGridCard
import com.pornweb.android.ui.components.UsdtRenewDialog
import com.pornweb.android.ui.components.formatMediaDuration
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidDockBottomPadding
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassButton
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassSecondaryButton
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
import com.pornweb.android.ui.theme.PwBg
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import com.pornweb.android.ui.theme.PwPlaceholder
import com.pornweb.android.ui.theme.PwSuccess
import com.pornweb.android.ui.theme.PwSurfaceHigh
import com.pornweb.android.ui.theme.PwWarning
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenMedia: (Long) -> Unit,
    onPlayMedia: (Long) -> Unit = onOpenMedia,
    onOpenLibrary: (String?) -> Unit
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    val user by c.tokenStore.userFlow.collectAsState()
    var continueItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var latest by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var libraries by remember { mutableStateOf<List<LibraryItem>>(emptyList()) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showRenew by remember { mutableStateOf(false) }
    var showUsdtRenew by remember { mutableStateOf(false) }
    var lastSyncAt by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val screenHaze = remember { HazeState() }
    val pullState = rememberPullToRefreshState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 86.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    suspend fun load() {
        coroutineScope {
            error = null
            launch { c.refreshCurrentUser() }
            val cont = async {
                try { c.api.continueWatching().items.orEmpty() } catch (_: Exception) { emptyList() }
            }
            val late = async {
                try { c.api.mediaList(page = 1, pageSize = 24, sort = "newest").items.orEmpty() } catch (e: Exception) {
                    error = c.parseError(e)
                    emptyList()
                }
            }
            val libs = async {
                try { c.parseLibraries(c.api.libraries()) } catch (_: Exception) { emptyList() }
            }
            continueItems = cont.await()
            latest = late.await()
            libraries = libs.await()
            lastSyncAt = System.currentTimeMillis()
        }
    }

    suspend fun refreshContinueOnly() {
        try {
            continueItems = c.api.continueWatching().items.orEmpty()
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(Unit) {
        refreshing = true
        try { load() } finally { refreshing = false }
    }

    LaunchedEffect(Unit) {
        c.mediaUpdated.collectLatest {
            refreshContinueOnly()
        }
    }

    LaunchedEffect(Unit) {
        c.libraryRefresh.collectLatest {
            load()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    c.refreshCurrentUser()
                    val elapsed = System.currentTimeMillis() - lastSyncAt
                    if (lastSyncAt > 0L && (elapsed > 5_000L || error != null)) {
                        load()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showRenew) {
        AccessRenewDialog(
            onDismiss = { showRenew = false },
            onActivated = {
                scope.launch {
                    c.refreshCurrentUser()
                    c.notifyLibraryRefresh()
                    load()
                }
            },
            onUsdtRenew = { showUsdtRenew = true }
        )
    }

    if (showUsdtRenew) {
        UsdtRenewDialog(
            onDismiss = { showUsdtRenew = false },
            onPaid = {
                scope.launch {
                    c.refreshCurrentUser()
                    c.notifyLibraryRefresh()
                    load()
                }
            }
        )
    }

    // Pick up to 5 featured spotlight items (preferring items with widescreen fanart)
    val heroItems = remember(latest, continueItems) {
        val pool = if (latest.isNotEmpty()) latest else continueItems
        val withFanart = pool.filter { !it.fanartUrl.isNullOrBlank() }
        val chosen = if (withFanart.isNotEmpty()) withFanart else pool
        chosen.distinctBy { it.mediaId() }.take(5)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    try { load() } finally { refreshing = false }
                }
            },
            state = pullState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = refreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = headerHeightDp),
                    containerColor = PwSurfaceHigh,
                    color = PwAccent
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = screenHaze)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 0.dp,
                    bottom = LiquidDockBottomPadding + navBottom
                )
            ) {
                // 1. Emby / Plex Full-Bleed Cinematic Hero Spotlight Carousel
                if (heroItems.isNotEmpty()) {
                    item(key = "hero_spotlight") {
                        HeroSpotlightCarousel(
                            items = heroItems,
                            topSafePadding = headerHeightDp,
                            backdropOf = { c.resolveImage(it, "fanart") },
                            onPlay = onPlayMedia,
                            onDetail = onOpenMedia
                        )
                    }
                } else {
                    item {
                        Spacer(Modifier.height(headerHeightDp + 10.dp))
                    }
                }

                item {
                    AccessStatusBanner(
                        user = user,
                        onRenew = { showRenew = true },
                        onUsdtRenew = { showUsdtRenew = true },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                if (error != null) {
                    item {
                        val expired = c.isAccessExpiredDetail(error)
                        if (expired) {
                            AccessExpiredErrorPanel(
                                message = error!!,
                                onRenew = { showRenew = true },
                                onUsdtRenew = { showUsdtRenew = true },
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                accentGlow = PwDanger
                            ) {
                                Text(error!!, color = PwDanger, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // 2. Emby / Plex Widescreen Continue Watching Row (16:9 Fanart + Play Orb + Remaining)
                if (continueItems.isNotEmpty()) {
                    item(key = "continue_watching") {
                        HomeContinueRow(
                            title = s.continueWatching,
                            items = continueItems,
                            imageOf = { c.resolveImage(it, "fanart") },
                            onOpen = onOpenMedia
                        )
                    }
                }

                // 3. Emby / Plex Media Libraries Row (16:9 Backdrop Cards with Overlaid Title)
                if (libraries.isNotEmpty()) {
                    item {
                        SectionTitle(
                            title = s.mediaLibraries,
                            badge = s.countLibraries(libraries.size)
                        )
                    }
                    item(key = "libraries_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(libraries, key = { it.path ?: it.name ?: it.id.toString() }) { lib ->
                                LibraryTile(
                                    lib = lib,
                                    fanartUrl = c.fanartUrl(lib.posterId),
                                    posterUrl = c.posterUrl(lib.posterId)
                                ) {
                                    onOpenLibrary(lib.path)
                                }
                            }
                        }
                    }
                }

                // 4. Emby / Plex Classic 2:3 Portrait Cinema Poster Grid ("最新上传")
                item {
                    SectionTitle(
                        title = s.latestAdded,
                        badge = if (latest.isNotEmpty()) s.countItems(latest.size) else null
                    )
                }
                if (latest.isEmpty()) {
                    item {
                        Text(
                            s.emptyLibraryHint,
                            color = PwMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    items(
                        latest.chunked(3),
                        key = { row -> row.joinToString("-") { it.mediaId().toString() } }
                    ) { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { item ->
                                PosterGridCard(
                                    item = item,
                                    imageUrl = c.resolveImage(item, "poster"),
                                    modifier = Modifier.weight(1f),
                                    aspectRatio = 2f / 3f,
                                    showProgress = false,
                                    showDuration = true,
                                    showRating = true,
                                    showYear = true,
                                    titleMaxLines = 1
                                ) {
                                    onOpenMedia(item.mediaId())
                                }
                            }
                            repeat(3 - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass Top Header
        LiquidGlassTopHeader(
            hazeState = screenHaze,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BrandLogo(size = 30.dp, breathe = false)
                HomeUserStatusPill(
                    user = user,
                    onClick = {
                        if (user != null && user?.isAdmin != true && (user?.needsAccessRenew() == true || user?.accessExpiringSoon() == true)) {
                            showRenew = true
                        }
                    }
                )
            }
        }
    }
}

/**
 * Emby / Plex inspired full-bleed Hero Spotlight Carousel with smooth cinema dissolve,
 * frosted metadata badges, direct Play & Detail actions, and animated capsule dots.
 */
@Composable
private fun HeroSpotlightCarousel(
    items: List<MediaItem>,
    topSafePadding: Dp,
    backdropOf: (MediaItem) -> String,
    onPlay: (Long) -> Unit,
    onDetail: (Long) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val app = LocalContext.current.applicationContext as PornWebApp
    val context = LocalContext.current
    val s = LocalAppStrings.current

    // Gentle auto-advance when user isn't manually swiping
    LaunchedEffect(items.size, pagerState.isScrollInProgress) {
        if (items.size <= 1 || pagerState.isScrollInProgress) return@LaunchedEffect
        while (true) {
            delay(6_000L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    val bannerHeight = topSafePadding + 308.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(bannerHeight)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val media = items[page]
            val imageUrl = backdropOf(media)
            var isPortraitHero by remember(imageUrl) { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PwPlaceholder)
                    .clickable { onDetail(media.mediaId()) }
            ) {
                if (imageUrl.isNotBlank()) {
                    val req = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build()
                    if (isPortraitHero) {
                        AsyncImage(
                            model = req,
                            imageLoader = app.container.imageLoader,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(22.dp)
                                .alpha(0.45f)
                        )
                    }
                    AsyncImage(
                        model = req,
                        imageLoader = app.container.imageLoader,
                        contentDescription = media.displayTitle(),
                        contentScale = if (isPortraitHero) ContentScale.Fit else ContentScale.Crop,
                        onSuccess = { state ->
                            val s = state.painter.intrinsicSize
                            if (s.width > 0f && s.height > 0f) {
                                isPortraitHero = s.height > s.width * 1.15f
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Top header readability scrim
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topSafePadding + 56.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x9906070B),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Cinema bottom gradient dissolve into obsidian canvas
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.36f to Color(0x2806070B),
                                    0.68f to Color(0xBE06070B),
                                    0.92f to Color(0xF006070B),
                                    1.0f to PwBg
                                )
                            )
                        )
                )

                // Bottom-left Emby/Plex Spotlight Info & CTA Stack
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = if (items.size > 1) 24.dp else 12.dp)
                ) {
                    // Metadata Glass Badges (Rating, Year, Duration, Genre)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        media.rating?.takeIf { it > 0 }?.let {
                            LiquidGlassBadge(
                                text = "%.1f".format(it),
                                accent = PwAccentGlow,
                                leadingIcon = Icons.Rounded.Star
                            )
                        }
                        media.year?.takeIf { it > 0 }?.let {
                            LiquidGlassBadge(text = it.toString())
                        }
                        formatMediaDuration(media.duration)?.let { dur ->
                            LiquidGlassBadge(text = dur)
                        }
                        media.genre
                            ?.split(",", "，", "/", "·")
                            ?.firstOrNull { it.isNotBlank() }
                            ?.trim()
                            ?.let { firstGenre ->
                                LiquidGlassBadge(text = firstGenre)
                            }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = media.displayTitle(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 23.sp,
                            lineHeight = 28.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 2f),
                                blurRadius = 8f
                            )
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!media.plot.isNullOrBlank()) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = media.plot.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassButton(
                            onClick = { onPlay(media.mediaId()) },
                            height = 40.dp,
                            contentPadding = PaddingValues(horizontal = 18.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = s.playNow,
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        LiquidGlassSecondaryButton(
                            onClick = { onDetail(media.mediaId()) },
                            height = 40.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = s.details,
                                color = Color.White.copy(alpha = 0.94f),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Animated Liquid Glass Capsule Page Indicators
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val active = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 20.dp else 6.dp,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 450f),
                        label = "heroDotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (active) PwAccentGlow else Color.White.copy(alpha = 0.34f),
                        animationSpec = tween(200),
                        label = "heroDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeUserStatusPill(user: User?, onClick: () -> Unit) {
    if (user == null) return
    val s = LocalAppStrings.current
    val (label, color) = when {
        user.isAdmin == true -> s.roleAdmin to PwAccentGlow
        user.needsAccessRenew() -> s.statusExpired to PwDanger
        user.accessExpiringSoon() -> s.statusDaysLeft(user.accessDaysLeft ?: 0) to PwWarning
        user.accessDaysLeft != null -> s.statusVipDays(user.accessDaysLeft) to PwSuccess
        else -> s.statusPermanentVip to PwAccentGlow
    }
    LiquidGlassBadge(
        text = label,
        accent = color,
        leadingIcon = Icons.Rounded.Verified,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun SectionTitle(title: String, badge: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(17.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PwAccentGlow, PwAccent)
                    )
                )
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = title,
            color = PwOnBg,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (badge != null) {
            Spacer(Modifier.width(8.dp))
            LiquidGlassBadge(text = badge)
        }
    }
}

@Composable
private fun HomeContinueRow(
    title: String,
    items: List<MediaItem>,
    imageOf: (MediaItem) -> String,
    onOpen: (Long) -> Unit
) {
    Column(Modifier.padding(top = 2.dp)) {
        SectionTitle(
            title = title,
            badge = "${items.size}"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.mediaId() }) { item ->
                ContinueWatchingCard(
                    item = item,
                    imageUrl = imageOf(item),
                    width = 226.dp
                ) {
                    onOpen(item.mediaId())
                }
            }
        }
    }
}

/**
 * Emby / Plex style 16:9 Media Library Hub Card:
 * Prefers widescreen fanart with seamless poster fallback, frosted gradient scrim,
 * and overlaid library title + count badge.
 */
@Composable
private fun LibraryTile(
    lib: LibraryItem,
    fanartUrl: String,
    posterUrl: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val app = LocalContext.current.applicationContext as PornWebApp
    val context = LocalContext.current
    val s = LocalAppStrings.current
    var fallbackToPoster by remember(fanartUrl, posterUrl) { mutableStateOf(false) }
    val activeUrl = if (!fallbackToPoster && fanartUrl.isNotBlank()) fanartUrl else posterUrl
    var isPortraitCover by remember(activeUrl) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .width(178.dp)
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1D2436), Color(0xFF121622))
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.08f),
                        PwAccentGlow.copy(alpha = 0.20f)
                    )
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        if (activeUrl.isNotBlank()) {
            val req = ImageRequest.Builder(context).data(activeUrl).crossfade(true).build()
            if (isPortraitCover) {
                AsyncImage(
                    model = req,
                    imageLoader = app.container.imageLoader,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(16.dp)
                        .alpha(0.42f)
                )
            }
            AsyncImage(
                model = req,
                imageLoader = app.container.imageLoader,
                contentDescription = lib.displayName(),
                contentScale = if (isPortraitCover) ContentScale.Fit else ContentScale.Crop,
                onSuccess = { state ->
                    val s = state.painter.intrinsicSize
                    if (s.width > 0f && s.height > 0f) {
                        isPortraitCover = s.height > s.width * 1.05f
                    }
                },
                onError = {
                    if (!fallbackToPoster && posterUrl.isNotBlank() && posterUrl != fanartUrl) {
                        fallbackToPoster = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        // Rich cinema bottom-left scrim so overlaid library name pops cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x28060810),
                            0.45f to Color(0x55060810),
                            1.0f to Color(0xDD060810)
                        )
                    )
                )
        )
        // Top-right frosted count pill
        Text(
            text = s.countItems(lib.itemCount()),
            color = Color.White.copy(alpha = 0.94f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color(0xA40A0D16))
                .border(0.65.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.5.dp)
        )
        // Bottom-left Library icon + title
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = PwAccentGlow,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = lib.displayName(),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
