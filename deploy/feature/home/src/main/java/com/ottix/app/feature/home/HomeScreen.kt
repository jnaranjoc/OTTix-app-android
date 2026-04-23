package com.ottix.app.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ottix.app.core.ui.components.OttErrorPanel
import com.ottix.app.core.ui.components.OttScreenBackground
import com.ottix.app.core.ui.theme.OttSpacing
import com.ottix.app.domain.common.UiState

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onNavigateToLive: (channelId: String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val state = vm.state.collectAsStateWithLifecycle().value

    OttScreenBackground {
        when (state) {
            UiState.Loading -> {
                HomePortalSkeleton(
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.TopCenter),
                )
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    OttErrorPanel(message = state.message)
                }
            }
            is UiState.Success -> {
                val data = state.data
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        BannerSection(
                            tenant = data.tenant,
                            banners = data.banners,
                            onOpenChannel = onNavigateToLive,
                            onSearchClick = onOpenSearch,
                            onProfileClick = onOpenProfile,
                        )
                    }
                    if (data.promos.isNotEmpty()) {
                        item {
                            PromoSection(
                                promos = data.promos,
                                onOpenChannel = onNavigateToLive,
                                modifier = Modifier.padding(
                                    horizontal = OttSpacing.lg,
                                    vertical = OttSpacing.lg,
                                ),
                            )
                        }
                    }
                    if (data.featured.isNotEmpty()) {
                        item {
                            FeaturedSection(
                                items = data.featured,
                                onOpenChannel = onNavigateToLive,
                                modifier = Modifier.padding(
                                    horizontal = OttSpacing.lg,
                                    vertical = OttSpacing.lg,
                                ),
                            )
                        }
                    }
                    item {
                        Box(Modifier.padding(bottom = 88.dp))
                    }
                }
            }
        }
    }
}
