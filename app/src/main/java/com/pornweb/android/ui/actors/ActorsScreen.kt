package com.pornweb.android.ui.actors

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.ActorItem
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidDockBottomPadding
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassSearchBar
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import com.pornweb.android.ui.theme.PwPlaceholder
import com.pornweb.android.ui.theme.PwSurfaceHigh
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActorsScreen(onOpenActor: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<ActorItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val screenHaze = remember { HazeState() }
    val pullState = rememberPullToRefreshState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 132.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(query, reloadKey) {
        val q = query.trim()
        if (reloadKey == 0 || q.isNotEmpty()) {
            delay(300)
        }
        loading = true
        error = null
        try {
            val resp = c.api.actors(search = q.ifBlank { null })
            items = resp.items.orEmpty()
        } catch (e: Exception) {
            error = c.parseError(e)
            items = emptyList()
        } finally {
            loading = false
            refreshing = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    reloadKey++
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
            when {
                loading && items.isEmpty() && !refreshing -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PwAccent)
                    }
                }
                error != null && items.isEmpty() -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = headerHeightDp + 16.dp, start = 16.dp, end = 16.dp)
                    ) {
                        LiquidGlassCard(accentGlow = PwDanger, modifier = Modifier.fillMaxWidth()) {
                            Text(error!!, color = PwDanger, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                items.isEmpty() && !loading -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = headerHeightDp + 16.dp, start = 16.dp, end = 16.dp)
                    ) {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                if (query.isBlank()) s.noActors else s.noMatchingActors,
                                color = PwMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = headerHeightDp + 12.dp,
                        bottom = LiquidDockBottomPadding + navBottom
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.displayName() }) { actor ->
                        ActorPosterCard(
                            actor = actor,
                            imageUrl = c.resolveActorPhoto(actor.posterUrl),
                            onClick = {
                                val name = actor.displayName()
                                if (name.isNotBlank()) onOpenActor(name)
                            }
                        )
                    }
                }
            }
        }

        LiquidGlassTopHeader(
            hazeState = screenHaze,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.tabActors, style = MaterialTheme.typography.headlineMedium)
                    if (items.isNotEmpty()) {
                        LiquidGlassBadge(text = s.countActors(items.size), accent = PwAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LiquidGlassSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = s.searchActorsPlaceholder
                )
            }
        }
    }
}

@Composable
fun ActorPosterCard(
    actor: ActorItem,
    imageUrl: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val loader = app.container.imageLoader
    val context = LocalContext.current
    val s = LocalAppStrings.current
    var loadFailed by remember(imageUrl) { mutableStateOf(false) }
    val showImage = imageUrl.isNotBlank() && !loadFailed
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(PwPlaceholder)
                .border(
                    width = 0.85.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (showImage) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    imageLoader = loader,
                    contentDescription = actor.displayName(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { loadFailed = true }
                )
            } else {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = PwMuted,
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .aspectRatio(1f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color(0x88060810)
                            )
                        )
                    )
            )
            Text(
                text = s.countItems(actor.workCount()),
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color(0x9E0B0E17))
                    .border(0.65.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Text(
            text = actor.displayName(),
            style = MaterialTheme.typography.titleMedium,
            color = PwOnBg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}
