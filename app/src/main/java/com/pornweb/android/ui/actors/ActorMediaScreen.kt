package com.pornweb.android.ui.actors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.MediaItem
import com.pornweb.android.ui.components.PosterGridCard
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidGlassBackButton
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassSegmentedControl
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun ActorMediaScreen(
    name: String,
    onBack: () -> Unit,
    onOpenMedia: (Long) -> Unit
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    val actorSortOptions = remember(s) {
        listOf(
            "newest" to s.sortNewest,
            "title" to s.sortTitle,
            "rating" to s.sortRating,
            "year" to s.sortYear
        )
    }
    var items by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf("newest") }
    var error by remember { mutableStateOf<String?>(null) }
    val gridState = rememberLazyGridState()
    val screenHaze = remember { HazeState() }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 132.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val pageSize = 20

    suspend fun fetch(reset: Boolean) {
        val nextPage = if (reset) 1 else page + 1
        if (!reset && items.size >= total && total > 0) return
        loading = true
        error = null
        try {
            val resp = c.api.actorMedia(
                name = name,
                page = nextPage,
                pageSize = pageSize,
                sort = sort
            )
            val list = resp.items.orEmpty()
            total = resp.total ?: list.size
            page = nextPage
            items = if (reset) list else items + list
        } catch (e: Exception) {
            error = c.parseError(e)
            if (reset) items = emptyList()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(name, sort) {
        fetch(true)
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= items.size - 4 && items.size < total && !loading
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) fetch(false)
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = screenHaze)
        ) {
            when {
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
                items.isEmpty() && loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PwAccent)
                    }
                }
                items.isEmpty() && !loading -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = headerHeightDp + 16.dp, start = 16.dp, end = 16.dp)
                    ) {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(s.noWorks, color = PwMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    state = gridState,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = headerHeightDp + 12.dp,
                        bottom = navBottom + 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.mediaId() }) { item ->
                        PosterGridCard(item = item, imageUrl = c.resolveImage(item)) {
                            onOpenMedia(item.mediaId())
                        }
                    }
                    if (loading && items.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PwAccent)
                            }
                        }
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassBackButton(onClick = onBack)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (total > 0) {
                        Spacer(Modifier.width(8.dp))
                        LiquidGlassBadge(text = s.countItems(total), accent = PwAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LiquidGlassSegmentedControl(
                    options = actorSortOptions,
                    selected = sort,
                    onSelect = { sort = it }
                )
            }
        }
    }
}
