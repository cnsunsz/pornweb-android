package com.pornweb.android.ui.library

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.FolderItem
import com.pornweb.android.data.LibraryItem
import com.pornweb.android.data.MediaItem
import com.pornweb.android.ui.components.PosterGridCard
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidDockBottomPadding
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassDropdownMenu
import com.pornweb.android.ui.theme.LiquidGlassPillChip
import com.pornweb.android.ui.theme.LiquidGlassSegmentedControl
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwSurfaceHigh
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(initialFolder: String?, onOpenMedia: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    val librarySortOptions = remember(s) {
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
    var refreshing by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf("newest") }
    var genre by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf(initialFolder.orEmpty()) }
    var genres by remember { mutableStateOf<List<String>>(emptyList()) }
    var folders by remember { mutableStateOf<List<FolderItem>>(emptyList()) }
    var libraries by remember { mutableStateOf<List<LibraryItem>>(emptyList()) }
    var genreMenu by remember { mutableStateOf(false) }
    var folderMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val screenHaze = remember { HazeState() }
    val pullState = rememberPullToRefreshState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 168.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val pageSize = 20

    suspend fun fetch(reset: Boolean) {
        val nextPage = if (reset) 1 else page + 1
        if (!reset && items.size >= total && total > 0) return
        loading = true
        error = null
        try {
            val resp = c.api.mediaList(
                page = nextPage,
                pageSize = pageSize,
                genre = genre.ifBlank { null },
                folder = folder.ifBlank { null },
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

    suspend fun loadMeta() {
        coroutineScope {
            val g = async { try { c.parseStringList(c.api.genres()) } catch (_: Exception) { emptyList() } }
            val f = async { try { c.parseFolders(c.api.folders()) } catch (_: Exception) { emptyList() } }
            val l = async { try { c.parseLibraries(c.api.libraries()) } catch (_: Exception) { emptyList() } }
            genres = g.await()
            folders = f.await()
            libraries = l.await()
        }
    }

    LaunchedEffect(initialFolder) {
        val next = initialFolder.orEmpty()
        if (next != folder) {
            folder = next
        }
    }

    LaunchedEffect(Unit) {
        refreshing = true
        try {
            fetch(true)
            loadMeta()
        } finally {
            refreshing = false
        }
    }

    LaunchedEffect(Unit) {
        c.libraryRefresh.collectLatest {
            fetch(true)
            loadMeta()
        }
    }

    LaunchedEffect(Unit) {
        c.mediaUpdated.collectLatest { updatedId ->
            if (items.any { it.mediaId() == updatedId }) {
                try {
                    val fresh = c.api.detail(updatedId)
                    items = items.map { if (it.mediaId() == updatedId) fresh else it }
                } catch (_: Exception) {
                }
            }
        }
    }

    LaunchedEffect(sort, genre, folder) {
        if (!refreshing) {
            fetch(true)
        }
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

    val genreOptions = remember(genres, s) {
        listOf("" to s.allGenres) + genres.map { it to it }
    }
    val folderOptions = remember(libraries, folders, s) {
        buildList {
            add("" to s.allFolders)
            libraries.forEach { lib ->
                val p = lib.path.orEmpty()
                if (p.isNotBlank()) add(p to lib.displayName())
            }
            folders.forEach { f ->
                val p = f.folderPath()
                if (p.isNotBlank() && none { it.first == p }) {
                    add(p to f.displayName())
                }
            }
        }
    }
    val folderLabel = remember(folder, folderOptions, s) {
        if (folder.isBlank()) s.folder
        else folderOptions.firstOrNull { it.first == folder }?.second
            ?: folder.substringAfterLast('/').ifBlank { folder }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    try {
                        fetch(true)
                        loadMeta()
                    } finally {
                        refreshing = false
                    }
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
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                state = gridState,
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
                if (error != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LiquidGlassCard(accentGlow = PwDanger) {
                            Text(error!!, color = PwDanger, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (items.isEmpty() && !loading && !refreshing && error == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LiquidGlassCard(modifier = Modifier.padding(top = 12.dp)) {
                            Text(s.noMatchingMedia, color = PwMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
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

        // Floating Liquid Glass Header with Sliding Sort Tabs + Filter Pills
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
                    Text(s.tabLibrary, style = MaterialTheme.typography.headlineMedium)
                    if (total > 0) {
                        LiquidGlassBadge(text = s.countItems(total), accent = PwAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                // iOS 26/27 sliding Liquid Glass sort segmented tabs
                LiquidGlassSegmentedControl(
                    options = librarySortOptions,
                    selected = sort,
                    onSelect = { sort = it }
                )
                Spacer(Modifier.height(10.dp))
                // Frosted filter pill chips row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        LiquidGlassPillChip(
                            label = genre.ifBlank { s.genre },
                            selected = genre.isNotBlank(),
                            leadingIcon = Icons.Outlined.Category,
                            showDropdownArrow = true,
                            onClick = { genreMenu = true }
                        )
                        LiquidGlassDropdownMenu(
                            expanded = genreMenu,
                            onDismissRequest = { genreMenu = false },
                            items = genreOptions,
                            selected = genre,
                            onSelect = { genre = it }
                        )
                    }
                    Box {
                        LiquidGlassPillChip(
                            label = folderLabel,
                            selected = folder.isNotBlank(),
                            leadingIcon = Icons.Outlined.Folder,
                            showDropdownArrow = true,
                            onClick = { folderMenu = true }
                        )
                        LiquidGlassDropdownMenu(
                            expanded = folderMenu,
                            onDismissRequest = { folderMenu = false },
                            items = folderOptions,
                            selected = folder,
                            onSelect = { folder = it }
                        )
                    }
                    if (genre.isNotBlank() || folder.isNotBlank()) {
                        LiquidGlassPillChip(
                            label = s.reset,
                            selected = false,
                            leadingIcon = Icons.Rounded.Close,
                            onClick = {
                                genre = ""
                                folder = ""
                            }
                        )
                    }
                }
            }
        }
    }
}
