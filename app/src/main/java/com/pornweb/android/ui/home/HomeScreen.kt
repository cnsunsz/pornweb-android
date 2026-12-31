package com.pornweb.android.ui.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.pornweb.android.ui.components.PosterCard
import com.pornweb.android.ui.components.PosterGridCard
import com.pornweb.android.ui.components.UsdtRenewDialog
import com.pornweb.android.ui.theme.LiquidDockBottomPadding
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onOpenMedia: (Long) -> Unit, onOpenLibrary: (String?) -> Unit) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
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
                    top = headerHeightDp + 10.dp,
                    bottom = LiquidDockBottomPadding + navBottom
                )
            ) {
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
                item {
                    HomeContinueRow(
                        title = "继续观看",
                        empty = "暂无播放进度",
                        items = continueItems,
                        imageOf = { c.resolveImage(it) },
                        onOpen = onOpenMedia
                    )
                }
                item {
                    SectionTitle(
                        title = "媒体库",
                        badge = if (libraries.isNotEmpty()) "${libraries.size} 个" else null
                    )
                }
                if (libraries.isEmpty()) {
                    item {
                        Text(
                            "暂无媒体库",
                            color = PwMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(libraries, key = { it.path ?: it.name ?: it.id.toString() }) { lib ->
                                LibraryTile(lib, poster = c.posterUrl(lib.posterId)) {
                                    onOpenLibrary(lib.path)
                                }
                            }
                        }
                    }
                }
                item {
                    SectionTitle(
                        title = "最新上传",
                        badge = if (latest.isNotEmpty()) "${latest.size} 部" else null
                    )
                }
                if (latest.isEmpty()) {
                    item {
                        Text(
                            "媒体库为空，请在网页端添加媒体库并扫描",
                            color = PwMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    items(latest.chunked(3), key = { row -> row.joinToString("-") { it.mediaId().toString() } }) { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { item ->
                                PosterGridCard(
                                    item = item,
                                    imageUrl = c.resolveImage(item),
                                    modifier = Modifier.weight(1f),
                                    aspectRatio = 16f / 9f,
                                    showProgress = false,
                                    showDuration = true,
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

@Composable
private fun HomeUserStatusPill(user: User?, onClick: () -> Unit) {
    if (user == null) return
    val (label, color) = when {
        user.isAdmin == true -> "管理员" to PwAccentGlow
        user.needsAccessRenew() -> "已过期" to PwDanger
        user.accessExpiringSoon() -> "剩余 ${user.accessDaysLeft ?: 0} 天" to PwWarning
        user.accessDaysLeft != null -> "会员 ${user.accessDaysLeft} 天" to PwSuccess
        else -> "永久会员" to PwAccentGlow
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
    empty: String,
    items: List<MediaItem>,
    imageOf: (MediaItem) -> String,
    onOpen: (Long) -> Unit
) {
    Column(Modifier.padding(top = 2.dp)) {
        SectionTitle(
            title = title,
            badge = if (items.isNotEmpty()) "${items.size}" else null
        )
        if (items.isEmpty()) {
            Text(
                empty,
                color = PwMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.mediaId() }) { item ->
                    PosterCard(
                        item = item,
                        imageUrl = imageOf(item),
                        width = 162.dp,
                        aspectRatio = 16f / 9f,
                        showProgress = true,
                        showDuration = true
                    ) {
                        onOpen(item.mediaId())
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTile(lib: LibraryItem, poster: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .width(152.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(PwPlaceholder)
                .border(
                    width = 0.85.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    shape = shape
                )
        ) {
            if (poster.isNotBlank()) {
                val app = LocalContext.current.applicationContext as PornWebApp
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(poster).crossfade(true).build(),
                    imageLoader = app.container.imageLoader,
                    contentDescription = lib.displayName(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0x99060810)
                            )
                        )
                    )
            )
            Text(
                text = "${lib.itemCount()} 部",
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(7.dp)
                    .clip(CircleShape)
                    .background(Color(0x990B0E17))
                    .border(0.65.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
            )
        }
        Text(
            text = lib.displayName(),
            style = MaterialTheme.typography.titleMedium,
            color = PwOnBg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp, start = 2.dp, end = 2.dp)
        )
    }
}
