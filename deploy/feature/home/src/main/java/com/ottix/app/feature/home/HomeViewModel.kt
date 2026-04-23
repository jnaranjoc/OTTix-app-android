package com.ottix.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.repository.HomeRepository
import com.ottix.app.domain.repository.TenantRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(
    private val tenantRepository: TenantRepository,
    private val homeRepository: HomeRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<HomeUi>>(UiState.Loading)
    val state: StateFlow<UiState<HomeUi>> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val keepContentVisible = _state.value is UiState.Success
            if (!keepContentVisible) {
                _state.value = UiState.Loading
            }
            try {
                _state.value = withContext(Dispatchers.IO) {
                    runCatching {
                        val slug = requireNotNull(tenantRepository.getActiveTenantSlug())
                        coroutineScope {
                            val tenantDeferred = async { tenantRepository.getTenantBySlug(slug) }
                            val bannersDeferred = async {
                                runCatching { homeRepository.getHomeBanners(slug) }.getOrDefault(emptyList())
                            }
                            val promosDeferred = async {
                                runCatching { homeRepository.getHomePromos(slug) }.getOrDefault(emptyList())
                            }
                            val featuredDeferred = async {
                                runCatching { homeRepository.getHomeFeatured(slug) }.getOrDefault(emptyList())
                            }
                            val bundle = tenantDeferred.await()
                            val banners = bannersDeferred.await()
                            val promos = promosDeferred.await()
                            val featuredRaw = featuredDeferred.await()

                            val bannersUi = banners
                                .filter { it.isActive }
                                .sortedBy { it.order }
                            val promosUi = promos.filter { it.isActive }.sortedBy { it.order }
                            val featured = featuredRaw.sortedBy { it.order }

                            HomeUi(
                                tenant = bundle.tenant,
                                banners = bannersUi,
                                promos = promosUi,
                                featured = featured,
                            )
                        }
                    }.fold(
                        onSuccess = { UiState.Success(it) },
                        onFailure = { UiState.Error("No se pudo cargar Inicio") },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    companion object {
        fun factory(
            tenantRepository: TenantRepository,
            homeRepository: HomeRepository,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    HomeViewModel(tenantRepository, homeRepository) as T
            }
    }
}
