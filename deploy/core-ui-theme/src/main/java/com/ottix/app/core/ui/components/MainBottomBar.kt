package com.ottix.app.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ottix.app.core.ui.theme.R
import com.ottix.app.core.ui.theme.OttColors
import com.ottix.app.core.ui.theme.OttixTheme

enum class MainTab(val route: String, val labelRes: Int, val icon: ImageVector) {
    HOME("main/home", R.string.tab_home, Icons.Outlined.Home),
    LIVE("main/live", R.string.tab_live_video, Icons.Outlined.LiveTv),
    GUIDE("main/guide", R.string.tab_video_guide, Icons.Outlined.GridView),
    FAVORITES("main/favorites", R.string.tab_favorites, Icons.Outlined.FavoriteBorder),
    ACCOUNT("main/account", R.string.tab_account, Icons.Outlined.PersonOutline),
}

@Composable
fun MainBottomBar(
    selectedRoute: String?,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = OttColors.Background.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        MainTab.values().forEach { tab ->
            val selected = selectedRoute == tab.route ||
                (tab == MainTab.LIVE && (selectedRoute?.startsWith("main/live") == true)) ||
                (tab == MainTab.GUIDE && (selectedRoute?.startsWith("main/guide") == true))
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = { Icon(tab.icon, contentDescription = label) },
                label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                    unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                ),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0B)
@Composable
private fun MainBottomBarPreview() {
    OttixTheme {
        MainBottomBar(selectedRoute = MainTab.HOME.route, onTabSelected = {})
    }
}
