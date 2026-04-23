package com.ottix.app.data.repository

import android.util.Log
import com.google.gson.GsonBuilder
import com.ottix.app.core.network.AppConfigStore
import com.ottix.app.core.network.OttixStartupTrace
import com.ottix.app.core.network.humanReadableHttpMessage
import com.ottix.app.core.network.MediaUrlResolver
import com.ottix.app.core.network.TokenStorage
import com.ottix.app.core.network.api.OttixApiService
import com.ottix.app.core.network.api.getTenantBundleWithFallback
import com.ottix.app.core.network.model.FavoriteAddRequest
import com.ottix.app.core.network.model.ForgotPasswordRequest
import com.ottix.app.core.network.model.LoginRequest
import com.ottix.app.core.network.model.LogoutRequest
import com.ottix.app.core.network.model.ResetPasswordRequest
import com.ottix.app.core.network.model.RecentRequest
import com.ottix.app.data.BuildConfig
import com.ottix.app.data.mapper.toDomain
import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.LoginRememberPrefs
import com.ottix.app.domain.model.LoginResult
import com.ottix.app.domain.model.TenantBundle
import com.ottix.app.domain.model.TenantSummary
import com.ottix.app.domain.model.ConnectedDeviceInfo
import com.ottix.app.domain.model.CurrentDeviceInfo
import com.ottix.app.domain.model.DeviceQuota
import com.ottix.app.domain.model.User
import com.ottix.app.domain.model.VideoGuide
import com.ottix.app.domain.model.VideoGuideChannel
import com.ottix.app.domain.model.VideoGuideProgramme
import com.ottix.app.core.network.model.HomeBannerDto
import com.ottix.app.core.network.model.TenantBundleDto
import com.ottix.app.core.network.model.HomeFeaturedDto
import com.ottix.app.core.network.model.HomePromoDto
import com.ottix.app.domain.model.HomeBanner
import com.ottix.app.domain.model.HomeFeaturedItem
import com.ottix.app.domain.model.HomePromo
import com.ottix.app.domain.repository.AuthRepository
import com.ottix.app.domain.repository.HomeRepository
import com.ottix.app.domain.repository.TenantRepository
import com.ottix.app.domain.repository.UserLibraryRepository
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class TenantRepositoryImpl(
    private val apiProvider: () -> OttixApiService,
    private val configStore: AppConfigStore,
) : TenantRepository {
    override suspend fun getTenants(): List<TenantSummary> =
        apiProvider().getTenants().map { it.toDomain() }.filter { it.slug.isNotBlank() }
    override suspend fun getTenantBySlug(slug: String): TenantBundle {
        OttixStartupTrace.mark("tenantRepo_getTenantBySlug_http_begin slug=$slug")
        val bundleDto = apiProvider().getTenantBundleWithFallback(slug)
        OttixStartupTrace.mark("tenantRepo_getTenantBySlug_http_done slug=$slug")
        logTenantBundleJsonDebugIfDebug(bundleDto, slug)
        Log.d(
            "OttixBranding",
            "API tenant bundle slug=$slug raw showSidebarAppName=${bundleDto.tenant?.showSidebarAppName}",
        )
        return applyTenantBundle(slug, bundleDto.toDomain())
    }

    override suspend fun applyTenantBundle(slug: String, bundle: TenantBundle): TenantBundle {
        OttixStartupTrace.mark("tenantRepo_applyTenantBundle_begin slug=$slug")
        val base = configStore.getBaseUrlOrThrow()
        val webOrigin = configStore.getTenantWebOriginOrNull()
        val t = bundle.tenant
        val splashResolved = t.splashImageUrl?.let { MediaUrlResolver.resolve(base, it, webOrigin) }
        val logoResolved = t.logoUrl?.let { MediaUrlResolver.resolve(base, it, webOrigin) }
        configStore.setTenantBranding(
            appName = t.appName.takeIf { it.isNotBlank() },
            splashUrl = splashResolved,
            showSidebarAppName = t.showSidebarAppName,
            logoUrl = logoResolved,
            logoDisplayMode = t.logoDisplayMode,
        )
        Log.d(
            "OttixBranding",
            "applyTenantBundle slug=$slug domain showSidebarAppName=${t.showSidebarAppName} appName=${t.appName}",
        )
        if (BuildConfig.DEBUG) {
            Log.d(
                "OttixBranding",
                "logo raw=${t.logoUrl} resolved=$logoResolved webOrigin=$webOrigin apiBase=$base",
            )
        }
        configStore.setTenantThemeColors(
            primaryHex = t.primaryColor,
            accentHex = t.accentColor,
            backgroundHex = t.backgroundColor,
        )
        return bundle.copy(
            tenant = t.copy(
                logoUrl = MediaUrlResolver.resolve(base, t.logoUrl, webOrigin),
                splashImageUrl = splashResolved,
            ),
            channels = bundle.channels.map { ch ->
                ch.copy(
                    posterUrl = MediaUrlResolver.resolve(base, ch.posterUrl),
                    bannerUrl = MediaUrlResolver.resolve(base, ch.bannerUrl),
                )
            },
        ).also {
            OttixStartupTrace.mark("tenantRepo_applyTenantBundle_done slug=$slug")
        }
    }
    override suspend fun getTenantEpg(slug: String): Map<String, Any> = apiProvider().getTenantEpg(slug)
    override suspend fun getTenantEpgByDate(slug: String, date: String): VideoGuide {
        val base = configStore.getBaseUrlOrThrow()
        val raw = apiProvider().getTenantEpg(slug, date)
        val channels = apiProvider().getTenantBundleWithFallback(slug).toDomain().channels.map { ch ->
            ch.copy(
                posterUrl = MediaUrlResolver.resolve(base, ch.posterUrl),
                bannerUrl = MediaUrlResolver.resolve(base, ch.bannerUrl),
            )
        }
        return parseVideoGuide(raw = raw, baseUrl = base, date = date, knownChannels = channels)
    }
    override suspend fun setActiveTenant(slug: String) = configStore.setActiveTenantSlug(slug)
    override suspend fun getActiveTenantSlug(): String? = configStore.getActiveTenantSlug()
}

/**
 * Solo [BuildConfig.DEBUG]: vuelca solo `tenant` del bundle (branding/flags), no canales ni EPG
 * (evita miles de líneas y basura Base64 en Logcat).
 */
private fun logTenantBundleJsonDebugIfDebug(bundleDto: TenantBundleDto, slug: String) {
    if (!BuildConfig.DEBUG) return
    runCatching {
        val tenant = bundleDto.tenant
        val tag = "OttixBranding"
        if (tenant == null) {
            Log.d(tag, "tenant DTO (DEBUG) slug=$slug: tenant=null")
            return
        }
        val json = GsonBuilder().setPrettyPrinting().create().toJson(tenant)
        Log.d(tag, "tenant DTO (DEBUG) slug=$slug (${json.length} chars)\n$json")
    }.onFailure { e ->
        Log.w("OttixBranding", "tenant DTO JSON serialize failed (DEBUG)", e)
    }
}

/** Alinea id/slug del EPG con el canal del catálogo (favoritos usan id canónico). */
private fun resolveCatalogChannel(primaryKey: String, jsonSlug: String?, knownChannels: List<Channel>): Channel? {
    val k = primaryKey.trim()
    if (k.isEmpty()) return null
    knownChannels.firstOrNull { it.id == k }?.let { return it }
    knownChannels.firstOrNull { ch -> ch.slug != null && ch.slug.equals(k, ignoreCase = true) }?.let { return it }
    val s = jsonSlug?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return knownChannels.firstOrNull { ch -> ch.slug != null && ch.slug.equals(s, ignoreCase = true) }
}

private fun parseVideoGuide(
    raw: Map<String, Any>,
    baseUrl: String,
    date: String,
    knownChannels: List<Channel>,
): VideoGuide {
    val channelsAny = (raw["channels"] as? List<*>) ?: emptyList<Any>()
    val fromChannelsArray = channelsAny.mapNotNull channelRow@{ item ->
        val m = item as? Map<*, *> ?: return@channelRow null
        val rawId = m.string("id").ifBlank { return@channelRow null }
        val jsonSlug = m.stringOrNull("slug")
        val known = resolveCatalogChannel(rawId, jsonSlug, knownChannels)
        val canonicalChannelId = known?.id ?: rawId
        val programmes = (m["programmes"] as? List<*>)?.mapNotNull { p ->
            val pm = p as? Map<*, *> ?: return@mapNotNull null
            val pid = pm.string("id").ifBlank { null } ?: "${canonicalChannelId}_${pm.long("startMs")}"
            val startMs = pm.long("startMs")
            val endMs = pm.long("endMs")
            if (startMs <= 0L || endMs <= startMs) return@mapNotNull null
            VideoGuideProgramme(
                id = pid,
                title = pm.string("title").ifBlank { "Sin titulo" },
                description = pm.stringOrNull("description"),
                category = pm.stringOrNull("category"),
                iconUrl = normalizeProgrammeIconUrl(baseUrl, pm.stringOrNull("iconUrl")),
                startTime = pm.stringOrNull("startTime"),
                endTime = pm.stringOrNull("endTime"),
                startMs = startMs,
                endMs = endMs,
            )
        }.orEmpty()
        VideoGuideChannel(
            id = canonicalChannelId,
            name = m.string("name").ifBlank { canonicalChannelId },
            slug = jsonSlug?.takeIf { it.isNotBlank() } ?: known?.slug ?: canonicalChannelId,
            posterUrl = MediaUrlResolver.resolve(baseUrl, m.stringOrNull("poster")) ?: known?.posterUrl,
            streamUrl = known?.streamUrl,
            programmes = programmes.sortedBy { it.startMs },
        )
    }
    if (fromChannelsArray.isNotEmpty()) return VideoGuide(channels = fromChannelsArray)

    // Compatibilidad backend legado: mapa {channelId -> epgEntryActual}
    val fromLegacyMap = raw.entries.mapNotNull { (key, value) ->
        val m = value as? Map<*, *> ?: return@mapNotNull null
        val rawKey = key.toString().trim()
        val channelId = m.string("channelId").ifBlank { rawKey }
        val hasEpg = when (val v = m["hasEpg"]) {
            is Boolean -> v
            is String -> v.equals("true", ignoreCase = true)
            else -> false
        }
        if (!hasEpg) return@mapNotNull null
        val startMs = parseDateClockToMs(date, m.stringOrNull("startTime")) ?: return@mapNotNull null
        val endMs = parseDateClockToMs(date, m.stringOrNull("endTime")) ?: return@mapNotNull null
        if (endMs <= startMs) return@mapNotNull null
        val ch = resolveCatalogChannel(channelId, null, knownChannels)
        val canonicalId = ch?.id ?: channelId
        val programme = VideoGuideProgramme(
            id = "${canonicalId}_$startMs",
            title = m.string("currentProgram").ifBlank { "Sin titulo" },
            description = m.stringOrNull("description"),
            category = m.stringOrNull("category"),
            iconUrl = normalizeProgrammeIconUrl(baseUrl, m.stringOrNull("iconUrl")),
            startTime = m.stringOrNull("startTime"),
            endTime = m.stringOrNull("endTime"),
            startMs = startMs,
            endMs = endMs,
        )
        VideoGuideChannel(
            id = canonicalId,
            name = ch?.name ?: channelId,
            slug = ch?.slug ?: channelId,
            posterUrl = ch?.posterUrl,
            streamUrl = ch?.streamUrl,
            programmes = listOf(programme),
        )
    }
    return VideoGuide(channels = fromLegacyMap.sortedBy { it.name })
}

private fun normalizeProgrammeIconUrl(baseUrl: String, iconUrl: String?): String? {
    val resolved = MediaUrlResolver.resolve(baseUrl, iconUrl) ?: return null
    return if (baseUrl.startsWith("https://", ignoreCase = true) && resolved.startsWith("http://", ignoreCase = true)) {
        "https://${resolved.removePrefix("http://")}"
    } else {
        resolved
    }
}

private fun Map<*, *>.string(key: String): String = (this[key] as? String)?.trim().orEmpty()
private fun Map<*, *>.stringOrNull(key: String): String? = (this[key] as? String)?.trim()?.takeIf { it.isNotBlank() }
private fun Map<*, *>.long(key: String): Long = when (val v = this[key]) {
    is Number -> v.toLong()
    is String -> v.toLongOrNull() ?: 0L
    else -> 0L
}

private fun parseDateClockToMs(date: String, clock: String?): Long? {
    val c = clock?.trim().orEmpty()
    if (!Regex("""^\d{2}:\d{2}$""").matches(c)) return null
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getDefault()
        }
        sdf.parse("$date $c")?.time
    }.getOrNull()
}

class AuthRepositoryImpl(
    private val apiProvider: () -> OttixApiService,
    private val tokenStorage: TokenStorage,
    private val configStore: AppConfigStore,
    private val onSessionChanged: () -> Unit = {},
) : AuthRepository {
    override fun isAuthenticated(): Boolean {
        val access = tokenStorage.accessToken()?.trim().orEmpty()
        val refresh = tokenStorage.refreshToken()?.trim().orEmpty()
        return access.isNotEmpty() || refresh.isNotEmpty()
    }

    override suspend fun getLoginRememberPrefs(): LoginRememberPrefs {
        val (rememberMe, email) = configStore.getLoginRememberPrefs()
        return LoginRememberPrefs(rememberMe = rememberMe, email = email)
    }

    override suspend fun login(email: String, password: String, rememberMe: Boolean): LoginResult {
        val requestEmail = email.trim()
        val slug =
            configStore.getActiveTenantSlug()?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("Tenant no configurado: inicia de nuevo o elige tenant.")
        val result =
            runCatching {
                apiProvider().login(
                    LoginRequest(
                        identifier = requestEmail,
                        password = password,
                        tenantSlug = slug,
                        rememberMe = rememberMe,
                    ),
                ).toDomain()
            }.getOrElse { throw Exception(it.humanReadableHttpMessage(), it) }
        val userForSession =
            if (result.user.email.isBlank() && requestEmail.isNotBlank()) {
                result.user.copy(email = requestEmail)
            } else {
                result.user
            }
        tokenStorage.saveTokens(result.tokens.accessToken, result.tokens.refreshToken)
        tokenStorage.saveSessionUserJson(userForSession.toSessionJson())
        configStore.setLoginRememberPrefs(rememberMe, requestEmail)
        onSessionChanged()
        return LoginResult(result.tokens, userForSession)
    }

    override suspend fun me(): User {
        val fromApi = runCatching { apiProvider().me().toDomain() }.getOrNull()
        if (fromApi != null && fromApi.hasUsableProfile()) {
            tokenStorage.saveSessionUserJson(fromApi.toSessionJson())
            return fromApi
        }
        val cached = tokenStorage.sessionUserJson()?.let { parseSessionUser(it) }
        if (cached != null && cached.hasUsableProfile()) return cached
        throw fromApi?.let { IllegalStateException("Perfil incompleto") }
            ?: Exception("No se pudo cargar el perfil desde el servidor")
    }

    override suspend fun logout() {
        val refresh = tokenStorage.refreshToken()
        runCatching {
            refresh?.let { apiProvider().logout(LogoutRequest(it)) }
        }
        tokenStorage.clear()
        onSessionChanged()
    }

    override suspend fun requestPasswordReset(email: String) {
        val slug =
            configStore.getActiveTenantSlug()?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("Tenant no configurado")
        apiProvider().forgotPassword(ForgotPasswordRequest(identifier = email.trim(), tenantSlug = slug))
    }

    override suspend fun resetPasswordWithToken(resetToken: String, newPassword: String) {
        val slug =
            configStore.getActiveTenantSlug()?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("Tenant no configurado")
        val token = resetToken.trim()
        require(token.isNotEmpty()) { "Token vacío" }
        apiProvider().resetPassword(
            ResetPasswordRequest(token = token, password = newPassword, tenantSlug = slug),
        )
    }
}

private fun User.hasUsableProfile(): Boolean =
    email.isNotBlank() || id.isNotBlank() || !name.isNullOrBlank()

private fun User.toSessionJson(): String =
    JSONObject().apply {
        put("id", id)
        put("email", email)
        put("name", name ?: JSONObject.NULL)
        put("role", role)
        put("status", status)
        put("tenantId", tenantId ?: JSONObject.NULL)
        put("tenantSlug", tenantSlug ?: JSONObject.NULL)
        if (devices != null) put("devices", devices) else put("devices", JSONObject.NULL)
        put("createdAt", createdAt ?: JSONObject.NULL)
        val dq = deviceQuota
        if (dq != null) {
            put("deviceQuota", dq.toSessionJsonObject())
        } else {
            put("deviceQuota", JSONObject.NULL)
        }
    }.toString()

private fun DeviceQuota.toSessionJsonObject(): JSONObject =
    JSONObject().apply {
        maxDevices?.let { put("maxDevices", it) }
        activeDevices?.let { put("activeDevices", it) }
        currentDevice?.let { c ->
            put(
                "currentDevice",
                JSONObject().apply {
                    c.deviceName?.let { put("deviceName", it) }
                    c.deviceType?.let { put("deviceType", it) }
                },
            )
        }
        if (connectedDevices.isNotEmpty()) {
            val arr = JSONArray()
            for (d in connectedDevices) {
                arr.put(
                    JSONObject().apply {
                        d.deviceName?.let { put("deviceName", it) }
                        d.deviceType?.let { put("deviceType", it) }
                        put("isCurrent", d.isCurrent)
                    },
                )
            }
            put("connectedDevices", arr)
        }
    }

private fun parseDeviceQuotaFromSession(o: JSONObject?): DeviceQuota? {
    if (o == null) return null
    fun optStr(j: JSONObject, key: String): String? =
        when {
            !j.has(key) || j.isNull(key) -> null
            else -> j.optString(key, "").trim().takeIf { it.isNotEmpty() }
        }
    val max =
        if (!o.has("maxDevices") || o.isNull("maxDevices")) null else o.getInt("maxDevices")
    val active =
        if (!o.has("activeDevices") || o.isNull("activeDevices")) null else o.getInt("activeDevices")
    val curObj =
        if (!o.has("currentDevice") || o.isNull("currentDevice")) null else o.optJSONObject("currentDevice")
    val current =
        curObj?.let { co ->
            val dn = optStr(co, "deviceName")
            val dt = optStr(co, "deviceType")
            if (dn == null && dt == null) null else CurrentDeviceInfo(dn, dt)
        }
    val connected = mutableListOf<ConnectedDeviceInfo>()
    if (o.has("connectedDevices") && !o.isNull("connectedDevices")) {
        val arr = o.optJSONArray("connectedDevices") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val it = arr.optJSONObject(i) ?: continue
            connected.add(
                ConnectedDeviceInfo(
                    deviceName = optStr(it, "deviceName"),
                    deviceType = optStr(it, "deviceType"),
                    isCurrent = it.optBoolean("isCurrent", false),
                ),
            )
        }
    }
    if (max == null && active == null && current == null && connected.isEmpty()) return null
    return DeviceQuota(
        activeDevices = active,
        maxDevices = max,
        currentDevice = current,
        connectedDevices = connected,
    )
}

private fun parseSessionUser(json: String): User? =
    runCatching {
        val o = JSONObject(json)
        fun optStr(key: String): String? =
            when {
                !o.has(key) || o.isNull(key) -> null
                else -> o.optString(key, "").trim().takeIf { it.isNotEmpty() }
            }
        User(
            id = o.optString("id", ""),
            email = o.optString("email", ""),
            name = optStr("name"),
            role = o.optString("role", ""),
            status = o.optString("status", ""),
            tenantId = optStr("tenantId"),
            tenantSlug = optStr("tenantSlug"),
            devices = if (o.has("devices") && !o.isNull("devices")) o.optInt("devices") else null,
            createdAt = optStr("createdAt"),
            deviceQuota =
                if (o.has("deviceQuota") && !o.isNull("deviceQuota")) {
                    parseDeviceQuotaFromSession(o.optJSONObject("deviceQuota"))
                } else {
                    null
                },
        )
    }.getOrNull()

class UserLibraryRepositoryImpl(
    private val apiProvider: () -> OttixApiService,
    private val configStore: AppConfigStore,
    private val tenantRepository: TenantRepository,
) : UserLibraryRepository {
    override suspend fun getFavoriteChannelIds(tenantSlug: String): List<String> =
        apiProvider().getFavoriteChannelIds(tenantSlug).channelIds

    override suspend fun getFavorites(tenantSlug: String): List<Channel> {
        val ids = getFavoriteChannelIds(tenantSlug)
        if (ids.isEmpty()) return emptyList()
        val bundle = tenantRepository.getTenantBySlug(tenantSlug)
        val byId = bundle.channels.associateBy { it.id }
        return ids.mapNotNull { id -> byId[id] }
    }

    override suspend fun addFavorite(channelId: String, tenantSlug: String): Result<Unit> =
        runCatching { apiProvider().addFavorite(FavoriteAddRequest(tenantSlug, channelId)) }

    override suspend fun removeFavorite(channelId: String, tenantSlug: String): Result<Unit> =
        runCatching { apiProvider().removeFavorite(channelId, tenantSlug) }

    override suspend fun getRecents(tenantSlug: String): List<Channel> {
        val base = configStore.getBaseUrlOrThrow()
        return apiProvider().getRecents(tenantSlug).mapNotNull { dto ->
            dto.toDomain()?.let { ch ->
                ch.copy(
                    posterUrl = MediaUrlResolver.resolve(base, ch.posterUrl),
                    bannerUrl = MediaUrlResolver.resolve(base, ch.bannerUrl),
                )
            }
        }
    }

    override suspend fun addRecent(channelId: String, tenantSlug: String) {
        try {
            apiProvider().addRecent(RecentRequest(channelId, tenantSlug))
        } catch (_: Exception) {
            // 400/401 u otro error: no debe bloquear apertura del reproductor ni volver al inicio.
        }
    }
}

class HomeRepositoryImpl(
    private val apiProvider: () -> OttixApiService,
    private val configStore: AppConfigStore,
) : HomeRepository {
    override suspend fun getHomeBanners(tenantSlug: String): List<HomeBanner> {
        val base = configStore.getBaseUrlOrThrow()
        return apiProvider().getHomeBanners(tenantSlug).map { it.toHomeBannerDomain(base) }
    }

    override suspend fun getHomePromos(tenantSlug: String): List<HomePromo> {
        val base = configStore.getBaseUrlOrThrow()
        return apiProvider().getHomePromos(tenantSlug).mapNotNull { it.toHomePromoDomain(base) }
    }

    override suspend fun getHomeFeatured(tenantSlug: String): List<HomeFeaturedItem> {
        return apiProvider().getHomeFeatured(tenantSlug).mapNotNull { it.toHomeFeaturedDomain() }
    }
}

private fun HomeBannerDto.toHomeBannerDomain(base: String): HomeBanner =
    HomeBanner(
        id = id?.trim().orEmpty().ifBlank { "banner" },
        title = title?.trim().orEmpty(),
        subtitle = subtitle?.trim().orEmpty(),
        imageUrl = MediaUrlResolver.resolve(base, imageUrl),
        buttonText = buttonText?.trim()?.takeIf { it.isNotEmpty() } ?: "Ver ahora",
        type = type?.trim(),
        channelId = channelId?.trim()?.takeIf { it.isNotEmpty() },
        externalUrl = MediaUrlResolver.resolve(base, externalUrl),
        isActive = isActive != false,
        order = order ?: sortOrder ?: 0,
    )

private fun HomePromoDto.toHomePromoDomain(base: String): HomePromo? {
    val resolvedImage = MediaUrlResolver.resolve(base, imageUrl)
    val tit = title?.trim()?.takeIf { it.isNotEmpty() }
    if (resolvedImage.isNullOrBlank() && tit.isNullOrBlank()) return null
    val resolvedExternal = MediaUrlResolver.resolve(base, externalUrl)
        ?: MediaUrlResolver.resolve(base, linkUrl)
    return HomePromo(
        id = id?.trim().orEmpty().ifBlank { "promo" },
        imageUrl = resolvedImage,
        title = tit,
        linkType = linkType?.trim(),
        channelId = channelId?.trim()?.takeIf { it.isNotEmpty() },
        externalUrl = resolvedExternal,
        order = order ?: sortOrder ?: 0,
        isActive = isActive != false,
    )
}

private fun HomeFeaturedDto.toHomeFeaturedDomain(): HomeFeaturedItem? {
    val cid = channelId?.trim().orEmpty()
    if (cid.isEmpty()) return null
    val tit = title?.trim().orEmpty()
    if (tit.isEmpty()) return null
    return HomeFeaturedItem(
        id = id?.trim().orEmpty().ifBlank { "featured" },
        title = tit,
        channelId = cid,
        time = time?.trim()?.takeIf { it.isNotEmpty() },
        order = order ?: sortOrder ?: 0,
    )
}
