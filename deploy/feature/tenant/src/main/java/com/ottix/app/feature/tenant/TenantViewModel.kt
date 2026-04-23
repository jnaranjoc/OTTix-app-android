package com.ottix.app.feature.tenant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.model.TenantBundle
import com.ottix.app.domain.model.TenantSummary
import com.ottix.app.domain.repository.TenantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TenantViewModel(
    private val tenantRepository: TenantRepository,
) : ViewModel() {
    private val _tenants = MutableStateFlow<UiState<List<TenantSummary>>>(UiState.Error("Configura Base URL y carga tenants"))
    val tenants: StateFlow<UiState<List<TenantSummary>>> = _tenants.asStateFlow()

    private val _tenantBundle = MutableStateFlow<UiState<TenantBundle>>(UiState.Loading)
    val tenantBundle: StateFlow<UiState<TenantBundle>> = _tenantBundle.asStateFlow()

    fun loadTenants() {
        viewModelScope.launch {
            _tenants.value = UiState.Loading
            _tenants.value = runCatching { tenantRepository.getTenants() }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message ?: "Error de red cargando tenants") },
                )
        }
    }

    fun selectTenant(slug: String) {
        viewModelScope.launch {
            _tenantBundle.value = UiState.Loading
            _tenantBundle.value = runCatching {
                tenantRepository.setActiveTenant(slug)
                tenantRepository.getTenantBySlug(slug)
            }.fold(onSuccess = { UiState.Success(it) }, onFailure = { UiState.Error("Tenant inexistente o error de red") })
        }
    }

    companion object {
        fun factory(tenantRepository: TenantRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TenantViewModel(tenantRepository) as T
                }
            }
    }
}
