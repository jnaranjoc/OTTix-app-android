package com.ottix.tv.navigation

import com.ottix.tv.R

enum class TvMainTab(val route: String, val labelRes: Int) {
    HOME("main_home", R.string.tv_tab_home),
    GUIDE("main_guide", R.string.tv_tab_guide),
    FAVORITES("main_favorites", R.string.tv_tab_favorites),
    RECENTS("main_recents", R.string.tv_tab_recents),
    ACCOUNT("main_account", R.string.tv_tab_account),
}
