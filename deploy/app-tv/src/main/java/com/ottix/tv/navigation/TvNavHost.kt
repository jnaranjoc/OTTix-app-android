package com.ottix.tv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.tv.BuildConfig
import com.ottix.tv.di.TvDependencies
import com.ottix.tv.ui.theme.OTTixAndroidTheme
import com.ottix.tv.ui.theme.TenantTheme
import com.ottix.tv.screens.devicemgmt.TvDeviceMgmtRequestScreen
import com.ottix.tv.screens.devicemgmt.TvDeviceMgmtSessionsScreen
import com.ottix.tv.screens.devicemgmt.TvDeviceMgmtVerifyScreen
import com.ottix.tv.screens.devicemgmt.TvDeviceManagementViewModel
import com.ottix.tv.screens.login.TvLoginScreen
import com.ottix.tv.screens.login.TvLoginViewModel
import com.ottix.tv.screens.player.TvPlayerScreen
import com.ottix.tv.screens.splash.TvSplashScreen
import com.ottix.tv.screens.splash.TvSplashViewModel
import com.ottix.tv.util.TvStreamNav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.text.Charsets

@Composable
fun TvNavHost(
    dependencies: TvDependencies,
) {
    val navController = rememberNavController()
    var brandingCache by remember { mutableStateOf<TenantBrandingPersisted?>(null) }
    var homeRefreshEpoch by remember { mutableIntStateOf(0) }
    var pendingReturnFromPlayer by remember { mutableStateOf(false) }

    DisposableEffect(navController) {
        val listener =
            NavController.OnDestinationChangedListener { _, destination, _ ->
                val route = destination.route.orEmpty()
                if (route.startsWith("tv_player")) {
                    pendingReturnFromPlayer = true
                } else if (route == TvDestination.Main.route && pendingReturnFromPlayer) {
                    pendingReturnFromPlayer = false
                    homeRefreshEpoch++
                }
            }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    val tenantTheme by produceState(TenantTheme.default(), brandingCache) {
        value =
            withContext(Dispatchers.IO) {
                TenantTheme.fromPersisted(dependencies.configStore.getTenantThemeColors())
            }
    }

    /** Memoria (splash) o DataStore: evita header sin marca si la caché aún no se rellenó. */
    val shellBranding by produceState(
        initialValue = brandingCache,
        brandingCache,
    ) {
        value =
            brandingCache
                ?: withContext(Dispatchers.IO) {
                    dependencies.configStore.getTenantBranding()
                }
    }

    OTTixAndroidTheme(tenantTheme = tenantTheme) {
        NavHost(
        navController = navController,
        startDestination = TvDestination.Splash.route,
    ) {
        composable(TvDestination.Splash.route) {
            val vm: TvSplashViewModel = viewModel(factory = TvSplashViewModel.factory(dependencies))
            val state by vm.state.collectAsStateWithLifecycle()
            val branding by vm.branding.collectAsStateWithLifecycle()
            val nextRoute by vm.navigateTo.collectAsStateWithLifecycle()
            brandingCache = branding ?: brandingCache

            androidx.compose.runtime.LaunchedEffect(Unit) {
                vm.start()
            }
            androidx.compose.runtime.LaunchedEffect(nextRoute) {
                val destination = nextRoute ?: return@LaunchedEffect
                delay(180)
                vm.consumeNavigation()
                navController.navigate(destination) {
                    popUpTo(TvDestination.Splash.route) { inclusive = true }
                }
            }

            TvSplashScreen(
                state = state,
                tenantName = brandingCache?.appName,
                logoUrl = brandingCache?.logoUrl,
                onRetry = vm::start,
            )
        }

        composable(TvDestination.Login.route) {
            val vm: TvLoginViewModel = viewModel(factory = TvLoginViewModel.factory(dependencies))
            TvLoginScreen(
                vm = vm,
                tenantName = brandingCache?.appName,
                logoUrl = brandingCache?.logoUrl,
                onLoginSuccess = {
                    navController.navigate(TvDestination.Main.route) {
                        popUpTo(TvDestination.Login.route) { inclusive = true }
                    }
                },
                onNavigateToDeviceManagement = { hint ->
                    runCatching {
                        navController.getBackStackEntry(TvDestination.Login.route).savedStateHandle["dm_prefill"] =
                            hint
                    }
                    navController.navigate(TvDestination.DeviceMgmtGraph.route)
                },
            )
        }

        navigation(
            route = TvDestination.DeviceMgmtGraph.route,
            startDestination = TvDestination.DeviceMgmtRequest.route,
        ) {
            composable(TvDestination.DeviceMgmtRequest.route) { entry ->
                val graphEntry =
                    remember(entry) {
                        navController.getBackStackEntry(TvDestination.DeviceMgmtGraph.route)
                    }
                val vm: TvDeviceManagementViewModel =
                    viewModel(graphEntry, factory = TvDeviceManagementViewModel.factory(dependencies))
                val loginEntry =
                    remember {
                        runCatching { navController.getBackStackEntry(TvDestination.Login.route) }.getOrNull()
                    }
                androidx.compose.runtime.LaunchedEffect(loginEntry) {
                    val hint = loginEntry?.savedStateHandle?.get<String>("dm_prefill").orEmpty()
                    if (hint.isNotBlank()) {
                        vm.setIdentifier(hint)
                        loginEntry?.savedStateHandle?.remove<String>("dm_prefill")
                    }
                }
                TvDeviceMgmtRequestScreen(
                    vm = vm,
                    onNavigateToVerify = {
                        navController.navigate(TvDestination.DeviceMgmtVerify.route)
                    },
                    onExitToLogin = {
                        vm.resetAll()
                        navController.popBackStack(TvDestination.DeviceMgmtGraph.route, inclusive = true)
                    },
                )
            }
            composable(TvDestination.DeviceMgmtVerify.route) { entry ->
                val graphEntry =
                    remember(entry) {
                        navController.getBackStackEntry(TvDestination.DeviceMgmtGraph.route)
                    }
                val vm: TvDeviceManagementViewModel =
                    viewModel(graphEntry, factory = TvDeviceManagementViewModel.factory(dependencies))
                TvDeviceMgmtVerifyScreen(
                    vm = vm,
                    onNavigateToSessions = {
                        navController.navigate(TvDestination.DeviceMgmtSessions.route)
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(TvDestination.DeviceMgmtSessions.route) { entry ->
                val graphEntry =
                    remember(entry) {
                        navController.getBackStackEntry(TvDestination.DeviceMgmtGraph.route)
                    }
                val vm: TvDeviceManagementViewModel =
                    viewModel(graphEntry, factory = TvDeviceManagementViewModel.factory(dependencies))
                TvDeviceMgmtSessionsScreen(
                    vm = vm,
                    onExitToLogin = {
                        vm.resetAll()
                        navController.popBackStack(TvDestination.DeviceMgmtGraph.route, inclusive = true)
                    },
                )
            }
        }

        composable(TvDestination.Main.route) { entry ->
            TvMainShell(
                mainBackStackEntry = entry,
                dependencies = dependencies,
                branding = shellBranding,
                homeRefreshEpoch = homeRefreshEpoch,
                onOpenChannel = { ch ->
                    val payload = TvStreamNav.encodeStreamUrl(ch.streamUrl)
                    navController.navigate(TvDestination.Player.createRoute(payload, ch.name))
                },
                onLogout = {
                    navController.navigate(TvDestination.Login.route) {
                        popUpTo(TvDestination.Main.route) { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = TvDestination.Player.route,
            arguments = listOf(
                navArgument("streamPayload") { type = NavType.StringType },
                navArgument("channelName") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            val payload = entry.arguments?.getString("streamPayload").orEmpty()
            val encName = entry.arguments?.getString("channelName").orEmpty()
            val streamUrl = TvStreamNav.decodeStreamUrl(payload)
            val channelName =
                runCatching {
                    java.net.URLDecoder.decode(encName, Charsets.UTF_8.name())
                }.getOrDefault(encName)
            if (streamUrl.isBlank()) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.popBackStack()
                }
                return@composable
            }
            TvPlayerScreen(
                streamUrl = streamUrl,
                channelName = channelName,
                onBack = { navController.popBackStack() },
            )
        }
        }
    }
}
