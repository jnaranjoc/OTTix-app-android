package com.ottix.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.ottix.tv.di.TvDependencies
import com.ottix.tv.navigation.TvNavHost

@Composable
fun TvApp() {
    val context = LocalContext.current
    val dependencies = remember(context) { TvDependencies(context.applicationContext) }
    TvNavHost(dependencies = dependencies)
}
