package com.ottix.app.core.network

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.configStore by preferencesDataStore("ottix_config")

class AppConfigStore(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("base_url")
    private val tenantSlugKey = stringPreferencesKey("active_tenant_slug")
    private val tenantPrimaryKey = stringPreferencesKey("tenant_primary_color_hex")
    private val tenantAccentKey = stringPreferencesKey("tenant_accent_color_hex")
    private val tenantBackgroundKey = stringPreferencesKey("tenant_background_color_hex")
    private val tenantAppNameKey = stringPreferencesKey("tenant_app_name")
    private val tenantSplashUrlKey = stringPreferencesKey("tenant_splash_url")
    private val tenantLogoUrlKey = stringPreferencesKey("tenant_logo_url")
    private val tenantLogoDisplayModeKey = stringPreferencesKey("tenant_logo_display_mode")
    /** Origen del portal (scheme://host:port) para prefijar rutas `/tenant-media/...` del logo. */
    private val tenantWebOriginKey = stringPreferencesKey("tenant_web_origin")
    private val tenantShowNameInSidebarKey = booleanPreferencesKey("tenant_show_name_in_sidebar")
    private val rememberMeKey = booleanPreferencesKey("login_remember_me")
    private val rememberedEmailKey = stringPreferencesKey("login_remembered_email")

    suspend fun setBaseUrl(url: String) {
        context.configStore.edit { it[baseUrlKey] = url.trimEnd('/') }
    }

    suspend fun getBaseUrlOrThrow(): String {
        val url = context.configStore.data.map { it[baseUrlKey] }.first()
        require(!url.isNullOrBlank()) { "Base URL is required and cannot be hardcoded." }
        return url
    }

    suspend fun getBaseUrlOrNull(): String? =
        context.configStore.data.map { it[baseUrlKey]?.trim()?.takeIf { u -> u.isNotEmpty() } }.first()

    suspend fun setActiveTenantSlug(slug: String) {
        context.configStore.edit { it[tenantSlugKey] = slug }
    }

    suspend fun getActiveTenantSlug(): String? =
        context.configStore.data.map { it[tenantSlugKey] }.first()

    suspend fun setTenantWebOrigin(origin: String?) {
        context.configStore.edit { prefs ->
            val o = origin?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
            if (o == null) prefs.remove(tenantWebOriginKey) else prefs[tenantWebOriginKey] = o
        }
    }

    suspend fun getTenantWebOriginOrNull(): String? =
        context.configStore.data.map { it[tenantWebOriginKey]?.trim()?.takeIf { o -> o.isNotEmpty() } }.first()

    /** Persiste colores del tenant para restaurar [MaterialTheme] tras rotación / recreación de Activity. */
    suspend fun setTenantThemeColors(primaryHex: String?, accentHex: String?, backgroundHex: String?) {
        context.configStore.edit { prefs ->
            listOf(
                tenantPrimaryKey to primaryHex,
                tenantAccentKey to accentHex,
                tenantBackgroundKey to backgroundHex,
            ).forEach { (key, value) ->
                val v = value?.trim()?.takeIf { it.isNotEmpty() }
                if (v == null) prefs.remove(key) else prefs[key] = v
            }
        }
    }

    suspend fun getTenantThemeColors(): TenantThemeColorsPersisted {
        val prefs = context.configStore.data.first()
        return TenantThemeColorsPersisted(
            primaryHex = prefs[tenantPrimaryKey]?.takeIf { it.isNotBlank() },
            accentHex = prefs[tenantAccentKey]?.takeIf { it.isNotBlank() },
            backgroundHex = prefs[tenantBackgroundKey]?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun clearTenantThemeColors() {
        context.configStore.edit { prefs ->
            prefs.remove(tenantPrimaryKey)
            prefs.remove(tenantAccentKey)
            prefs.remove(tenantBackgroundKey)
        }
    }

    /** Nombre, splash y logo persistidos tras cargar el tenant (branding público). */
    suspend fun setTenantBranding(
        appName: String?,
        splashUrl: String?,
        showSidebarAppName: Boolean,
        logoUrl: String? = null,
        logoDisplayMode: String? = null,
    ) {
        context.configStore.edit { prefs ->
            val n = appName?.trim()?.takeIf { it.isNotEmpty() }
            if (n == null) prefs.remove(tenantAppNameKey) else prefs[tenantAppNameKey] = n
            val s = splashUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (s == null) prefs.remove(tenantSplashUrlKey) else prefs[tenantSplashUrlKey] = s
            val logo = logoUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (logo == null) prefs.remove(tenantLogoUrlKey) else prefs[tenantLogoUrlKey] = logo
            val mode = logoDisplayMode?.trim()?.takeIf { it.isNotEmpty() }
            if (mode == null) prefs.remove(tenantLogoDisplayModeKey) else prefs[tenantLogoDisplayModeKey] = mode
            prefs[tenantShowNameInSidebarKey] = showSidebarAppName
        }
    }

    suspend fun getTenantBranding(): TenantBrandingPersisted {
        val prefs = context.configStore.data.first()
        return TenantBrandingPersisted(
            appName = prefs[tenantAppNameKey]?.takeIf { it.isNotBlank() },
            splashUrl = prefs[tenantSplashUrlKey]?.takeIf { it.isNotBlank() },
            logoUrl = prefs[tenantLogoUrlKey]?.takeIf { it.isNotBlank() },
            logoDisplayMode = prefs[tenantLogoDisplayModeKey]?.takeIf { it.isNotBlank() },
            showSidebarAppName = prefs[tenantShowNameInSidebarKey] ?: true,
        )
    }

    suspend fun clearTenantBranding() {
        context.configStore.edit { prefs ->
            prefs.remove(tenantAppNameKey)
            prefs.remove(tenantSplashUrlKey)
            prefs.remove(tenantLogoUrlKey)
            prefs.remove(tenantLogoDisplayModeKey)
            prefs.remove(tenantWebOriginKey)
            prefs.remove(tenantShowNameInSidebarKey)
        }
    }

    /** Solo cliente: recordar email; nunca contraseña. */
    suspend fun getLoginRememberPrefs(): Pair<Boolean, String> {
        val prefs = context.configStore.data.first()
        return Pair(
            prefs[rememberMeKey] ?: false,
            prefs[rememberedEmailKey]?.trim().orEmpty(),
        )
    }

    suspend fun setLoginRememberPrefs(rememberMe: Boolean, email: String) {
        context.configStore.edit { ed ->
            if (rememberMe) {
                ed[rememberMeKey] = true
                val e = email.trim()
                if (e.isNotEmpty()) ed[rememberedEmailKey] = e else ed.remove(rememberedEmailKey)
            } else {
                ed[rememberMeKey] = false
                ed.remove(rememberedEmailKey)
            }
        }
    }

    suspend fun clearLoginRememberPrefs() {
        context.configStore.edit { ed ->
            ed.remove(rememberMeKey)
            ed.remove(rememberedEmailKey)
        }
    }
}

data class TenantThemeColorsPersisted(
    val primaryHex: String?,
    val accentHex: String?,
    val backgroundHex: String?,
)

data class TenantBrandingPersisted(
    val appName: String?,
    val splashUrl: String?,
    /** Logo horizontal / wordmark del tenant (URL absoluta). */
    val logoUrl: String?,
    /** Modo de tamaño del logo (`logo_display_mode` del API). */
    val logoDisplayMode: String?,
    /** Si no hay clave guardada, se asume true (compat con tenants antiguos). Misma prefs key que antes. */
    val showSidebarAppName: Boolean,
)
