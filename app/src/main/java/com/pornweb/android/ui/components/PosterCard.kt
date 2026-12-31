package com.pornweb.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.MediaItem
import com.pornweb.android.ui.i18n.AppStrings
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import com.pornweb.android.ui.theme.PwPlaceholder
import kotlin.math.floor

fun formatMediaDuration(seconds: Double?): String? {
    if (seconds == null || seconds <= 0.0) return null
    val total = floor(seconds).toLong().coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatRemainingLabel(item: MediaItem, s: AppStrings): String? {
    val dur = item.duration ?: return null
    val pos = item.progress ?: return null
    if (dur <= 0.0 || pos <= 0.0) return null
    val remSec = (dur - pos).coerceAtLeast(0.0)
    val remMin = floor(remSec / 60.0).toInt()
    return when {
        remMin >= 60 -> s.remainingHoursMins(remMin / 60, remMin % 60)
        remMin >= 1 -> s.remainingMins(remMin)
        else -> s.almostDone
    }
}

@Composable
fun DurationBadge(durationSeconds: Double?, modifier: Modifier = Modifier) {
    val text = formatMediaDuration(durationSeconds) ?: return
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.95f),
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xA80A0D16))
            .border(0.65.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
fun RatingPillBadge(rating: Double?, modifier: Modifier = Modifier) {
    if (rating == null || rating <= 0.0) return
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xAD0A0D16))
            .border(0.65.dp, PwAccentGlow.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = PwAccentGlow,
            modifier = Modifier.size(10.dp)
        )
        Text(
            text = "%.1f".format(rating),
            color = Color.White.copy(alpha = 0.96f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GlassProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val clamped = progress.coerceIn(0.02f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.5.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.24f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(PwAccent, PwAccentGlow)
                    )
                )
        )
    }
}

private val PosterRimBrush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.30f),
        Color.White.copy(alpha = 0.07f),
        Color.White.copy(alpha = 0.16f)
    )
)

private val PosterBottomVignette = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color.Transparent,
        Color(0xAA060810)
    )
)

/**
 * Emby / Plex style landscape Continue Watching card:
 * 16:9 widescreen fanart, frosted Play orb, remaining time badge, glowing progress bar.
 */
@Composable
fun ContinueWatchingCard(
    item: MediaItem,
    imageUrl: String,
    modifier: Modifier = Modifier,
    width: Dp = 226.dp,
    onClick: () -> Unit
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val loader = app.container.imageLoader
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val shape = RoundedCornerShape(16.dp)
    val ratio = item.progressRatio()
    val remaining = formatRemainingLabel(item, s)
    var isPortraitImage by remember(imageUrl) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(width)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(PwPlaceholder)
                .border(0.9.dp, PosterRimBrush, shape)
        ) {
            if (imageUrl.isNotBlank()) {
                val req = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build()
                if (isPortraitImage) {
                    AsyncImage(
                        model = req,
                        imageLoader = loader,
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
                    imageLoader = loader,
                    contentDescription = item.displayTitle(),
                    contentScale = if (isPortraitImage) ContentScale.Fit else ContentScale.Crop,
                    onSuccess = { state ->
                        val s = state.painter.intrinsicSize
                        if (s.width > 0f && s.height > 0f) {
                            isPortraitImage = s.height > s.width * 1.05f
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0x26060810),
                                0.45f to Color.Transparent,
                                1.0f to Color(0xCC060810)
                            )
                        )
                    )
            )
            // Center-bottom-left frosted Play orb (Emby / Plex resume cue)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0x880B0F1A))
                    .border(
                        width = 0.9.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.58f),
                                Color.White.copy(alpha = 0.16f)
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "继续播放",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (remaining != null) {
                Text(
                    text = remaining,
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(CircleShape)
                        .background(Color(0x9E0A0D16))
                        .border(0.65.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                )
            }
            DurationBadge(
                durationSeconds = item.duration,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = if (ratio > 0f) 12.dp else 7.dp)
            )
            if (ratio > 0f) {
                GlassProgressBar(
                    progress = ratio,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
        Text(
            text = item.displayTitle(),
            style = MaterialTheme.typography.titleMedium,
            color = PwOnBg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp, start = 2.dp, end = 2.dp)
        )
        val sub = buildList {
            item.year?.takeIf { it > 0 }?.let { add(it.toString()) }
            if (ratio > 0f) add(s.watchedPercent((ratio * 100).toInt()))
        }.joinToString(" · ")
        if (sub.isNotEmpty()) {
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = PwMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp, start = 2.dp, end = 2.dp)
            )
        }
    }
}

@Composable
fun PosterCard(
    item: MediaItem,
    imageUrl: String,
    modifier: Modifier = Modifier,
    width: Dp = 120.dp,
    aspectRatio: Float = 2f / 3f,
    showProgress: Boolean = true,
    showDuration: Boolean = false,
    showRating: Boolean = true,
    onClick: () -> Unit
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val loader = app.container.imageLoader
    val context = LocalContext.current
    val shape = RoundedCornerShape(14.dp)
    val ratio = item.progressRatio()
    Column(
        modifier = modifier
            .width(width)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(shape)
                .background(PwPlaceholder)
                .border(0.85.dp, PosterRimBrush, shape)
        ) {
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    imageLoader = loader,
                    contentDescription = item.displayTitle(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PosterBottomVignette)
            )
            if (showRating) {
                RatingPillBadge(
                    rating = item.rating,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
            if (showDuration) {
                DurationBadge(
                    durationSeconds = item.duration,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 6.dp,
                            bottom = if (showProgress && ratio > 0f) 11.dp else 6.dp
                        )
                )
            }
            if (showProgress && ratio > 0f) {
                GlassProgressBar(
                    progress = ratio,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                )
            }
        }
        Text(
            text = item.displayTitle(),
            style = MaterialTheme.typography.titleMedium,
            color = PwOnBg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp, start = 2.dp, end = 2.dp)
        )
        if (item.year != null && item.year > 0) {
            Text(
                text = item.year.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = PwMuted,
                modifier = Modifier.padding(top = 1.dp, start = 2.dp, end = 2.dp)
            )
        }
    }
}

@Composable
fun PosterGridCard(
    item: MediaItem,
    imageUrl: String,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 2f / 3f,
    showProgress: Boolean = true,
    showDuration: Boolean = true,
    showRating: Boolean = true,
    showYear: Boolean = true,
    titleMaxLines: Int = 2,
    onClick: () -> Unit
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val loader = app.container.imageLoader
    val context = LocalContext.current
    val shape = RoundedCornerShape(14.dp)
    val ratio = item.progressRatio()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(shape)
                .background(PwPlaceholder)
                .border(0.85.dp, PosterRimBrush, shape)
        ) {
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    imageLoader = loader,
                    contentDescription = item.displayTitle(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PosterBottomVignette)
            )
            if (showRating) {
                RatingPillBadge(
                    rating = item.rating,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
            if (showDuration) {
                DurationBadge(
                    durationSeconds = item.duration,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 5.dp,
                            bottom = if (showProgress && ratio > 0f) 10.dp else 5.dp
                        )
                )
            }
            if (showProgress && ratio > 0f) {
                GlassProgressBar(
                    progress = ratio,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                )
            }
        }
        Text(
            text = item.displayTitle(),
            style = MaterialTheme.typography.titleMedium,
            color = PwOnBg,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
        if (showYear && item.year != null && item.year > 0) {
            Text(
                text = item.year.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = PwMuted,
                maxLines = 1,
                modifier = Modifier.padding(top = 1.dp, start = 2.dp, end = 2.dp)
            )
        }
    }
}
