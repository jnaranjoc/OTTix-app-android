package com.ottix.tv.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ottix.app.core.network.DataUriCoilModel
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.app.domain.model.Channel
import com.ottix.tv.R
import com.ottix.tv.components.TvEmptyState
import com.ottix.tv.components.TvHero
import com.ottix.tv.components.TvPill
import com.ottix.tv.components.TvRow
import com.ottix.tv.di.TvDependencies
import com.ottix.tv.ui.TvLayout

private val HomeLoadingLogoHeight = 80.dp
private val HomeLoadingSpinnerSize = 34.dp
private val HomeLoadingSpinnerStroke = 2.5.dp

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvHomeScreen(
    dependencies: TvDependencies,
    branding: TenantBrandingPersisted?,
    onOpenChannel: (Channel) -> Unit,
    viewModelStoreOwner: ViewModelStoreOwner? = null,
    refreshEpoch: Int = 0,
    /** Pestaña activa (barra superior) para DPAD ↑ desde el CTA del hero. */
    tabsUpFocusRequester: FocusRequester? = null,
    /** Permite a la shell ocultar elementos de chrome mientras Home está cargando. */
    onLoadingStateChanged: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    val owner = viewModelStoreOwner ?: checkNotNull(LocalViewModelStoreOwner.current)
    val heroFocusRequester = remember { FocusRequester() }
    var heroInitialFocusDone by remember { mutableStateOf(false) }
    val logoData = remember(branding?.logoUrl) { DataUriCoilModel.toCoilData(branding?.logoUrl) }
    val vm: TvHomeViewModel =
        viewModel(
            viewModelStoreOwner = owner,
            factory = TvHomeViewModel.factory(dependencies),
        )
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.load()
    }

    LaunchedEffect(refreshEpoch) {
        if (refreshEpoch > 0) {
            vm.load()
        }
    }

    LaunchedEffect(state) {
        onLoadingStateChanged(state is TvHomeUiState.Loading)
        if (state is TvHomeUiState.Content && !heroInitialFocusDone) {
            heroInitialFocusDone = true
            kotlinx.coroutines.delay(100)
            runCatching { heroFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        when (val s = state) {
            TvHomeUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 40.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (logoData != null) {
                        AsyncImage(
                            model =
                                ImageRequest.Builder(ctx)
                                    .data(logoData)
                                    .crossfade(durationMillis = 220)
                                    .build(),
                            contentDescription = null,
                            modifier =
                                Modifier
                                    .height(HomeLoadingLogoHeight)
                                    .padding(bottom = 20.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    CircularProgressIndicator(
                        modifier = Modifier.size(HomeLoadingSpinnerSize),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = HomeLoadingSpinnerStroke,
                    )
                }
            }

            is TvHomeUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 40.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = s.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TvPill(
                        label = stringResource(R.string.tv_home_retry),
                        onClick = vm::load,
                        modifier = Modifier.padding(top = 20.dp),
                    )
                }
            }

            is TvHomeUiState.Content -> {
                val data = s.data
                val firstRowFocusAnchor = remember { FocusRequester() }
                val firstRowSlot =
                    remember(
                        data.featuredChannels,
                        data.liveChannels,
                        data.promoChannels,
                        data.isAuthenticated,
                        data.favoriteChannels,
                        data.recentChannels,
                    ) {
                        when {
                            data.featuredChannels.isNotEmpty() -> "featured"
                            data.liveChannels.isNotEmpty() -> "live"
                            data.promoChannels.isNotEmpty() -> "promos"
                            data.isAuthenticated && data.favoriteChannels.isNotEmpty() -> "favorites"
                            data.isAuthenticated && data.recentChannels.isNotEmpty() -> "recents"
                            else -> null
                        }
                    }
                val linkHeroDownToFirstRow =
                    firstRowSlot != null && data.hero.primaryChannel != null
                val appLabel =
                    branding?.appName?.takeIf { it.isNotBlank() }
                        ?: data.bundle.tenant.appName.ifBlank { "VelooxPlus" }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding =
                        PaddingValues(
                            top = TvLayout.HomeLazyTop,
                            bottom = TvLayout.HomeLazyBottom,
                        ),
                    verticalArrangement = Arrangement.spacedBy(TvLayout.HomeSectionGap),
                ) {
                    item(key = "header") {
                        Text(
                            text = appLabel,
                            modifier =
                                Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    item(key = "hero") {
                        TvHero(
                            title = data.hero.title,
                            subtitle = data.hero.subtitle,
                            imageUrl = data.hero.imageUrl,
                            primaryChannel = data.hero.primaryChannel,
                            onWatchLive = onOpenChannel,
                            watchFocusRequester = heroFocusRequester,
                            firstRowBelowFocusRequester =
                                if (linkHeroDownToFirstRow) {
                                    firstRowFocusAnchor
                                } else {
                                    null
                                },
                            tabsUpFocusRequester = tabsUpFocusRequester,
                            tenantLogoUrl = branding?.logoUrl,
                            modifier =
                                Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
                        )
                    }

                    if (data.featuredChannels.isNotEmpty()) {
                        item(key = "row_featured") {
                            TvRow(
                                title = stringResource(R.string.tv_row_featured),
                                channels = data.featuredChannels,
                                onChannelClick = onOpenChannel,
                                favoriteChannelIds = data.favoriteChannelIds,
                                onToggleFavorite =
                                    if (data.isAuthenticated) {
                                        vm::toggleFavorite
                                    } else {
                                        null
                                    },
                                firstItemFocusRequester =
                                    if (firstRowSlot == "featured") {
                                        firstRowFocusAnchor
                                    } else {
                                        null
                                    },
                                firstItemUpFocusRequester =
                                    if (linkHeroDownToFirstRow && firstRowSlot == "featured") {
                                        heroFocusRequester
                                    } else {
                                        null
                                    },
                            )
                        }
                    }

                    item(key = "row_live") {
                        if (data.liveChannels.isEmpty()) {
                            Text(
                                text = stringResource(R.string.tv_home_empty_row),
                                modifier =
                                    Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            )
                        } else {
                            TvRow(
                                title = stringResource(R.string.tv_row_live),
                                channels = data.liveChannels,
                                onChannelClick = onOpenChannel,
                                favoriteChannelIds = data.favoriteChannelIds,
                                onToggleFavorite =
                                    if (data.isAuthenticated) {
                                        vm::toggleFavorite
                                    } else {
                                        null
                                    },
                                firstItemFocusRequester =
                                    if (firstRowSlot == "live") {
                                        firstRowFocusAnchor
                                    } else {
                                        null
                                    },
                                firstItemUpFocusRequester =
                                    if (linkHeroDownToFirstRow && firstRowSlot == "live") {
                                        heroFocusRequester
                                    } else {
                                        null
                                    },
                            )
                        }
                    }

                    if (data.promoChannels.isNotEmpty()) {
                        item(key = "row_promos") {
                            TvRow(
                                title = stringResource(R.string.tv_row_promos),
                                channels = data.promoChannels,
                                onChannelClick = onOpenChannel,
                                favoriteChannelIds = data.favoriteChannelIds,
                                onToggleFavorite =
                                    if (data.isAuthenticated) {
                                        vm::toggleFavorite
                                    } else {
                                        null
                                    },
                                firstItemFocusRequester =
                                    if (firstRowSlot == "promos") {
                                        firstRowFocusAnchor
                                    } else {
                                        null
                                    },
                                firstItemUpFocusRequester =
                                    if (linkHeroDownToFirstRow && firstRowSlot == "promos") {
                                        heroFocusRequester
                                    } else {
                                        null
                                    },
                            )
                        }
                    }

                    item(key = "row_favorites") {
                        if (!data.isAuthenticated) {
                            TvEmptyState(
                                title = stringResource(R.string.tv_session_required_title),
                                message = stringResource(R.string.tv_session_required_message),
                                modifier =
                                    Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
                            )
                        } else if (data.favoriteChannels.isEmpty()) {
                            TvEmptyState(
                                title = stringResource(R.string.tv_favorites_empty_title),
                                message = stringResource(R.string.tv_favorites_empty_message),
                                modifier =
                                    Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
                            )
                        } else {
                            TvRow(
                                title = stringResource(R.string.tv_row_favorites),
                                channels = data.favoriteChannels,
                                onChannelClick = onOpenChannel,
                                favoriteChannelIds = data.favoriteChannelIds,
                                onToggleFavorite = vm::toggleFavorite,
                                firstItemFocusRequester =
                                    if (firstRowSlot == "favorites") {
                                        firstRowFocusAnchor
                                    } else {
                                        null
                                    },
                                firstItemUpFocusRequester =
                                    if (linkHeroDownToFirstRow && firstRowSlot == "favorites") {
                                        heroFocusRequester
                                    } else {
                                        null
                                    },
                            )
                        }
                    }

                    item(key = "row_recents") {
                        if (!data.isAuthenticated) {
                            TvEmptyState(
                                title = stringResource(R.string.tv_session_required_title),
                                message = stringResource(R.string.tv_session_required_message),
                                modifier =
                                    Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
                            )
                        } else if (data.recentChannels.isEmpty()) {
                            TvEmptyState(
                                title = stringResource(R.string.tv_recents_empty_title),
                                message = stringResource(R.string.tv_recents_empty_message),
                                modifier =
                                    Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
                            )
                        } else {
                            TvRow(
                                title = stringResource(R.string.tv_row_recents),
                                channels = data.recentChannels,
                                onChannelClick = onOpenChannel,
                                favoriteChannelIds = data.favoriteChannelIds,
                                onToggleFavorite = null,
                                firstItemFocusRequester =
                                    if (firstRowSlot == "recents") {
                                        firstRowFocusAnchor
                                    } else {
                                        null
                                    },
                                firstItemUpFocusRequester =
                                    if (linkHeroDownToFirstRow && firstRowSlot == "recents") {
                                        heroFocusRequester
                                    } else {
                                        null
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}
