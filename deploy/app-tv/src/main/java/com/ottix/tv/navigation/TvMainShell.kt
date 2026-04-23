package com.ottix.tv.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.tv.components.TvShellBrandMark
import com.ottix.tv.components.TvTab
import com.ottix.app.domain.model.Channel
import com.ottix.tv.di.TvDependencies
import com.ottix.tv.screens.account.TvAccountScreen
import com.ottix.tv.screens.favorites.TvFavoritesScreen
import com.ottix.tv.screens.guide.TvGuideScreen
import com.ottix.tv.screens.home.TvHomeScreen
import com.ottix.tv.screens.recents.TvRecentsScreen
import com.ottix.tv.ui.TvLayout

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvMainShell(
    mainBackStackEntry: NavBackStackEntry,
    dependencies: TvDependencies,
    branding: TenantBrandingPersisted?,
    homeRefreshEpoch: Int,
    onOpenChannel: (Channel) -> Unit,
    onLogout: () -> Unit,
) {
    val innerNav = rememberNavController()
    val navBackStackEntry by innerNav.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val tabFocusRequesters =
        remember {
            TvMainTab.entries.map { FocusRequester() }
        }
    var homeLoading by remember { mutableStateOf(true) }
    val hideHeaderForHomeLoading = currentRoute == TvMainTab.HOME.route && homeLoading

    BackHandler(enabled = currentRoute != null && currentRoute != TvMainTab.HOME.route) {
        innerNav.navigate(TvMainTab.HOME.route) {
            popUpTo(innerNav.graph.startDestinationId) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        if (!hideHeaderForHomeLoading) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(
                            horizontal = TvLayout.HeaderRowPaddingH,
                            vertical = TvLayout.HeaderRowPaddingV,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TvLayout.LogoToTabsSpacing),
                ) {
                    TvShellBrandMark(
                        branding = branding,
                        modifier = Modifier.padding(end = 2.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(TvLayout.TabGap),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(start = 4.dp),
                    ) {
                        TvMainTab.entries.forEachIndexed { index, tab ->
                            val selected = currentRoute == tab.route
                            TvTab(
                                label = stringResource(tab.labelRes),
                                selected = selected,
                                onClick = {
                                    innerNav.navigate(tab.route) {
                                        popUpTo(innerNav.graph.startDestinationId) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                focusRequester = tabFocusRequesters[index],
                            )
                        }
                    }
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                )
            }
        }

        NavHost(
            navController = innerNav,
            startDestination = TvMainTab.HOME.route,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
        ) {
            composable(TvMainTab.HOME.route) {
                TvHomeScreen(
                    dependencies = dependencies,
                    branding = branding,
                    onOpenChannel = onOpenChannel,
                    viewModelStoreOwner = mainBackStackEntry,
                    refreshEpoch = homeRefreshEpoch,
                    tabsUpFocusRequester = tabFocusRequesters[TvMainTab.HOME.ordinal],
                    onLoadingStateChanged = { loading -> homeLoading = loading },
                )
            }
            composable(TvMainTab.GUIDE.route) {
                TvGuideScreen(
                    dependencies = dependencies,
                    onOpenChannel = onOpenChannel,
                    tabsUpFocusRequester = tabFocusRequesters[TvMainTab.GUIDE.ordinal],
                )
            }
            composable(TvMainTab.FAVORITES.route) {
                TvFavoritesScreen(
                    dependencies = dependencies,
                    onOpenChannel = onOpenChannel,
                    tabsUpFocusRequester = tabFocusRequesters[TvMainTab.FAVORITES.ordinal],
                )
            }
            composable(TvMainTab.RECENTS.route) {
                TvRecentsScreen(
                    dependencies = dependencies,
                    onOpenChannel = onOpenChannel,
                    tabsUpFocusRequester = tabFocusRequesters[TvMainTab.RECENTS.ordinal],
                )
            }
            composable(TvMainTab.ACCOUNT.route) {
                TvAccountScreen(
                    dependencies = dependencies,
                    branding = branding,
                    onLogout = onLogout,
                    tabsUpFocusRequester = tabFocusRequesters[TvMainTab.ACCOUNT.ordinal],
                )
            }
        }
    }
}
