package com.pornweb.android.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.MediaItem
import com.pornweb.android.ui.components.PosterGridCard
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidDockBottomPadding
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassSearchBar
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(onOpenMedia: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val screenHaze = remember { HazeState() }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 132.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isEmpty()) {
            items = emptyList()
            error = null
            return@LaunchedEffect
        }
        delay(300)
        loading = true
        error = null
        try {
            items = c.api.mediaList(page = 1, pageSize = 40, search = q, sort = "newest").items.orEmpty()
        } catch (e: Exception) {
            error = c.parseError(e)
            items = emptyList()
        } finally {
            loading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = screenHaze)
        ) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PwAccent)
                }
                error != null -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = headerHeightDp + 16.dp, start = 16.dp, end = 16.dp)
                ) {
                    LiquidGlassCard(accentGlow = PwDanger, modifier = Modifier.fillMaxWidth()) {
                        Text(error!!, color = PwDanger, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                query.isBlank() -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = headerHeightDp,
                            bottom = LiquidDockBottomPadding + navBottom,
                            start = 24.dp,
                            end = 24.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                PwAccent.copy(alpha = 0.28f),
                                                Color.White.copy(alpha = 0.06f)
                                            )
                                        )
                                    )
                                    .border(0.9.dp, PwAccentGlow.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = PwAccentGlow,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(s.exploreLibraryTitle, style = MaterialTheme.typography.titleLarge, color = PwOnBg)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                s.exploreLibrarySubtitle,
                                color = PwMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                items.isEmpty() -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = headerHeightDp + 16.dp, start = 16.dp, end = 16.dp)
                ) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(s.noSearchResults, color = PwMuted, style = MaterialTheme.typography.bodyMedium)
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
                    items(items, key = { it.mediaId() }) { item ->
                        PosterGridCard(item = item, imageUrl = c.resolveImage(item)) {
                            onOpenMedia(item.mediaId())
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.tabSearch, style = MaterialTheme.typography.headlineMedium)
                    if (query.isNotBlank() && items.isNotEmpty()) {
                        LiquidGlassBadge(text = s.countResults(items.size), accent = PwAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LiquidGlassSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = s.searchMediaPlaceholder
                )
            }
        }
    }
}
