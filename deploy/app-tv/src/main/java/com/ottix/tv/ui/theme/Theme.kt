package com.ottix.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun OTTixAndroidTheme(
    tenantTheme: TenantTheme = TenantTheme.default(),
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(tenantTheme) { tenantTheme.toTvDarkColorScheme() }
    CompositionLocalProvider(LocalTenantTheme provides tenantTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
