package com.ottix.app.domain.repository

import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.HomeBanner
import com.ottix.app.domain.model.HomeFeaturedItem
import com.ottix.app.domain.model.HomePromo
import com.ottix.app.domain.model.LoginRememberPrefs
import com.ottix.app.domain.model.LoginResult
import com.ottix.app.domain.model.TenantBundle
import com.ottix.app.domain.model.TenantSummary
import com.ottix.app.domain.model.User
import com.ottix.app.domain.model.VideoGuide

interface HomeRepository {
    suspend fun getHomeBanners(tenantSlug: String): List<HomeBanner>
    suspend fun getHomePromos(tenantSlug: String): List<HomePromo>
    suspend fun getHomeFeatured(tenantSlug: String): List<HomeFeaturedItem>
}

interface TenantRepository {
    suspend fun getTenants(): List<TenantSummary>
    suspend fun getTenantBySlug(slug: String): TenantBundle

    /**
     * Persiste branding/tema y resuelve URLs de medios con la base API actual, sin nueva petición HTTP.
     * Tras el bootstrap se reutiliza el [TenantBundle] ya descargado para evitar duplicar latencia.
     */
    suspend fun applyTenantBundle(slug: String, bundle: TenantBundle): TenantBundle
    suspend fun getTenantEpg(slug: String): Map<String, Any>
    suspend fun getTenantEpgByDate(slug: String, date: String): VideoGuide
    suspend fun setActiveTenant(slug: String)
    suspend fun getActiveTenantSlug(): String?
}

interface AuthRepository {
    /** Hay access token guardado; rutas autenticadas tipo /api/me/… requieren sesión. */
    fun isAuthenticated(): Boolean

    suspend fun getLoginRememberPrefs(): LoginRememberPrefs

    suspend fun login(email: String, password: String, rememberMe: Boolean = false): LoginResult
    suspend fun me(): User
    suspend fun logout()

    /** Solicitud de correo con enlace de recuperación (incluye tenantSlug persistido). */
    suspend fun requestPasswordReset(email: String)

    /** Establece nueva contraseña con el token del enlace; no persiste la contraseña. */
    suspend fun resetPasswordWithToken(resetToken: String, newPassword: String)
}

interface UserLibraryRepository {
    /** IDs devueltos por GET /api/me/favorites (orden del servidor; misma cuenta que web). */
    suspend fun getFavoriteChannelIds(tenantSlug: String): List<String>

    /** Canales resueltos cruzando IDs con el catálogo público del tenant ([getTenantBySlug]). */
    suspend fun getFavorites(tenantSlug: String): List<Channel>

    suspend fun addFavorite(channelId: String, tenantSlug: String): Result<Unit>
    suspend fun removeFavorite(channelId: String, tenantSlug: String): Result<Unit>

    /** POST si [favorited], DELETE si no. */
    suspend fun setFavorite(channelId: String, tenantSlug: String, favorited: Boolean): Result<Unit> =
        if (favorited) addFavorite(channelId, tenantSlug) else removeFavorite(channelId, tenantSlug)

    suspend fun getRecents(tenantSlug: String): List<Channel>
    suspend fun addRecent(channelId: String, tenantSlug: String)
}
