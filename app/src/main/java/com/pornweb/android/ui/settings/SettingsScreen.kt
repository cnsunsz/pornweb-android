package com.pornweb.android.ui.settings

import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.annotation.ExperimentalCoilApi
import com.pornweb.android.BuildConfig
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.AppLanguage
import com.pornweb.android.data.AppUpdateInfo
import com.pornweb.android.data.MediaItem
import com.pornweb.android.data.PasswordChangeRequest
import com.pornweb.android.data.PaymentOrderStatusResponse
import com.pornweb.android.data.User
import com.pornweb.android.ui.components.AccessRenewDialog
import com.pornweb.android.ui.components.AppUpdateDialog
import com.pornweb.android.ui.components.ContinueWatchingCard
import com.pornweb.android.ui.components.UpdateOptionsDialog
import com.pornweb.android.ui.components.UsdtRenewDialog
import com.pornweb.android.ui.i18n.AppStrings
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.i18n.nativeLanguageName
import com.pornweb.android.ui.theme.LiquidDockBottomPadding
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassButton
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassDialog
import com.pornweb.android.ui.theme.LiquidGlassDivider
import com.pornweb.android.ui.theme.LiquidGlassIconButton
import com.pornweb.android.ui.theme.LiquidGlassSecondaryButton
import com.pornweb.android.ui.theme.LiquidGlassTextField
import com.pornweb.android.ui.theme.LiquidGlassTopHeader
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import com.pornweb.android.ui.theme.PwSuccess
import com.pornweb.android.ui.theme.PwSurfaceHigh
import com.pornweb.android.ui.theme.PwWarning
import com.pornweb.android.ui.theme.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(
    onLoggedOut: () -> Unit,
    onEditServer: () -> Unit,
    onPlaybackSettings: () -> Unit = {},
    onOpenMedia: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    val user by c.tokenStore.userFlow.collectAsState()
    val selectedLang by c.languageStore.languageFlow.collectAsState()
    val detectedUpdate by c.appUpdater.availableUpdate.collectAsState()
    val prefs = c.playerPrefs

    var historyItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var refreshing by remember { mutableStateOf(false) }

    var showRenew by remember { mutableStateOf(false) }
    var showUsdtRenew by remember { mutableStateOf(false) }
    var showOrders by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showUpdateOptions by remember { mutableStateOf(false) }
    var manualUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var autoCheckEnabledSnap by remember { mutableStateOf(c.appUpdater.autoCheckEnabled) }

    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val screenHaze = remember { HazeState() }
    val pullState = rememberPullToRefreshState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val headerHeightDp = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 76.dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    suspend fun loadAll() {
        coroutineScope {
            launch { c.refreshCurrentUser() }
            val hist = async {
                try { c.api.continueWatching().items.orEmpty() } catch (_: Exception) { emptyList() }
            }
            val bytes = async { computeImageCacheBytes(context) }
            historyItems = hist.await()
            cacheBytes = bytes.await()
        }
    }

    fun clearImageCache() {
        scope.launch {
            withContext(Dispatchers.IO) {
                try { c.imageLoader.memoryCache?.clear() } catch (_: Exception) {}
                try { c.imageLoader.diskCache?.clear() } catch (_: Exception) {}
                try { File(context.cacheDir, "image_cache").deleteRecursively() } catch (_: Exception) {}
            }
            cacheBytes = computeImageCacheBytes(context)
            Toast.makeText(context, s.cacheClearedToast, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        loadAll()
    }

    LaunchedEffect(Unit) {
        c.mediaUpdated.collectLatest {
            try {
                historyItems = c.api.continueWatching().items.orEmpty()
            } catch (_: Exception) {
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { loadAll() }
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
                }
            }
        )
    }

    if (showOrders) {
        MyOrdersDialog(onDismiss = { showOrders = false })
    }

    if (showChangePassword) {
        ChangePasswordDialog(onDismiss = { showChangePassword = false })
    }

    if (showDeleteAccount) {
        DeleteAccountConfirmDialog(
            onDismiss = { showDeleteAccount = false },
            onDeleted = {
                c.tokenStore.clear()
                onLoggedOut()
            }
        )
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(
            current = selectedLang,
            onSelect = { lang ->
                c.languageStore.language = lang
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showUpdateOptions) {
        UpdateOptionsDialog(
            onDismiss = {
                autoCheckEnabledSnap = c.appUpdater.autoCheckEnabled
                showUpdateOptions = false
            },
            onUpdateFound = { info ->
                autoCheckEnabledSnap = c.appUpdater.autoCheckEnabled
                manualUpdateInfo = info
            }
        )
    }

    if (manualUpdateInfo != null) {
        AppUpdateDialog(
            info = manualUpdateInfo!!,
            onDismiss = { manualUpdateInfo = null },
            allowIgnore = false
        )
    }

    val membership = remember(user, s) { resolveMembershipInfo(user, s) }
    val resolvedSystemName = remember { nativeLanguageName(AppLanguage.resolveSystemLocale()) }
    val languageBadgeLabel = remember(selectedLang, s, resolvedSystemName) {
        if (selectedLang == AppLanguage.SYSTEM) s.languageFollowSystem else nativeLanguageName(selectedLang)
    }
    val languageSubtitle = remember(selectedLang, s, resolvedSystemName) {
        if (selectedLang == AppLanguage.SYSTEM) {
            s.languageFollowSystemSub(resolvedSystemName)
        } else {
            nativeLanguageName(selectedLang)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    try { loadAll() } finally { refreshing = false }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        top = headerHeightDp + 12.dp,
                        bottom = LiquidDockBottomPadding + navBottom
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Video-App Profile Header + 3-Metric Strip
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ProfileHeroRow(user = user, membership = membership)
                    Spacer(Modifier.height(14.dp))
                    ProfileStatsStrip(
                        watchingCount = historyItems.size,
                        daysLeft = membership.shortDays,
                        daysColor = membership.accentColor,
                        cacheText = formatBytes(cacheBytes),
                        onClickCache = { clearImageCache() }
                    )
                }

                // 2. Flagship Black-Gold Liquid Glass VIP Membership Pass
                VipMembershipPassCard(
                    user = user,
                    membership = membership,
                    onRenewCode = { showRenew = true },
                    onOnlineRenew = { showUsdtRenew = true },
                    onOrders = { showOrders = true },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // 3. 4-Column Video App Quick Action Grid
                QuickServiceGrid(
                    isAdmin = user?.isAdmin == true,
                    onPlaybackSettings = onPlaybackSettings,
                    onRenewCode = { showRenew = true },
                    onOrders = { showOrders = true },
                    onClearCache = { clearImageCache() },
                    onServerTest = onEditServer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // 4. Watch History / Continue Watching Carousel
                WatchHistorySection(
                    items = historyItems,
                    imageOf = { c.resolveImage(it, "fanart") },
                    onOpenMedia = onOpenMedia
                )

                // 5. Grouped iOS Settings & Account Services
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        s.moreServices,
                        style = MaterialTheme.typography.titleMedium,
                        color = PwMuted,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    LiquidGlassCard(contentPadding = PaddingValues(vertical = 6.dp, horizontal = 14.dp)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.PlayCircleOutline,
                            iconTint = PwAccentGlow,
                            title = s.playbackSettings,
                            subtitle = s.playbackSummary(prefs.defaultSpeed, prefs.skipSeconds),
                            onClick = onPlaybackSettings
                        )
                        LiquidGlassDivider(modifier = Modifier.padding(start = 48.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Language,
                            iconTint = Color(0xFF38BDF8),
                            title = s.languageSetting,
                            subtitle = languageSubtitle,
                            trailingBadge = languageBadgeLabel,
                            trailingBadgeColor = Color(0xFF38BDF8),
                            onClick = { showLanguagePicker = true }
                        )
                        LiquidGlassDivider(modifier = Modifier.padding(start = 48.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = PwAccentGlow,
                            title = s.updateOptionsRowTitle,
                            subtitle = when {
                                detectedUpdate != null -> s.updateFoundRowSubtitle(detectedUpdate!!.version)
                                autoCheckEnabledSnap -> s.updateRowSubtitleAutoOn(BuildConfig.VERSION_NAME)
                                else -> s.updateRowSubtitleAutoOff(BuildConfig.VERSION_NAME)
                            },
                            trailingBadge = if (detectedUpdate != null) s.updateNewBadge else null,
                            trailingBadgeColor = PwAccentGlow,
                            onClick = { showUpdateOptions = true }
                        )
                        LiquidGlassDivider(modifier = Modifier.padding(start = 48.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Lock,
                            iconTint = Color(0xFFA78BFA),
                            title = s.changePassword,
                            subtitle = s.changePasswordSubtitle,
                            onClick = { showChangePassword = true }
                        )
                        LiquidGlassDivider(modifier = Modifier.padding(start = 48.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Dns,
                            iconTint = Color(0xFF60A5FA),
                            title = s.mediaServer,
                            subtitle = "web.cnsz.kdns.fr",
                            trailingBadge = s.onlineBadge,
                            trailingBadgeColor = PwSuccess,
                            onClick = onEditServer
                        )
                        if (user != null && user?.isAdmin != true) {
                            LiquidGlassDivider(modifier = Modifier.padding(start = 48.dp))
                            SettingsActionRow(
                                icon = Icons.Rounded.DeleteOutline,
                                iconTint = PwDanger,
                                title = s.deleteAccount,
                                subtitle = s.deleteAccountSubtitle,
                                titleColor = PwDanger,
                                onClick = { showDeleteAccount = true }
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Clean Logout Pill Button
                    LiquidGlassSecondaryButton(
                        onClick = {
                            c.tokenStore.clear()
                            onLoggedOut()
                        },
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = PwOnBg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(s.logout, color = PwOnBg, style = MaterialTheme.typography.labelLarge)
                    }

                    // Minimal Version Footer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "PornWeb Android v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PwOnBg.copy(alpha = 0.72f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "iOS Liquid Glass · v3.0",
                            color = PwMuted.copy(alpha = 0.75f),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        // Floating Minimal Top Header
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.tabMe, style = MaterialTheme.typography.headlineMedium)
                LiquidGlassIconButton(
                    onClick = onPlaybackSettings,
                    size = 38.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = s.playbackSettings,
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val resolvedSystem = remember { nativeLanguageName(AppLanguage.resolveSystemLocale()) }
    val options = remember { AppLanguage.entries }

    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        title = s.languageDialogTitle,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { lang ->
                    val selected = lang == current
                    val label = if (lang == AppLanguage.SYSTEM) {
                        s.languageFollowSystem
                    } else {
                        nativeLanguageName(lang)
                    }
                    val sub = if (lang == AppLanguage.SYSTEM) {
                        s.languageFollowSystemSub(resolvedSystem)
                    } else {
                        lang.code
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                shape = RoundedCornerShape(14.dp),
                                tint = Color(0xFF171C2A),
                                tintAlpha = if (selected) 0.70f else 0.45f,
                                accentGlow = if (selected) PwAccent else null,
                                borderWidth = if (selected) 1.dp else 0.7.dp
                            )
                            .clickable { onSelect(lang) }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                color = if (selected) PwAccentGlow else PwOnBg,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = sub,
                                color = PwMuted,
                                fontSize = 11.sp
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = PwAccentGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = PwMuted)
            }
        }
    )
}

private data class MembershipDisplay(
    val statusLabel: String,
    val cardTitle: String,
    val cardSubtitle: String,
    val shortDays: String,
    val accentColor: Color,
    val isExpired: Boolean,
    val isPermanent: Boolean,
    val isAdmin: Boolean
)

private fun resolveMembershipInfo(user: User?, s: AppStrings): MembershipDisplay {
    if (user == null) {
        return MembershipDisplay(
            statusLabel = s.notLoggedIn,
            cardTitle = s.vipNotLoggedInTitle,
            cardSubtitle = s.vipNotLoggedInSubtitle,
            shortDays = "—",
            accentColor = PwMuted,
            isExpired = false,
            isPermanent = false,
            isAdmin = false
        )
    }
    if (user.isAdmin == true) {
        return MembershipDisplay(
            statusLabel = s.roleAdmin,
            cardTitle = s.vipAdminTitle,
            cardSubtitle = s.vipAdminSubtitle,
            shortDays = s.permanent,
            accentColor = PwAccentGlow,
            isExpired = false,
            isPermanent = true,
            isAdmin = true
        )
    }
    val left = user.accessDaysLeft
    val expired = user.accessActive == false || left == 0
    val permanent = !expired && left == null && user.accessExpiresAt.isNullOrBlank()
    val expiresFormatted = user.accessExpiresAt?.let { formatAccessExpiresAt(it) }?.takeIf { it != "—" }

    return when {
        expired -> MembershipDisplay(
            statusLabel = s.statusExpired,
            cardTitle = s.vipExpiredTitle,
            cardSubtitle = s.vipExpiredSubtitle(expiresFormatted),
            shortDays = s.countDays(0),
            accentColor = PwDanger,
            isExpired = true,
            isPermanent = false,
            isAdmin = false
        )
        permanent || (left == null && user.accessActive == true) -> MembershipDisplay(
            statusLabel = s.statusPermanentVip,
            cardTitle = s.vipPermanentTitle,
            cardSubtitle = s.vipPermanentSubtitle,
            shortDays = s.permanent,
            accentColor = PwAccentGlow,
            isExpired = false,
            isPermanent = true,
            isAdmin = false
        )
        user.accessExpiringSoon() -> MembershipDisplay(
            statusLabel = s.statusDaysLeft(left ?: 0),
            cardTitle = s.vipExpiringSoonTitle(left ?: 0),
            cardSubtitle = s.vipExpiringSoonSubtitle(expiresFormatted),
            shortDays = s.countDays(left ?: 0),
            accentColor = PwWarning,
            isExpired = false,
            isPermanent = false,
            isAdmin = false
        )
        else -> MembershipDisplay(
            statusLabel = s.statusVipDays(left ?: 0),
            cardTitle = s.vipActiveTitle,
            cardSubtitle = s.vipActiveSubtitle(expiresFormatted, left ?: 0),
            shortDays = s.countDays(left ?: 0),
            accentColor = PwSuccess,
            isExpired = false,
            isPermanent = false,
            isAdmin = false
        )
    }
}

@Composable
private fun ProfileHeroRow(user: User?, membership: MembershipDisplay) {
    val s = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            PwAccent.copy(alpha = 0.42f),
                            Color(0xFF4F46E5).copy(alpha = 0.30f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.65f),
                            PwAccentGlow.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.18f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            val initial = user?.username?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
            if (initial != null) {
                Text(
                    text = initial,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = user?.username ?: s.notLoggedIn,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                LiquidGlassBadge(
                    text = membership.statusLabel,
                    accent = membership.accentColor
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = user?.email?.takeIf { it.isNotBlank() }
                    ?: if (user?.id != null) "UID ${user.id} · ${s.privateTheaterAccount}" else s.privateTheaterAccount,
                color = PwMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileStatsStrip(
    watchingCount: Int,
    daysLeft: String,
    daysColor: Color,
    cacheText: String,
    onClickCache: () -> Unit
) {
    val s = LocalAppStrings.current
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatColumn(
                value = watchingCount.toString(),
                label = s.statRecentWatching,
                modifier = Modifier.weight(1f)
            )
            VerticalGlassSeparator()
            StatColumn(
                value = daysLeft,
                label = s.statMembership,
                valueColor = daysColor,
                modifier = Modifier.weight(1f)
            )
            VerticalGlassSeparator()
            StatColumn(
                value = cacheText,
                label = s.statImageCache,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClickCache)
            )
        }
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = PwOnBg
) {
    Column(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = valueColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = PwMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VerticalGlassSeparator() {
    Box(
        modifier = Modifier
            .width(0.75.dp)
            .height(26.dp)
            .background(Color.White.copy(alpha = 0.12f))
    )
}

@Composable
private fun VipMembershipPassCard(
    user: User?,
    membership: MembershipDisplay,
    onRenewCode: () -> Unit,
    onOnlineRenew: () -> Unit,
    onOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val shape = RoundedCornerShape(24.dp)
    val cardGlow = if (membership.isExpired) PwDanger else PwAccent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (membership.isExpired) {
                        listOf(
                            Color(0xFF2B141A),
                            Color(0xFF17131E),
                            Color(0xFF211218)
                        )
                    } else {
                        listOf(
                            Color(0xFF2E2210),
                            Color(0xFF171521),
                            Color(0xFF241B10)
                        )
                    }
                )
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.04f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        cardGlow.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.24f),
                        cardGlow.copy(alpha = 0.18f),
                        cardGlow.copy(alpha = 0.48f)
                    )
                ),
                shape = shape
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(cardGlow.copy(alpha = 0.20f))
                    .border(0.85.dp, cardGlow.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = if (membership.isExpired) PwDanger else PwAccentGlow,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = membership.cardTitle,
                    color = if (membership.isExpired) Color(0xFFFFD6D6) else Color(0xFFFFECC2),
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = membership.cardSubtitle,
                    color = Color.White.copy(alpha = 0.74f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (user != null && !membership.isAdmin) {
                LiquidGlassButton(
                    onClick = onOnlineRenew,
                    height = 34.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Text(
                        text = if (membership.isExpired) s.activateNow else s.renewNow,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (user != null && !membership.isAdmin) {
            Spacer(Modifier.height(14.dp))
            LiquidGlassDivider()
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VipSubActionPill(
                    icon = Icons.Rounded.Key,
                    label = s.redeemCode,
                    onClick = onRenewCode,
                    modifier = Modifier.weight(1f)
                )
                VipSubActionPill(
                    icon = Icons.Rounded.WorkspacePremium,
                    label = s.onlinePlans,
                    onClick = onOnlineRenew,
                    modifier = Modifier.weight(1f)
                )
                VipSubActionPill(
                    icon = Icons.Rounded.ReceiptLong,
                    label = s.orderHistory,
                    onClick = onOrders,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun VipSubActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.7.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PwAccentGlow,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.90f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickServiceGrid(
    isAdmin: Boolean,
    onPlaybackSettings: () -> Unit,
    onRenewCode: () -> Unit,
    onOrders: () -> Unit,
    onClearCache: () -> Unit,
    onServerTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickGridTile(
                icon = Icons.Rounded.PlayCircleOutline,
                label = s.playbackSettings,
                tint = PwAccentGlow,
                onClick = onPlaybackSettings,
                modifier = Modifier.weight(1f)
            )
            if (isAdmin) {
                QuickGridTile(
                    icon = Icons.Rounded.Dns,
                    label = s.connectionCheck,
                    tint = Color(0xFF60A5FA),
                    onClick = onServerTest,
                    modifier = Modifier.weight(1f)
                )
            } else {
                QuickGridTile(
                    icon = Icons.Rounded.Key,
                    label = s.inviteCodeShort,
                    tint = PwSuccess,
                    onClick = onRenewCode,
                    modifier = Modifier.weight(1f)
                )
            }
            QuickGridTile(
                icon = Icons.Rounded.ReceiptLong,
                label = s.myOrders,
                tint = Color(0xFF60A5FA),
                onClick = onOrders,
                modifier = Modifier.weight(1f)
            )
            QuickGridTile(
                icon = Icons.Rounded.CleaningServices,
                label = s.clearCache,
                tint = Color(0xFFA78BFA),
                onClick = onClearCache,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickGridTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.copy(alpha = 0.15f))
                .border(0.8.dp, tint.copy(alpha = 0.36f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = label,
            color = PwOnBg.copy(alpha = 0.90f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WatchHistorySection(
    items: List<MediaItem>,
    imageOf: (MediaItem) -> String,
    onOpenMedia: (Long) -> Unit
) {
    val s = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = PwAccentGlow,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = s.watchHistory,
                    style = MaterialTheme.typography.titleLarge,
                    color = PwOnBg
                )
                if (items.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    LiquidGlassBadge(text = s.countItems(items.size))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Text(
                    s.watchHistoryEmpty,
                    color = PwMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.mediaId() }) { item ->
                    ContinueWatchingCard(
                        item = item,
                        imageUrl = imageOf(item),
                        width = 212.dp
                    ) {
                        onOpenMedia(item.mediaId())
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(shape)
            .background(tint.copy(alpha = 0.16f))
            .border(0.75.dp, tint.copy(alpha = 0.36f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = PwOnBg,
    trailingBadge: String? = null,
    trailingBadgeColor: Color = PwSuccess
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon = icon, tint = iconTint)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = PwMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingBadge != null) {
            LiquidGlassBadge(text = trailingBadge, accent = trailingBadgeColor)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = PwMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ChangePasswordDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var oldPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (oldPw.isBlank()) {
            error = s.enterCurrentPassword
            return
        }
        if (newPw.length < 6) {
            error = s.passwordMin6Error
            return
        }
        scope.launch {
            busy = true
            error = null
            try {
                val resp = c.api.changePassword(PasswordChangeRequest(oldPw, newPw))
                if (resp.isSuccessful) {
                    Toast.makeText(context, s.passwordUpdatedToast, Toast.LENGTH_SHORT).show()
                    onDismiss()
                } else {
                    error = "HTTP ${resp.code()}"
                }
            } catch (e: Exception) {
                error = c.parseError(e)
            } finally {
                busy = false
            }
        }
    }

    LiquidGlassDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = s.changePassword,
        content = {
            LiquidGlassTextField(
                value = oldPw,
                onValueChange = { oldPw = it },
                label = s.currentPassword,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Spacer(Modifier.height(10.dp))
            LiquidGlassTextField(
                value = newPw,
                onValueChange = { newPw = it },
                label = s.newPasswordMin6,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            if (error != null) {
                Text(
                    error!!,
                    color = PwDanger,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        actions = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(s.cancel, color = PwMuted)
            }
            LiquidGlassButton(
                onClick = { submit() },
                enabled = !busy,
                height = 40.dp,
                contentPadding = PaddingValues(horizontal = 20.dp)
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        s.save,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    )
}

@Composable
private fun MyOrdersDialog(onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var orders by remember { mutableStateOf<List<PaymentOrderStatusResponse>>(emptyList()) }

    LaunchedEffect(Unit) {
        loading = true
        error = null
        try {
            val resp = c.api.myPayments()
            orders = resp.orders ?: resp.items ?: emptyList()
        } catch (e: Exception) {
            error = c.parseError(e)
        } finally {
            loading = false
        }
    }

    LiquidGlassDialog(
        onDismissRequest = onDismiss,
        title = s.ordersDialogTitle,
        content = {
            when {
                loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PwAccent
                        )
                        Text(s.ordersLoading, color = PwMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                error != null -> {
                    Text(error!!, color = PwDanger, style = MaterialTheme.typography.bodySmall)
                }
                orders.isEmpty() -> {
                    Text(s.ordersEmpty, color = PwMuted, style = MaterialTheme.typography.bodySmall)
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        orders.forEach { order ->
                            val st = order.status?.lowercase()?.trim().orEmpty()
                            val (statusText, statusColor) = when (st) {
                                "paid" -> s.orderStatusPaid to PwSuccess
                                "expired" -> s.orderStatusExpired to PwMuted
                                "pending" -> s.orderStatusPending to PwWarning
                                else -> (order.status ?: s.orderStatusUnknown) to PwMuted
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(
                                        shape = RoundedCornerShape(14.dp),
                                        tint = Color(0xFF171C2A),
                                        tintAlpha = 0.55f,
                                        borderWidth = 0.75.dp
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.orderPlanLabel(order.days ?: 0, formatOrderAmount(order.amount)),
                                        color = PwOnBg,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val idStr = order.orderId?.takeIf { it.isNotBlank() } ?: order.txId.orEmpty()
                                    if (idStr.isNotBlank()) {
                                        Text(
                                            text = s.orderIdPrefix(idStr),
                                            color = PwMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                LiquidGlassBadge(text = statusText, accent = statusColor)
                            }
                        }
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = PwMuted)
            }
        }
    )
}

@Composable
private fun DeleteAccountConfirmDialog(
    onDismiss: () -> Unit,
    onDeleted: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as PornWebApp
    val c = app.container
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (password.isBlank()) {
            error = s.enterPasswordToDelete
            return
        }
        scope.launch {
            busy = true
            error = null
            try {
                val resp = c.deleteAccount(password)
                val msg = resp.message?.takeIf { it.isNotBlank() } ?: s.accountDeletedToast
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                onDeleted()
                onDismiss()
            } catch (e: Exception) {
                error = c.parseError(e)
            } finally {
                busy = false
            }
        }
    }

    LiquidGlassDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = s.deleteAccount,
        content = {
            Text(
                s.deleteAccountConfirmHint,
                color = PwMuted,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
            LiquidGlassTextField(
                value = password,
                onValueChange = { password = it },
                label = s.currentPassword,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            if (error != null) {
                Text(
                    error!!,
                    color = PwDanger,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        actions = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(s.cancel, color = PwMuted)
            }
            LiquidGlassSecondaryButton(
                onClick = { submit() },
                enabled = !busy,
                danger = true,
                height = 40.dp,
                contentPadding = PaddingValues(horizontal = 18.dp)
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = PwDanger
                    )
                } else {
                    Text(s.deleteAccountConfirmBtn, color = PwDanger, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    )
}

private suspend fun computeImageCacheBytes(context: Context): Long = withContext(Dispatchers.IO) {
    try {
        val dir = File(context.cacheDir, "image_cache")
        if (!dir.exists()) return@withContext 0L
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    } catch (_: Exception) {
        0L
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 100.0 -> "%.0f MB".format(mb)
        mb >= 1.0 -> "%.1f MB".format(mb)
        else -> "%.0f KB".format(kb.coerceAtLeast(1.0))
    }
}

private fun formatOrderAmount(amount: Double?): String {
    if (amount == null) return "—"
    val asLong = amount.toLong()
    return if (amount == asLong.toDouble()) "$asLong" else "$amount"
}

/** ISO8601 → local `yyyy-MM-dd HH:mm` (Asia/Shanghai); fallback to substring. */
private fun formatAccessExpiresAt(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "—"
    return try {
        val instant = Instant.parse(trimmed)
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("Asia/Shanghai"))
        formatter.format(instant)
    } catch (_: Exception) {
        try {
            when {
                trimmed.length >= 19 && (trimmed[10] == 'T' || trimmed[10] == ' ') ->
                    trimmed.substring(0, 19).replace('T', ' ').take(16)
                trimmed.length >= 16 -> trimmed.take(16).replace('T', ' ')
                else -> trimmed
            }
        } catch (_: Exception) {
            trimmed
        }
    }
}
