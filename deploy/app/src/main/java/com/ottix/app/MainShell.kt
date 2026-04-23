package com.ottix.app

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ottix.app.core.ui.components.MainBottomBar
import com.ottix.app.core.ui.components.MainTab
import com.ottix.app.di.AppContainer
import com.ottix.app.feature.account.AccountScreen
import com.ottix.app.feature.account.AccountViewModel
import com.ottix.app.feature.favorites.FavoritesScreen
import com.ottix.app.feature.favorites.FavoritesViewModel
import com.ottix.app.feature.home.HomeScreen
import com.ottix.app.feature.home.HomeViewModel
import com.ottix.app.feature.live.GuideFullscreenNav
import com.ottix.app.feature.live.GuideFullscreenPlayerScreen
import com.ottix.app.feature.live.LiveFullscreenNav
import com.ottix.app.feature.live.LiveScreen
import com.ottix.app.feature.live.LiveViewModel
import com.ottix.app.feature.live.VideoGuideScreen
import com.ottix.app.feature.live.VideoGuideViewModel
import com.ottix.app.feature.live.resolveChannelFromBannerKey
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

private const val LiveRoute = "main/live?channelId={channelId}"

/** Misma pila que Home → Live: evita duplicar `main/live` y estados INITIALIZED/DESTROYED rotos en Navigation. */
private fun NavController.navigateToLiveChannel(channelId: String) {
    navigate("main/live?channelId=${Uri.encode(channelId)}") {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavController.navigateSafe(block: NavController.() -> Unit) {
    runCatching { block() }
}

@Composable
fun MainShell(
    container: AppContainer,
    onLogout: () -> Unit,
) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val favoritesTabVisible = currentRoute == MainTab.FAVORITES.route
    val routePath = currentRoute.orEmpty()
    val hideBottomBar =
        routePath.startsWith("main/live/fullscreen") ||
            routePath.startsWith("main/guide/fullscreen") ||
            routePath == GuideFullscreenNav.ROUTE ||
            routePath == LiveFullscreenNav.ROUTE
    val authSessionEpoch by container.authSessionEpoch.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            if (!hideBottomBar) {
                MainBottomBar(
                    selectedRoute = currentRoute,
                    onTabSelected = { tab ->
                        when (tab) {
                            MainTab.LIVE -> nav.navigate("main/live?channelId=") {
                                popUpTo(MainTab.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                            MainTab.GUIDE -> nav.navigate(MainTab.GUIDE.route) {
                                popUpTo(MainTab.HOME.route) { saveState = false }
                                launchSingleTop = true
                                restoreState = false
                            }
                            else -> nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        val bottomPad = if (hideBottomBar) 0.dp else innerPadding.calculateBottomPadding()
        NavHost(
            navController = nav,
            startDestination = MainTab.HOME.route,
            modifier = Modifier.padding(bottom = bottomPad),
        ) {
            composable(MainTab.HOME.route) {
                val vm: HomeViewModel =
                    viewModel(
                        factory = HomeViewModel.factory(
                            container.tenantRepository,
                            container.homeRepository,
                        ),
                    )
                HomeScreen(
                    vm = vm,
                    onNavigateToLive = { channelId ->
                        scope.launch {
                            yield()
                            val slug = container.tenantRepository.getActiveTenantSlug()
                            if (slug.isNullOrBlank()) {
                                nav.navigateSafe { navigateToLiveChannel(channelId) }
                                return@launch
                            }
                            val bundle = runCatching { container.tenantRepository.getTenantBySlug(slug) }.getOrNull()
                            if (bundle == null) {
                                nav.navigateSafe { navigateToLiveChannel(channelId) }
                                return@launch
                            }
                            val ch = bundle.channels.resolveChannelFromBannerKey(channelId)
                            if (ch != null && ch.streamUrl.isNotBlank()) {
                                val payload = LiveFullscreenNav.encodeStreamUrl(ch.streamUrl)
                                nav.navigateSafe {
                                    navigate(
                                        "main/live/fullscreen/$payload?channelName=${Uri.encode(ch.name)}",
                                    ) {
                                        launchSingleTop = true
                                    }
                                }
                                scope.launch {
                                    container.userLibraryRepository.addRecent(ch.id, slug)
                                }
                            } else {
                                nav.navigateSafe { navigateToLiveChannel(channelId) }
                            }
                        }
                    },
                    onOpenSearch = {
                        nav.navigate("main/live?channelId=") {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenProfile = {
                        nav.navigate(MainTab.ACCOUNT.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(
                route = LiveRoute,
                arguments = listOf(navArgument("channelId") { type = NavType.StringType; defaultValue = "" }),
            ) { entry ->
                val channelId = entry.arguments?.getString("channelId").orEmpty()
                val vm: LiveViewModel =
                    viewModel(factory = LiveViewModel.factory(container.tenantRepository, container.userLibraryRepository))
                LiveScreen(
                    vm = vm,
                    initialChannelId = channelId,
                    navController = nav,
                    onBackToHome = {
                        if (!nav.popBackStack()) {
                            nav.navigate(MainTab.HOME.route) {
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }
            composable(
                route = LiveFullscreenNav.ROUTE,
                arguments = listOf(
                    navArgument("streamPayload") { type = NavType.StringType },
                    navArgument("channelName") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                val payload = entry.arguments?.getString("streamPayload").orEmpty()
                val streamUrl = runCatching { LiveFullscreenNav.decodeStreamUrl(payload) }.getOrDefault("")
                GuideFullscreenPlayerScreen(
                    streamUrl = streamUrl,
                    onClose = {
                        if (!nav.popBackStack()) {
                            nav.navigate(MainTab.HOME.route) { launchSingleTop = true }
                        }
                    },
                )
            }
            composable(MainTab.GUIDE.route) {
                val vm: VideoGuideViewModel = viewModel(
                    factory = VideoGuideViewModel.factory(
                        container.tenantRepository,
                        container.userLibraryRepository,
                    ),
                )
                VideoGuideScreen(
                    vm = vm,
                    onOpenGuideFullscreen = { streamUrl, channelName ->
                        val payload = GuideFullscreenNav.encodeStreamUrl(streamUrl)
                        nav.navigate(
                            "main/guide/fullscreen/$payload?channelName=${Uri.encode(channelName)}",
                        )
                    },
                )
            }
            composable(
                route = GuideFullscreenNav.ROUTE,
                arguments = listOf(
                    navArgument("streamPayload") { type = NavType.StringType },
                    navArgument("channelName") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                val payload = entry.arguments?.getString("streamPayload").orEmpty()
                val streamUrl = runCatching { GuideFullscreenNav.decodeStreamUrl(payload) }.getOrDefault("")
                GuideFullscreenPlayerScreen(
                    streamUrl = streamUrl,
                    onClose = {
                        if (!nav.popBackStack()) {
                            nav.navigate(MainTab.HOME.route) { launchSingleTop = true }
                        }
                    },
                )
            }
            composable(MainTab.FAVORITES.route) {
                val vm: FavoritesViewModel =
                    viewModel(
                        factory = FavoritesViewModel.factory(
                            container.authRepository,
                            container.userLibraryRepository,
                            container.tenantRepository,
                        ),
                    )
                FavoritesScreen(
                    vm = vm,
                    isFavoritesTabVisible = favoritesTabVisible,
                    authSessionEpoch = authSessionEpoch,
                    onOpenChannel = { channelId ->
                        scope.launch {
                            yield()
                            val slug = container.tenantRepository.getActiveTenantSlug()
                            if (slug.isNullOrBlank()) {
                                nav.navigateSafe { navigateToLiveChannel(channelId) }
                                return@launch
                            }
                            val bundle = runCatching { container.tenantRepository.getTenantBySlug(slug) }.getOrNull()
                            if (bundle == null) {
                                nav.navigateSafe { navigateToLiveChannel(channelId) }
                                return@launch
                            }
                            val ch = bundle.channels.resolveChannelFromBannerKey(channelId)
                            if (ch != null && ch.streamUrl.isNotBlank()) {
                                val payload = LiveFullscreenNav.encodeStreamUrl(ch.streamUrl)
                                nav.navigateSafe {
                                    navigate(
                                        "main/live/fullscreen/$payload?channelName=${Uri.encode(ch.name)}",
                                    ) {
                                        launchSingleTop = true
                                    }
                                }
                                scope.launch {
                                    container.userLibraryRepository.addRecent(ch.id, slug)
                                }
                            } else {
                                nav.navigateSafe { navigateToLiveChannel(channelId) }
                            }
                        }
                    },
                    onOpenAccount = {
                        nav.navigate(MainTab.ACCOUNT.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(MainTab.ACCOUNT.route) {
                val vm: AccountViewModel = viewModel(factory = AccountViewModel.factory(container.authRepository))
                AccountScreen(vm = vm, onLogout = onLogout)
            }
        }
    }
}
