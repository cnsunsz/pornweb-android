package com.pornweb.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.AppLanguage
import com.pornweb.android.data.AppUpdateInfo
import com.pornweb.android.data.UpdateCheckResult
import com.pornweb.android.ui.actors.ActorMediaScreen
import com.pornweb.android.ui.actors.ActorsScreen
import com.pornweb.android.ui.components.AccessRenewDialog
import com.pornweb.android.ui.components.AppUpdateDialog
import com.pornweb.android.ui.components.UsdtRenewDialog
import com.pornweb.android.ui.connect.ServerConnectScreen
import com.pornweb.android.ui.detail.DetailScreen
import com.pornweb.android.ui.home.HomeScreen
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.i18n.stringsFor
import com.pornweb.android.ui.library.LibraryScreen
import com.pornweb.android.ui.login.LoginScreen
import com.pornweb.android.ui.player.PlayerScreen
import com.pornweb.android.ui.search.SearchScreen
import com.pornweb.android.ui.settings.PlaybackSettingsScreen
import com.pornweb.android.ui.settings.SettingsScreen
import com.pornweb.android.ui.theme.AmbientGlassBackground
import com.pornweb.android.ui.theme.LiquidGlassTabBar
import com.pornweb.android.ui.theme.LiquidNavTab
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun PornWebRoot() {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val selectedLang by c.languageStore.languageFlow.collectAsState()
    val effectiveLang = remember(selectedLang) {
        if (selectedLang == AppLanguage.SYSTEM) AppLanguage.resolveSystemLocale() else selectedLang
    }
    val strings = remember(effectiveLang) { stringsFor(effectiveLang) }
    val primaryTabs = remember(strings) {
        listOf(
            LiquidNavTab("home", strings.tabHome, Icons.Outlined.Home, Icons.Filled.Home),
            LiquidNavTab("library", strings.tabLibrary, Icons.Outlined.GridView, Icons.Filled.GridView),
            LiquidNavTab("actors", strings.tabActors, Icons.Outlined.People, Icons.Filled.People),
            LiquidNavTab("settings", strings.tabMe, Icons.Outlined.Person, Icons.Filled.Person)
        )
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        PornWebRootContent(c = c, primaryTabs = primaryTabs)
    }
}

@Composable
private fun PornWebRootContent(
    c: com.pornweb.android.data.AppContainer,
    primaryTabs: List<LiquidNavTab>
) {
    val start = when {
        !c.serverStore.connected -> "connect"
        !c.tokenStore.hasToken() -> "login"
        else -> "home"
    }
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route ?: start

    fun isTab(route: String?): Boolean {
        val r = route ?: return false
        return r == "home" || r.startsWith("library") || r == "actors" || r == "search" || r == "settings"
    }

    val showDock = isTab(current)
    val rootHazeState = remember { HazeState() }

    var showAccessRenew by remember { mutableStateOf(false) }
    var showUsdtRenew by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Silent automatic in-app update check on launch (throttled to 4h, respects ignored version)
    LaunchedEffect(Unit) {
        delay(1_500L)
        val res = c.appUpdater.checkLatest(force = false)
        if (res is UpdateCheckResult.Available) {
            pendingUpdate = res.info
        }
    }

    LaunchedEffect(Unit) {
        c.unauthorized.collectLatest {
            nav.navigate("login") {
                popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(Unit) {
        c.accessExpired.collectLatest {
            showAccessRenew = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && c.tokenStore.hasToken()) {
                scope.launch { c.refreshCurrentUser() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showAccessRenew) {
        AccessRenewDialog(
            onDismiss = { showAccessRenew = false },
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

    if (pendingUpdate != null) {
        AppUpdateDialog(
            info = pendingUpdate!!,
            onDismiss = { pendingUpdate = null },
            allowIgnore = true
        )
    }

    fun navigateToTab(route: String) {
        if (route == "home") {
            if (current != "home") {
                if (!nav.popBackStack("home", inclusive = false)) {
                    nav.navigate("home") { launchSingleTop = true }
                }
            }
        } else {
            val dest = if (route == "library") "library?folder=" else route
            nav.navigate(dest) {
                popUpTo("home") { saveState = true }
                launchSingleTop = true
                restoreState = route != "library"
            }
        }
    }

    val selectedPrimaryIndex = when {
        current == "home" -> 0
        current.startsWith("library") -> 1
        current == "actors" -> 2
        current == "settings" -> 3
        else -> -1
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Content layer: apply hazeSource only on tab screens so ExoPlayer SurfaceView stays pure hardware overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showDock) Modifier.hazeSource(state = rootHazeState) else Modifier)
        ) {
            AmbientGlassBackground()
            NavHost(
                navController = nav,
                startDestination = start,
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                popExitTransition = { fadeOut(animationSpec = tween(180)) }
            ) {
                composable("connect") {
                    ServerConnectScreen(onConnected = {
                        nav.navigate("login") { popUpTo("connect") { inclusive = true } }
                    })
                }
                composable("login") {
                    LoginScreen(
                        registerMode = false,
                        onLoggedIn = {
                            nav.navigate("home") { popUpTo("login") { inclusive = true } }
                        },
                        onToggleRegister = { nav.navigate("register") },
                        onChangeServer = {
                            c.serverStore.connected = false
                            nav.navigate("connect") { popUpTo("login") { inclusive = true } }
                        }
                    )
                }
                composable("register") {
                    LoginScreen(
                        registerMode = true,
                        onLoggedIn = {
                            nav.navigate("home") { popUpTo("login") { inclusive = true } }
                        },
                        onToggleRegister = { nav.popBackStack() },
                        onChangeServer = {
                            c.serverStore.connected = false
                            nav.navigate("connect") { popUpTo("login") { inclusive = true } }
                        }
                    )
                }
                composable("home") {
                    HomeScreen(
                        onOpenMedia = { id -> nav.navigate("detail/$id") },
                        onPlayMedia = { id -> nav.navigate("player/$id?part=0&resume=1") },
                        onOpenLibrary = { folder ->
                            val encoded = android.net.Uri.encode(folder ?: "")
                            nav.navigate("library?folder=$encoded")
                        }
                    )
                }
                composable(
                    route = "library?folder={folder}",
                    arguments = listOf(navArgument("folder") {
                        type = NavType.StringType
                        defaultValue = ""
                    })
                ) { entry ->
                    val folder = entry.arguments?.getString("folder")?.let {
                        android.net.Uri.decode(it).ifBlank { null }
                    }
                    LibraryScreen(initialFolder = folder, onOpenMedia = { id -> nav.navigate("detail/$id") })
                }
                composable("actors") {
                    ActorsScreen(onOpenActor = { name ->
                        nav.navigate("actor/" + android.net.Uri.encode(name))
                    })
                }
                composable(
                    route = "actor/{name}",
                    arguments = listOf(navArgument("name") { type = NavType.StringType })
                ) { entry ->
                    val actorName = android.net.Uri.decode(entry.arguments?.getString("name").orEmpty())
                    ActorMediaScreen(
                        name = actorName,
                        onBack = { nav.popBackStack() },
                        onOpenMedia = { id -> nav.navigate("detail/$id") }
                    )
                }
                composable("search") {
                    SearchScreen(onOpenMedia = { id -> nav.navigate("detail/$id") })
                }
                composable("settings") {
                    SettingsScreen(
                        onLoggedOut = {
                            nav.navigate("login") {
                                popUpTo("home") { inclusive = true }
                            }
                        },
                        onEditServer = {
                            nav.navigate("connect")
                        },
                        onPlaybackSettings = { nav.navigate("playback_settings") },
                        onOpenMedia = { id -> nav.navigate("detail/$id") }
                    )
                }
                composable("playback_settings") {
                    PlaybackSettingsScreen(onBack = { nav.popBackStack() })
                }
                composable(
                    route = "detail/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    DetailScreen(
                        id = id,
                        onBack = { nav.popBackStack() },
                        onPlay = { mediaId, part, resume ->
                            nav.navigate("player/$mediaId?part=$part&resume=${if (resume) 1 else 0}")
                        },
                        onOpenActor = { name ->
                            nav.navigate("actor/" + android.net.Uri.encode(name))
                        }
                    )
                }
                composable(
                    route = "player/{id}?part={part}&resume={resume}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType },
                        navArgument("part") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("resume") { type = NavType.IntType; defaultValue = 1 }
                    )
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    val part = entry.arguments?.getInt("part") ?: 0
                    val resume = (entry.arguments?.getInt("resume") ?: 1) == 1
                    PlayerScreen(
                        id = id,
                        part = part,
                        resume = resume,
                        onBack = { nav.popBackStack() },
                        onOpenSettings = { nav.navigate("playback_settings") }
                    )
                }
            }
        }

        // Floating iOS 26/27 Liquid Glass Tab Bar overlaid on top of live scrolling content
        AnimatedVisibility(
            visible = showDock,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 2 }
        ) {
            LiquidGlassTabBar(
                primaryTabs = primaryTabs,
                selectedPrimaryIndex = selectedPrimaryIndex,
                searchSelected = current == "search",
                hazeState = rootHazeState,
                onSelectPrimary = { tab -> navigateToTab(tab.route) },
                onSelectSearch = { navigateToTab("search") }
            )
        }
    }
}
