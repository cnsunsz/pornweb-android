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
                SettingGroupTitle("默认倍速")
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

                SettingGroupTitle("长按倍速", "按住画面临时加速；松开恢复")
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

                SettingGroupTitle("跳过间隔", "双击画面或点击底栏快退/快进按钮")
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

                SettingGroupTitle("横向滑动灵敏度", "滑过整屏大约跳过的秒数")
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

                SettingGroupTitle("控制栏自动隐藏")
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
                SwitchRow("启用三分区双击（左退 / 中暂停 / 右进）", doubleTap) {
                    doubleTap = it
                    prefs.doubleTapSeek = it
                }
                LiquidGlassDivider()
                SwitchRow("左侧长按倒退（右侧长按加速）", leftRewind) {
                    leftRewind = it
                    prefs.leftLongPressRewind = it
                }
                LiquidGlassDivider()
                SwitchRow("记住上次播放倍速", rememberSpeed) {
                    rememberSpeed = it
                    prefs.rememberSpeed = it
                }
                LiquidGlassDivider()
                SwitchRow("分集播完自动连播下一集", continuousNext) {
                    continuousNext = it
                    prefs.continuousPlayNextPart = it
                }
                LiquidGlassDivider()
                SwitchRow("进度条右侧显示剩余时长", showRemaining) {
                    showRemaining = it
                    prefs.showRemainingTime = it
                }
                LiquidGlassDivider()
                SwitchRow("打开播放器时优先横屏", startLandscape) {
                    startLandscape = it
                    prefs.startLandscape = it
                }
                LiquidGlassDivider()
                SwitchRow("有进度时自动续播", resumeOnOpen) {
                    resumeOnOpen = it
                    prefs.resumeOnOpen = it
                }
            }

            // Hints Card
            LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    "提示：左侧上下滑动调节亮度，音量请使用手机物理音量键调节（防止误触）；左右滑动快进/快退，双指缩放画面。",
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
                    Text("播放设置", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "对齐 VidHub / MX Player / Emby",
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
