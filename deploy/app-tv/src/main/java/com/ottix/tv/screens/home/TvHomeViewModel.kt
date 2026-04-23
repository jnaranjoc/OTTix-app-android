package com.ottix.tv.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.HomeBanner
import com.ottix.app.domain.model.TenantBundle
import com.ottix.tv.BuildConfig
import com.ottix.tv.di.TvDependencies
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class TvHomeUiState {
    data object Loading : TvHomeUiState()
    data class Error(val message: String) : TvHomeUiState()
    data class Content(val data: TvHomeContent) : TvHomeUiState()
}

data class TvHomeContent(
    val bundle: TenantBundle,
    val banners: List<HomeBanner>,
    val hero: TvHomeHero,
    val featuredChannels: List<Channel>,
    val liveChannels: List<Channel>,
    val favoriteChannels: List<Channel>,
    val recentChannels: List<Channel>,
    val promoChannels: List<Channel>,
    val isAuthenticated: Boolean,
    val favoriteChannelIds: Set<String>,
)

data class TvHomeHero(
    val title: String,
    val subtitle: String?,
    val imageUrl: String?,
    /** Canal asociado al hero (banner o primer destacado con stream). */
    val primaryChannel: Channel?,
)

class TvHomeViewModel(
    private val dependencies: TvDependencies,
) : ViewModel() {
    private val _state = MutableStateFlow<TvHomeUiState>(TvHomeUiState.Loading)
    val state: StateFlow<TvHomeUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = TvHomeUiState.Loading
            try {
                val content =
                    withContext(Dispatchers.IO) {
                        val slug =
                            dependencies.configStore.getActiveTenantSlug()?.trim().orEmpty()
                                .ifBlank { BuildConfig.DEFAULT_TENANT_SLUG.trim() }
                        require(slug.isNotEmpty()) { "Tenant no configurado" }

                        coroutineScope {
                            val bundleDef = async { dependencies.tenantRepository.getTenantBySlug(slug) }
                            val bannersDef = async { dependencies.homeRepository.getHomeBanners(slug) }
                            val promosDef = async { dependencies.homeRepository.getHomePromos(slug) }
                            val featuredDef = async { dependencies.homeRepository.getHomeFeatured(slug) }

                            val bundle = bundleDef.await()
                            require(bundle.access.allowed) { "Acceso al tenant no permitido" }

                            val banners = bannersDef.await()
                            val promos = promosDef.await()
                            val featured = featuredDef.await()

                            val authed = dependencies.authRepository.isAuthenticated()
                            val favorites =
                                if (authed) {
                                    runCatching { dependencies.userLibraryRepository.getFavorites(slug) }
                                        .getOrDefault(emptyList())
                                } else {
                                    emptyList()
                                }
                            val recents =
                                if (authed) {
                                    runCatching { dependencies.userLibraryRepository.getRecents(slug) }
                                        .getOrDefault(emptyList())
                                } else {
                                    emptyList()
                                }

                            val byId = bundle.channels.associateBy { it.id }
                            val featuredChannels =
                                featured.mapNotNull { f -> byId[f.channelId] }
                                    .filter { it.streamUrl.isNotBlank() }
                                    .distinctBy { it.id }

                            val liveChannels =
                                bundle.channels
                                    .filter { it.isLive && it.streamUrl.isNotBlank() }
                                    .ifEmpty {
                                        bundle.channels.filter { it.streamUrl.isNotBlank() }
                                    }
                                    .distinctBy { it.id }

                            val promoChannels =
                                promos
                                    .mapNotNull { p -> p.channelId?.let { id -> byId[id] } }
                                    .filter { it.streamUrl.isNotBlank() }
                                    .distinctBy { it.id }

                            val hero = buildHero(bundle, banners, featuredChannels, liveChannels)
                            val favList = favorites.filter { it.streamUrl.isNotBlank() }
                            val favIds = favList.map { it.id }.toSet()

                            TvHomeContent(
                                bundle = bundle,
                                banners = banners,
                                hero = hero,
                                featuredChannels = featuredChannels,
                                liveChannels = liveChannels,
                                favoriteChannels = favList,
                                recentChannels = recents.filter { it.streamUrl.isNotBlank() },
                                promoChannels = promoChannels,
                                isAuthenticated = authed,
                                favoriteChannelIds = favIds,
                            )
                        }
                    }
                _state.value = TvHomeUiState.Content(content)
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "Error al cargar el inicio"
                _state.value = TvHomeUiState.Error(msg)
            }
        }
    }

    fun toggleFavorite(channel: Channel, favorited: Boolean) {
        viewModelScope.launch {
            try {
                val slug =
                    withContext(Dispatchers.IO) {
                        dependencies.configStore.getActiveTenantSlug()?.trim().orEmpty()
                            .ifBlank { BuildConfig.DEFAULT_TENANT_SLUG.trim() }
                    }
                if (slug.isEmpty()) return@launch
                val updated =
                    withContext(Dispatchers.IO) {
                        dependencies.userLibraryRepository.setFavorite(channel.id, slug, favorited).isSuccess
                    }
                if (!updated) {
                    load()
                    return@launch
                }
                val cur = _state.value
                if (cur !is TvHomeUiState.Content) return@launch
                val nextIds =
                    if (favorited) {
                        cur.data.favoriteChannelIds + channel.id
                    } else {
                        cur.data.favoriteChannelIds - channel.id
                    }
                val nextFavs =
                    if (favorited) {
                        (cur.data.favoriteChannels + channel).distinctBy { it.id }
                    } else {
                        cur.data.favoriteChannels.filterNot { it.id == channel.id }
                    }
                _state.value =
                    TvHomeUiState.Content(
                        cur.data.copy(
                            favoriteChannelIds = nextIds,
                            favoriteChannels = nextFavs,
                        ),
                    )
            } catch (_: Exception) {
                load()
            }
        }
    }

    private fun buildHero(
        bundle: TenantBundle,
        banners: List<HomeBanner>,
        featuredChannels: List<Channel>,
        liveChannels: List<Channel>,
    ): TvHomeHero {
        val tenant = bundle.tenant
        val banner =
            banners
                .filter { it.isActive }
                .sortedBy { it.order }
                .firstOrNull { !it.imageUrl.isNullOrBlank() }

        val bannerChannel =
            banner?.channelId?.let { id ->
                bundle.channels.find { it.id == id && it.streamUrl.isNotBlank() }
            }

        val title =
            banner?.title?.takeIf { it.isNotBlank() }
                ?: tenant.heroTitle?.takeIf { it.isNotBlank() }
                ?: tenant.appName.ifBlank { "VelooxPlus" }

        val subtitle =
            banner?.subtitle?.takeIf { it.isNotBlank() }
                ?: tenant.heroSubtitle?.takeIf { it.isNotBlank() }

        val imageUrl =
            banner?.imageUrl?.takeIf { it.isNotBlank() }
                ?: tenant.splashImageUrl?.takeIf { it.isNotBlank() }
                ?: tenant.logoUrl?.takeIf { it.isNotBlank() }

        val primaryChannel =
            bannerChannel
                ?: featuredChannels.firstOrNull()
                ?: liveChannels.firstOrNull()

        return TvHomeHero(
            title = title,
            subtitle = subtitle,
            imageUrl = imageUrl,
            primaryChannel = primaryChannel,
        )
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvHomeViewModel(dependencies) as T
            }
    }
}
