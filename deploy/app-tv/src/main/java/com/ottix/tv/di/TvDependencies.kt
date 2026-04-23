package com.ottix.tv.di

import android.content.Context
import com.ottix.app.core.network.AppConfigStore
import com.ottix.app.core.network.MediaUrlResolver
import com.ottix.app.core.network.NetworkFactory
import com.ottix.app.core.network.TokenStorage
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.app.core.network.api.OttixApiService
import com.ottix.app.core.network.api.getTenantBundleWithFallback
import com.ottix.app.data.mapper.toDomain
import com.ottix.app.data.repository.AuthRepositoryImpl
import com.ottix.app.data.repository.DeviceManagementRepositoryImpl
import com.ottix.app.data.repository.HomeRepositoryImpl
import com.ottix.app.data.repository.TenantRepositoryImpl
import com.ottix.app.data.repository.UserLibraryRepositoryImpl
import com.ottix.app.domain.repository.AuthRepository
import com.ottix.app.domain.repository.DeviceManagementRepository
import com.ottix.app.domain.repository.HomeRepository
import com.ottix.app.domain.repository.TenantRepository
import com.ottix.app.domain.repository.UserLibraryRepository
import com.ottix.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TvDependencies(context: Context) {
    val configStore = AppConfigStore(context)
    private val tokenStorage = TokenStorage(context)
    private var api: OttixApiService? = null
    private var deviceManagementApi: OttixApiService? = null
    /** Base URL del tenant tras [bootstrapTenantAndBranding]; lectura síncrona para APIs sin corrutina. */
    private var bootstrappedBaseUrl: String? = null

    private fun createApi(baseUrl: String): OttixApiService =
        NetworkFactory.create(
            baseUrl = baseUrl,
            tokenStorage = tokenStorage,
        )

    private fun requireApi(): OttixApiService =
        requireNotNull(api) { "API no inicializada. Ejecuta bootstrap primero." }

    private fun requireDeviceManagementApi(): OttixApiService {
        if (deviceManagementApi == null) {
            val base =
                bootstrappedBaseUrl?.trim()?.takeIf { it.isNotBlank() }
                    ?: error("API no inicializada. Ejecuta bootstrap primero.")
            deviceManagementApi = NetworkFactory.createUnauthenticatedOttixApi(base)
        }
        return deviceManagementApi!!
    }

    val tenantRepository: TenantRepository by lazy { TenantRepositoryImpl(::requireApi, configStore) }
    val homeRepository: HomeRepository by lazy { HomeRepositoryImpl(::requireApi, configStore) }
    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            apiProvider = ::requireApi,
            tokenStorage = tokenStorage,
            configStore = configStore,
        )
    }
    val userLibraryRepository: UserLibraryRepository by lazy {
        UserLibraryRepositoryImpl(::requireApi, configStore, tenantRepository)
    }

    val deviceManagementRepository: DeviceManagementRepository by lazy {
        DeviceManagementRepositoryImpl(requireDeviceManagementApi(), configStore)
    }

    suspend fun bootstrapTenantAndBranding(): Result<TenantBrandingPersisted> =
        withContext(Dispatchers.IO) {
            runCatching {
                val slug = BuildConfig.DEFAULT_TENANT_SLUG.trim().ifBlank { "veloox-plus" }
                val bootstrapUrl = BuildConfig.BOOTSTRAP_BASE_URL.trim().trimEnd('/')
                require(bootstrapUrl.isNotBlank()) { "BOOTSTRAP_BASE_URL vacío" }

                val bootstrapApi = createApi(bootstrapUrl)
                val bundle = bootstrapApi.getTenantBundleWithFallback(slug)
                val tenantDto = bundle.tenant ?: error("Respuesta sin tenant")
                val finalBase =
                    tenantDto.apiBaseUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotBlank() } ?: bootstrapUrl

                configStore.setActiveTenantSlug(slug)
                val webOrigin =
                    BuildConfig.TENANT_WEB_ORIGIN.trim().takeIf { it.isNotEmpty() }
                        ?: MediaUrlResolver.httpOrigin(bootstrapUrl)
                configStore.setTenantWebOrigin(webOrigin)
                configStore.setBaseUrl(finalBase)
                bootstrappedBaseUrl = finalBase
                api = createApi(finalBase)
                tenantRepository.applyTenantBundle(slug, bundle.toDomain())
                configStore.getTenantBranding()
            }
        }

    suspend fun isAuthenticated(): Boolean = withContext(Dispatchers.IO) { authRepository.isAuthenticated() }
}
