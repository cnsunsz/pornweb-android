package com.pornweb.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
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
import com.pornweb.android.ui.components.AccessRenewDialog
import com.pornweb.android.ui.components.UsdtRenewDialog
import com.pornweb.android.ui.actors.ActorMediaScreen
import com.pornweb.android.ui.actors.ActorsScreen
import com.pornweb.android.ui.connect.ServerConnectScreen
import com.pornweb.android.ui.detail.DetailScreen
import com.pornweb.android.ui.home.HomeScreen
import com.pornweb.android.ui.library.LibraryScreen
import com.pornweb.android.ui.login.LoginScreen
import com.pornweb.android.ui.player.PlayerScreen
import com.pornweb.android.ui.search.SearchScreen
import com.pornweb.android.ui.settings.PlaybackSettingsScreen
import com.pornweb.android.ui.settings.SettingsScreen
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwBg
import com.pornweb.android.ui.theme.PwSurface
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val tabs = listOf(
    Tab("home", "首页", Icons.Default.Home),
    Tab("library", "媒体库", Icons.Default.GridView),
    Tab("actors", "演员", Icons.Default.People),
    Tab("search", "搜索", Icons.Default.Search),
    Tab("settings", "我的", Icons.Default.Person)
)

@Composable
fun PornWebRoot() {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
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
            // playback_settings is a subpage without bottom bar
    }

    var showAccessRenew by remember { mutableStateOf(false) }
    var showUsdtRenew by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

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

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(PwBg),
        containerColor = PwBg,
        bottomBar = {
            if (isTab(current)) {
                NavigationBar(containerColor = PwSurface) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = if (tab.route == "library") current?.startsWith("library") == true else current == tab.route,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PwAccent,
                                selectedTextColor = PwAccent,
                                indicatorColor = PwAccent.copy(alpha = 0.18f)
                            ),
                            onClick = {
                                if (tab.route == "home") {
                                    // library?folder=... sits on top of home; launchSingleTop
                                    // to "home" is a no-op and the Home tab appears dead.
                                    if (current != "home") {
                                        if (!nav.popBackStack("home", inclusive = false)) {
                                            nav.navigate("home") { launchSingleTop = true }
                                        }
                                    }
                                } else {
                                    val dest = if (tab.route == "library") "library?folder=" else tab.route
                                    nav.navigate(dest) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = tab.route != "library"
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            NavHost(navController = nav, startDestination = start) {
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
                        onPlaybackSettings = { nav.navigate("playback_settings") }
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
    }
}
