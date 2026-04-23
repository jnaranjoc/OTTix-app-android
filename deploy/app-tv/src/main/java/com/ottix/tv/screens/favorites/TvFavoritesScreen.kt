package com.ottix.tv.screens.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.app.domain.model.Channel
import com.ottix.tv.R
import com.ottix.tv.components.TvEmptyState
import com.ottix.tv.components.TvPill
import com.ottix.tv.components.TvRow
import com.ottix.tv.di.TvDependencies

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvFavoritesScreen(
    dependencies: TvDependencies,
    onOpenChannel: (Channel) -> Unit,
    /** Pestaña Favoritos (barra superior) para DPAD ↑ desde fila o reintentar. */
    tabsUpFocusRequester: FocusRequester? = null,
) {
    val vm: TvFavoritesViewModel = viewModel(factory = TvFavoritesViewModel.factory(dependencies))
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.load()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .padding(top = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.tv_favorites_title),
            modifier = Modifier.padding(horizontal = 48.dp),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        when (val s = state) {
            TvFavoritesUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(48.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is TvFavoritesUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(48.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = s.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TvPill(
                        label = stringResource(R.string.tv_home_retry),
                        onClick = vm::load,
                        modifier = Modifier.padding(top = 16.dp),
                        upFocusRequester = tabsUpFocusRequester,
                    )
                }
            }

            is TvFavoritesUiState.Content -> {
                if (!s.isAuthenticated) {
                    TvEmptyState(
                        title = stringResource(R.string.tv_session_required_title),
                        message = stringResource(R.string.tv_session_required_message),
                        modifier = Modifier.padding(top = 32.dp),
                    )
                } else if (s.channels.isEmpty()) {
                    TvEmptyState(
                        title = stringResource(R.string.tv_favorites_empty_title),
                        message = stringResource(R.string.tv_favorites_empty_message),
                        modifier = Modifier.padding(top = 32.dp),
                    )
                } else {
                    TvRow(
                        title = stringResource(R.string.tv_row_favorites),
                        channels = s.channels,
                        onChannelClick = onOpenChannel,
                        favoriteChannelIds = s.favoriteChannelIds,
                        onToggleFavorite = vm::toggleFavorite,
                        modifier = Modifier.padding(top = 24.dp),
                        firstItemUpFocusRequester = tabsUpFocusRequester,
                    )
                }
            }
        }
    }
}
