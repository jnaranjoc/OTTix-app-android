package com.ottix.app.di

import android.content.Context
import com.ottix.app.BuildConfig
import com.ottix.app.core.network.AppConfigStore
import com.ottix.app.core.network.MediaUrlResolver
import com.ottix.app.core.network.NetworkFactory
import com.ottix.app.core.network.OttixStartupTrace
import com.ottix.app.core.network.TokenStorage
import com.ottix.app.core.network.api.OttixApiService
import com.ottix.app.core.network.api.getTenantBundleWithFallback
import com.ottix.app.data.mapper.toDomain
import com.ottix.app.data.repository.AuthRepositoryImpl
import com.ottix.app.data.repository.HomeRepositoryImpl
import com.ottix.app.data.repository.TenantRepositoryImpl
import com.ottix.app.data.repository.UserLibraryRepositoryImpl
import com.ottix.app.domain.repository.AuthRepository
import com.ottix.app.domain.repository.HomeRepository
import com.ottix.app.domain.repository.TenantRepository
import com.ottix.app.domain.repository.UserLibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/** Email de QA/demo que ya no debe precargarse vía “Recordar usuario”. */
private const val LEGACY_REMEMBERED_EMAIL_TO_CLEAR = "usuario1@veloox.plus"

class AppContainer(context: Context) {
    private val tokenStorage = TokenStorage(context)

    private val _authSessionEpoch = MutableStateFlow(0)
    val authSessionEpoch: StateFlow<Int> = _authSessionEpoch.asStateFlow()

    /** Solo fallo de refresh / 401 irrecuperable (no login/logout explícito). */
    private val _invalidSessionEpoch = MutableStateFlow(0)
    val invalidSessionEpoch: StateFlow<Int> = _invalidSessionEpoch.asStateFlow()

    val configStore = AppConfigStore(context)

    init {
        OttixStartupTrace.mark("appContainer_init_legacy_remember_begin")
        runBlocking(Dispatchers.IO) {
            OttixStartupTrace.mark("appContainer_datastore_getLoginRememberPrefs_begin")
            val (_, email) = configStore.getLoginRememberPrefs()
            OttixStartupTrace.mark("appContainer_datastore_getLoginRememberPrefs_done")
            if (email.equals(LEGACY_REMEMBERED_EMAIL_TO_CLEAR, ignoreCase = true)) {
                OttixStartupTrace.mark("appContainer_datastore_clearLoginRememberPrefs_begin")
                configStore.clearLoginRememberPrefs()
                OttixStartupTrace.mark("appContainer_datastore_clearLoginRememberPrefs_done")
            }
        }
        OttixStartupTrace.mark("appContainer_init_legacy_remember_end")
    }

    private fun onSessionInvalidated() {
        _invalidSessionEpoch.value += 1
    }

    /** Tras manejar la navegación a login por refresh fallido, evita re-disparar el efecto con el mismo contador. */
    fun resetInvalidSessionSignal() {
        _invalidSessionEpoch.value = 0
    }

    private fun createApiClient(baseUrl: String): OttixApiService =
        NetworkFactory.create(
            baseUrl = baseUrl,
            tokenStorage = tokenStorage,
            onSessionInvalidated = { onSessionInvalidated() },
        )

    /** Descubrimiento inicial: timeouts algo más cortos para no dejar la pantalla colgada tanto tiempo. */
    private fun createBootstrapApiClient(baseUrl: String): OttixApiService =
        NetworkFactory.create(
            baseUrl = baseUrl,
            tokenStorage = tokenStorage,
            onSessionInvalidated = { onSessionInvalidated() },
            connectTimeoutSeconds = 8,
            readTimeoutSeconds = 12,
            writeTimeoutSeconds = 12,
        )

    @Volatile
    private var api = runCatching {
        // Evitar runBlocking en Main: DataStore + hilo principal puede bloquear o ANR en dispositivos reales.
        OttixStartupTrace.mark("appContainer_initialApi_getBaseUrlOrNull_begin")
        val savedBase = runBlocking(Dispatchers.IO) { configStore.getBaseUrlOrNull() }
        OttixStartupTrace.mark("appContainer_initialApi_getBaseUrlOrNull_done hasBase=${savedBase != null}")
        savedBase?.let {
            OttixStartupTrace.mark("appContainer_initialApi_createClient_begin")
            createApiClient(it).also {
                OttixStartupTrace.mark("appContainer_initialApi_createClient_done")
            }
        }
    }.getOrNull()

    fun applyBaseUrl(baseUrl: String) {
        OttixStartupTrace.mark("applyBaseUrl_begin rawLen=${baseUrl.length}")
        val trimmed = baseUrl.trim().trimEnd('/')
        val lower = trimmed.lowercase()
        require(lower.startsWith("http://") || lower.startsWith("https://")) {
            "Base URL invalida: usa http:// o https:// al inicio (ej. http://192.168.1.50:3000)"
        }
        val schemeLen = if (lower.startsWith("https://")) 8 else 7
        val sanitized = trimmed.substring(0, schemeLen).lowercase() + trimmed.substring(schemeLen)
        OttixStartupTrace.mark("applyBaseUrl_datastore_setBaseUrl_begin")
        runBlocking(Dispatchers.IO) { configStore.setBaseUrl(sanitized) }
        OttixStartupTrace.mark("applyBaseUrl_datastore_setBaseUrl_done")
        OttixStartupTrace.mark("applyBaseUrl_createFinalApiClient_begin")
        api = createApiClient(sanitized)
        OttixStartupTrace.mark("applyBaseUrl_createFinalApiClient_done")
    }

    /** Tras elegir tenant en multitenant: slug ya en DataStore; recrea el cliente HTTP. */
    fun refreshApiAfterTenantSelection() {
        val base = runBlocking(Dispatchers.IO) { configStore.getBaseUrlOrNull() } ?: return
        applyBaseUrl(base)
    }

    private fun requireApi() = requireNotNull(api) { "Configura la Base URL antes de consumir backend." }

    val tenantRepository: TenantRepository by lazy { TenantRepositoryImpl(::requireApi, configStore) }
    val homeRepository: HomeRepository by lazy { HomeRepositoryImpl(::requireApi, configStore) }
    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(::requireApi, tokenStorage, configStore) { _authSessionEpoch.value += 1 }
    }
    val userLibraryRepository: UserLibraryRepository by lazy {
        UserLibraryRepositoryImpl(::requireApi, configStore, tenantRepository)
    }

    /**
     * Descubrimiento de tenant: [BuildConfig.BOOTSTRAP_BASE_URL] + [BuildConfig.DEFAULT_TENANT_SLUG].
     * API en raíz del host (`/api/...`, sin `/t/` en la ruta); tenant solo en JSON donde aplique.
     * Si el tenant envía [apiBaseUrl], se usa como base (mismo host público que Nginx).
     */
    suspend fun bootstrapTenant(): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                OttixStartupTrace.mark("bootstrapTenant_begin")
                val slug = BuildConfig.DEFAULT_TENANT_SLUG.trim()
                require(slug.isNotEmpty()) { "DEFAULT_TENANT_SLUG vacío" }
                OttixStartupTrace.mark("bootstrapTenant_slug_resolved slug=$slug")
                val bootstrapUrl = BuildConfig.BOOTSTRAP_BASE_URL.trim().trimEnd('/')
                require(bootstrapUrl.isNotEmpty()) { "BOOTSTRAP_BASE_URL vacío" }
                OttixStartupTrace.mark("bootstrapTenant_createBootstrapClient_begin")
                val bootstrapApi = createBootstrapApiClient(bootstrapUrl)
                OttixStartupTrace.mark("bootstrapTenant_createBootstrapClient_done")
                OttixStartupTrace.mark("bootstrapTenant_http_getTenantBundleWithFallback_begin")
                val bundleDto = bootstrapApi.getTenantBundleWithFallback(slug)
                OttixStartupTrace.mark("bootstrapTenant_http_getTenantBundleWithFallback_done")
                OttixStartupTrace.mark("bootstrapTenant_parse_bundleDto_begin")
                val tenantDto = bundleDto.tenant ?: error("Respuesta sin tenant")
                val resolvedBase =
                    tenantDto.apiBaseUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: bootstrapUrl
                OttixStartupTrace.mark("bootstrapTenant_parse_bundleDto_done resolvedBaseLen=${resolvedBase.length}")
                OttixStartupTrace.mark("bootstrapTenant_datastore_setActiveTenantSlug_begin")
                configStore.setActiveTenantSlug(slug)
                OttixStartupTrace.mark("bootstrapTenant_datastore_setActiveTenantSlug_done")
                val webOrigin =
                    BuildConfig.TENANT_WEB_ORIGIN.trim().takeIf { it.isNotEmpty() }
                        ?: MediaUrlResolver.httpOrigin(bootstrapUrl)
                configStore.setTenantWebOrigin(webOrigin)
                applyBaseUrl(resolvedBase)
                OttixStartupTrace.mark("bootstrapTenant_toDomain_begin")
                val domainBundle = bundleDto.toDomain()
                OttixStartupTrace.mark("bootstrapTenant_toDomain_done")
                OttixStartupTrace.mark("bootstrapTenant_applyTenantBundle_begin")
                tenantRepository.applyTenantBundle(slug, domainBundle)
                OttixStartupTrace.mark("bootstrapTenant_applyTenantBundle_done")
                OttixStartupTrace.mark("bootstrapTenant_success")
                Unit
            }
        }
}
