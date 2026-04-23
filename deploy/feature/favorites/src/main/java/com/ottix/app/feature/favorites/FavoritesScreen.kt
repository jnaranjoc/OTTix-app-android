package com.ottix.app.feature.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ottix.app.core.ui.components.ChannelCardPremium
import com.ottix.app.core.ui.components.EmptyState
import com.ottix.app.core.ui.components.OttScreenBackground

@Composable
fun FavoritesScreen(
    vm: FavoritesViewModel,
    isFavoritesTabVisible: Boolean,
    authSessionEpoch: Int,
    onOpenChannel: (String) -> Unit,
    onOpenAccount: () -> Unit,
) {
    val state = vm.state.collectAsStateWithLifecycle().value
    LaunchedEffect(isFavoritesTabVisible, authSessionEpoch) {
        if (isFavoritesTabVisible) vm.load()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val favoriteMsg = vm.favoriteUserMessage.collectAsStateWithLifecycle().value
    LaunchedEffect(favoriteMsg) {
        val m = favoriteMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(m)
        vm.consumeFavoriteUserMessage()
    }

    OttScreenBackground {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            when (state) {
                FavoritesUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                FavoritesUiState.NeedsLogin -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EmptyState(
                            icon = Icons.Outlined.FavoriteBorder,
                            title = "Inicia sesión",
                            message = "Los favoritos están vinculados a tu cuenta. Entra desde Cuenta para verlos aquí y sincronizarlos con la web.",
                            modifier = Modifier,
                        )
                        TextButton(onClick = onOpenAccount) {
                            Text("Ir a Cuenta")
                        }
                    }
                }
                is FavoritesUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(onClick = onOpenAccount) {
                            Text("Ir a Cuenta")
                        }
                    }
                }
                is FavoritesUiState.Ready -> {
                    if (state.channels.isEmpty()) {
                        EmptyState(
                            icon = Icons.Outlined.FavoriteBorder,
                            title = "Aún no tienes favoritos",
                            message = "Desde En vivo o Inicio, marca canales para verlos aquí.",
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(state.channels, key = { it.id }) { ch ->
                                ChannelCardPremium(
                                    title = ch.name,
                                    category = ch.category,
                                    isLive = ch.isLive,
                                    posterUrl = ch.posterUrl,
                                    selected = false,
                                    onClick = { onOpenChannel(ch.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                    isFavorite = true,
                                    onFavoriteClick = { vm.removeFavorite(ch.id) },
                                )
                            }
                        }
                    }
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
