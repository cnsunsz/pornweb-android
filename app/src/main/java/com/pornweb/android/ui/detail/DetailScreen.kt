package com.pornweb.android.ui.detail

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.AppContainer
import com.pornweb.android.data.MediaItem
import com.pornweb.android.ui.components.AccessExpiredErrorPanel
import com.pornweb.android.ui.components.AccessRenewDialog
import com.pornweb.android.ui.components.UsdtRenewDialog
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidGlassBackButton
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassButton
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassPillChip
import com.pornweb.android.ui.theme.LiquidGlassSecondaryButton
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
import com.pornweb.android.ui.theme.PwBg
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import com.pornweb.android.ui.theme.PwPlaceholder
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    id: Long,
    onBack: () -> Unit,
    onPlay: (id: Long, part: Int, resume: Boolean) -> Unit,
    onOpenActor: (String) -> Unit = {}
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    var item by remember { mutableStateOf<MediaItem?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var part by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var snackMsg by remember { mutableStateOf<String?>(null) }
    var showRenew by remember { mutableStateOf(false) }
    var showUsdtRenew by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val screenHaze = remember { HazeState() }

    suspend fun silentRefresh() {
        try {
            val d = c.api.detail(id)
            item = d
            if (d.progressPart != null) part = d.progressPart
            error = null
        } catch (_: Exception) {
        }
    }

    if (showRenew) {
        AccessRenewDialog(
            onDismiss = { showRenew = false },
            onActivated = {
                scope.launch {
                    c.refreshCurrentUser()
                    c.notifyLibraryRefresh()
                    loading = true
                    error = null
                    try {
                        val d = c.api.detail(id)
                        item = d
                        part = d.progressPart ?: 0
                    } catch (e: Exception) {
                        error = c.parseError(e)
                    } finally {
                        loading = false
                    }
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
                    loading = true
                    error = null
                    try {
                        val d = c.api.detail(id)
                        item = d
                        part = d.progressPart ?: 0
                    } catch (e: Exception) {
                        error = c.parseError(e)
                    } finally {
                        loading = false
                    }
                }
            }
        )
    }

    LaunchedEffect(snackMsg) {
        if (snackMsg != null) {
            delay(2500)
            snackMsg = null
        }
    }

    LaunchedEffect(id) {
        loading = true
        error = null
        try {
            val d = c.api.detail(id)
            item = d
            part = d.progressPart ?: 0
        } catch (e: Exception) {
            error = c.parseError(e)
        } finally {
            loading = false
        }
    }

    LaunchedEffect(id) {
        c.mediaUpdated.collectLatest { updatedId ->
            if (updatedId == id) silentRefresh()
        }
    }

    DisposableEffect(lifecycleOwner, id) {
        var firstResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (firstResume) {
                    firstResume = false
                } else {
                    scope.launch { silentRefresh() }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val media = item
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = screenHaze)
        ) {
            when {
                loading -> CircularProgressIndicator(
                    color = PwAccent,
                    modifier = Modifier.align(Alignment.Center)
                )
                error != null -> {
                    if (c.isAccessExpiredDetail(error)) {
                        AccessExpiredErrorPanel(
                            message = error!!,
                            onRenew = { showRenew = true },
                            onUsdtRenew = { showUsdtRenew = true },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LiquidGlassCard(
                            accentGlow = PwDanger,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp)
                        ) {
                            Text(error!!, color = PwDanger, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                media != null -> {
                    val fanart = c.resolveImage(media, "fanart")
                    val poster = c.resolveImage(media, "poster")
                    val progress = media.progress ?: 0.0
                    val extras = media.extraFileList()
                    val canResume = progress > 5 && (media.duration ?: 0.0).let { d -> d <= 0 || progress < d * 0.95 }
                    val posterShape = RoundedCornerShape(16.dp)

                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                    ) {
                        // Full-bleed hero fanart behind status bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(276.dp)
                                .background(PwPlaceholder)
                        ) {
                            if (fanart.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current).data(fanart).crossfade(true).build(),
                                    imageLoader = c.imageLoader,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            // Top status readability vignette
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x9906070B), Color.Transparent)
                                        )
                                    )
                            )
                            // Bottom seamless dissolve into obsidian canvas
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Transparent,
                                                0.45f to Color(0x3306070B),
                                                0.82f to Color(0xCC06070B),
                                                1.0f to PwBg
                                            )
                                        )
                                    )
                            )
                        }

                        // Poster + Title Header overlapping bottom of hero backdrop
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-44).dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                Modifier
                                    .width(118.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(posterShape)
                                    .background(PwPlaceholder)
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.42f),
                                                Color.White.copy(alpha = 0.10f),
                                                Color.White.copy(alpha = 0.24f)
                                            )
                                        ),
                                        shape = posterShape
                                    )
                            ) {
                                if (poster.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current).data(poster).crossfade(true).build(),
                                        imageLoader = c.imageLoader,
                                        contentDescription = media.displayTitle(),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(
                                Modifier
                                    .padding(start = 14.dp, bottom = 4.dp)
                                    .weight(1f)
                            ) {
                                Text(
                                    media.displayTitle(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!media.originalTitle.isNullOrBlank() && media.originalTitle != media.title) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        media.originalTitle,
                                        color = PwMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    media.category?.let {
                                        LiquidGlassBadge(text = if (it == "tvshow") s.tvShow else s.movie)
                                    }
                                }
                            }
                        }

                        // Action Controls & Content Stack
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = (-26).dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Primary Play / Resume CTA + Secondary Glass Actions
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LiquidGlassButton(
                                    onClick = { onPlay(media.mediaId(), part, canResume) },
                                    height = 50.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (canResume) s.resumePlayAt(formatTime(progress)) else s.playNow,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (canResume) {
                                        LiquidGlassSecondaryButton(
                                            onClick = { onPlay(media.mediaId(), part, false) },
                                            height = 44.dp,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Default.Replay,
                                                contentDescription = null,
                                                tint = PwOnBg,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(s.playFromStart, color = PwOnBg, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    LiquidGlassSecondaryButton(
                                        onClick = {
                                            try {
                                                c.openExternalPlayer(context, media.mediaId(), part, media.displayTitle())
                                            } catch (_: ActivityNotFoundException) {
                                                snackMsg = s.noExternalPlayer
                                            }
                                        },
                                        height = 44.dp,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Default.OpenInNew,
                                            contentDescription = null,
                                            tint = PwOnBg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.externalPlayer, color = PwOnBg, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                if (snackMsg != null) {
                                    Text(
                                        snackMsg!!,
                                        color = PwDanger,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }
                            }

                            // Multi-part episode selector pills
                            if (extras.size > 1) {
                                LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Text(
                                        s.episodes,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        extras.forEachIndexed { i, extra ->
                                            LiquidGlassPillChip(
                                                label = extra.label ?: s.episodeN(i + 1),
                                                selected = part == i,
                                                onClick = { part = i }
                                            )
                                        }
                                    }
                                }
                            }

                            // Metadata & Synopsis Glass Card
                            if (!media.genre.isNullOrBlank() || !media.director.isNullOrBlank() || !media.plot.isNullOrBlank()) {
                                LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    if (!media.genre.isNullOrBlank()) {
                                        val tags = media.genre.split(",", "，", "/", "·")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                        if (tags.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                tags.forEach { tag ->
                                                    LiquidGlassBadge(text = tag)
                                                }
                                            }
                                            Spacer(Modifier.height(10.dp))
                                        }
                                    }
                                    if (!media.director.isNullOrBlank()) {
                                        Text(
                                            s.directorPrefix(media.director),
                                            color = PwMuted,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    if (!media.plot.isNullOrBlank()) {
                                        Text(
                                            s.synopsis,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PwOnBg
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            media.plot,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PwOnBg.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }

                            // Cast horizontal row
                            val cast = media.parsedCast()
                            if (cast.isNotEmpty()) {
                                Column {
                                    Text(
                                        s.cast,
                                        style = MaterialTheme.typography.titleLarge,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(cast, key = { it }) { actorName ->
                                            CastAvatarItem(
                                                name = actorName,
                                                container = c,
                                                onClick = { onOpenActor(actorName) }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // Floating Circular Liquid Glass Back Button over Hero Fanart
        LiquidGlassBackButton(
            onClick = onBack,
            hazeState = screenHaze,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 10.dp)
        )
    }
}

@Composable
private fun CastAvatarItem(
    name: String,
    container: AppContainer,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val photoUrl = remember(name) { container.actorPhotoUrl(name) }
    val avatarSize = 78.dp
    Column(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(PwPlaceholder)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.22f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (photoUrl.isBlank()) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = PwMuted,
                    modifier = Modifier.size(34.dp)
                )
            } else {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(photoUrl)
                        .crossfade(true)
                        .build(),
                    imageLoader = container.imageLoader,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = PwMuted,
                            modifier = Modifier.size(34.dp)
                        )
                    },
                    error = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = PwMuted,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                )
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = PwOnBg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )
    }
}

private fun formatTime(seconds: Double): String {
    val s = seconds.toInt().coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
