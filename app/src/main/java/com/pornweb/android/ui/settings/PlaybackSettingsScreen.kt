package com.pornweb.android.ui.settings

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pornweb.android.PornWebApp
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidGlassBackButton
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassDivider
import com.pornweb.android.ui.theme.LiquidGlassPillChip
import com.pornweb.android.ui.theme.LiquidGlassSwitch
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun PlaybackSettingsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val prefs = app.container.playerPrefs
    val s = LocalAppStrings.current

    var defaultSpeed by remember { mutableFloatStateOf(prefs.defaultSpeed) }
    var longPressSpeed by remember { mutableFloatStateOf(prefs.longPressSpeed) }
    var skipSeconds by remember { mutableIntStateOf(prefs.skipSeconds) }
    var swipeSeek by remember { mutableIntStateOf(prefs.swipeSeekSeconds) }
    var startLandscape by remember { mutableStateOf(prefs.startLandscape) }
    var doubleTap by remember { mutableStateOf(prefs.doubleTapSeek) }
    var leftRewind by remember { mutableStateOf(prefs.leftLongPressRewind) }
    var resumeOnOpen by remember { mutableStateOf(prefs.resumeOnOpen) }
    var autoHideSec by remember { mutableIntStateOf((prefs.autoHideControlsMs / 1000).coerceIn(1, 30)) }
    var showRemaining by remember { mutableStateOf(prefs.showRemainingTime) }
    var rememberSpeed by remember { mutableStateOf(prefs.rememberSpeed) }
    var continuousNext by remember { mutableStateOf(prefs.continuousPlayNextPart) }

    val screenHaze = remember { HazeState() }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 84.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = screenHaze)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = headerHeightDp + 12.dp,
                    bottom = navBottom + 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Speed & Seek Pill Controls Card
            LiquidGlassCard {
                SettingGroupTitle(s.defaultSpeed)
                ChipRow(
                    options = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f),
                    selected = defaultSpeed,
                    label = { if (it == 1.0f) "1.0x" else "${it}x" }
                ) {
                    defaultSpeed = it
                    prefs.defaultSpeed = it
                    if (!prefs.rememberSpeed) prefs.lastSpeed = it
                }

                Spacer(Modifier.height(14.dp))
                LiquidGlassDivider()
                Spacer(Modifier.height(14.dp))

                SettingGroupTitle(s.longPressSpeed, s.longPressSpeedHint)
                ChipRow(
                    options = listOf(2.0f, 3.0f, 4.0f),
                    selected = longPressSpeed,
                    label = { "${it.toInt()}x" }
                ) {
                    longPressSpeed = it
                    prefs.longPressSpeed = it
                }

                Spacer(Modifier.height(14.dp))
                LiquidGlassDivider()
                Spacer(Modifier.height(14.dp))

                SettingGroupTitle(s.skipInterval, s.skipIntervalHint)
                ChipRow(
                    options = listOf(5, 10, 15, 30),
                    selected = skipSeconds,
                    label = { "${it}s" }
                ) {
                    skipSeconds = it
                    prefs.skipSeconds = it
                }

                Spacer(Modifier.height(14.dp))
                LiquidGlassDivider()
                Spacer(Modifier.height(14.dp))

                SettingGroupTitle(s.horizontalSeekSensitivity, s.horizontalSeekHint)
                ChipRow(
                    options = listOf(60, 90, 120, 180),
                    selected = swipeSeek,
                    label = { "${it}s" }
                ) {
                    swipeSeek = it
                    prefs.swipeSeekSeconds = it
                }

                Spacer(Modifier.height(14.dp))
                LiquidGlassDivider()
                Spacer(Modifier.height(14.dp))

                SettingGroupTitle(s.controlsAutoHide)
                ChipRow(
                    options = listOf(2, 3, 4, 5, 8, 10),
                    selected = autoHideSec,
                    label = { "${it}s" }
                ) {
                    autoHideSec = it
                    prefs.autoHideControlsMs = it * 1000
                }
            }

            // Gestures & Playback Toggles Grouped Card
            LiquidGlassCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                SwitchRow(s.toggleTripleTap, doubleTap) {
                    doubleTap = it
                    prefs.doubleTapSeek = it
                }
                LiquidGlassDivider()
                SwitchRow(s.toggleLeftRewind, leftRewind) {
                    leftRewind = it
                    prefs.leftLongPressRewind = it
                }
                LiquidGlassDivider()
                SwitchRow(s.toggleRememberSpeed, rememberSpeed) {
                    rememberSpeed = it
                    prefs.rememberSpeed = it
                }
                LiquidGlassDivider()
                SwitchRow(s.toggleContinuousNext, continuousNext) {
                    continuousNext = it
                    prefs.continuousPlayNextPart = it
                }
                LiquidGlassDivider()
                SwitchRow(s.toggleShowRemaining, showRemaining) {
                    showRemaining = it
                    prefs.showRemainingTime = it
                }
                LiquidGlassDivider()
                SwitchRow(s.toggleStartLandscape, startLandscape) {
                    startLandscape = it
                    prefs.startLandscape = it
                }
                LiquidGlassDivider()
                SwitchRow(s.toggleResumeOnOpen, resumeOnOpen) {
                    resumeOnOpen = it
                    prefs.resumeOnOpen = it
                }
            }

            // Hints Card
            LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    s.playbackGestureHint,
                    color = PwMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        LiquidGlassTopHeader(
            hazeState = screenHaze,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassBackButton(onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(s.playbackSettings, style = MaterialTheme.typography.titleLarge)
                    Text(
                        s.playbackAlignedHint,
                        color = PwMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingGroupTitle(text: String, subtitle: String? = null) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = PwOnBg)
    if (subtitle != null) {
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = PwMuted, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
            LiquidGlassPillChip(
                label = label(opt),
                selected = opt == selected,
                onClick = { onSelect(opt) }
            )
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium,
            color = PwOnBg,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        LiquidGlassSwitch(checked = checked, onCheckedChange = onChange)
    }
}
