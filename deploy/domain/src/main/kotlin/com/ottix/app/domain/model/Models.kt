package com.ottix.app.domain.model

data class TenantSummary(
    val id: String,
    val slug: String,
    val appName: String,
    val status: String,
)

data class TenantBundle(
    val tenant: Tenant,
    val channels: List<Channel>,
    val epgByChannelId: Map<String, EpgEntry>,
    val access: Access,
)

data class Tenant(
    val id: String,
    val slug: String,
    val appName: String,
    val status: String,
    val appVersion: String?,
    val categories: List<String>,
    val logoUrl: String?,
    val logoDisplayMode: String?,
    /** Imagen splash desde API (URL absoluta o relativa al host del tenant). */
    val splashImageUrl: String?,
    val primaryColor: String?,
    val accentColor: String?,
    val backgroundColor: String?,
    val textColor: String?,
    val fontFamily: String?,
    val heroTitle: String?,
    val heroSubtitle: String?,
    val availableChannels: List<String>,
    val featuredChannels: List<String>,
    /** Mismo significado que `showSidebarAppName` en el API público del tenant. */
    val showSidebarAppName: Boolean,
)

data class Channel(
    val id: String,
    val name: String,
    /** Slug opcional del catálogo; sirve para alinear EPG/guía con el id canónico de favoritos. */
    val slug: String?,
    val category: String?,
    val posterUrl: String?,
    val bannerUrl: String?,
    val streamUrl: String,
    val isLive: Boolean,
)

data class EpgEntry(
    val channelId: String,
    val currentProgram: String?,
    val nextProgram: String?,
    val progressPercent: Int?,
)

data class VideoGuide(
    val channels: List<VideoGuideChannel>,
)

data class VideoGuideChannel(
    val id: String,
    val name: String,
    val slug: String,
    val posterUrl: String?,
    /** URL HLS del canal (desde catálogo tenant) para preview / reproducción. */
    val streamUrl: String?,
    val programmes: List<VideoGuideProgramme>,
)

data class VideoGuideProgramme(
    val id: String,
    val title: String,
    val description: String?,
    val category: String?,
    val iconUrl: String?,
    val startTime: String?,
    val endTime: String?,
    val startMs: Long,
    val endMs: Long,
)

data class Access(val allowed: Boolean)

/** Cupo y dispositivos tal como los envía el backend en /me (sin cálculos locales). */
data class DeviceQuota(
    val activeDevices: Int?,
    val maxDevices: Int?,
    val currentDevice: CurrentDeviceInfo?,
    val connectedDevices: List<ConnectedDeviceInfo>,
)

data class CurrentDeviceInfo(
    val deviceName: String?,
    val deviceType: String?,
)

data class ConnectedDeviceInfo(
    val deviceName: String?,
    val deviceType: String?,
    val isCurrent: Boolean,
)

data class User(
    val id: String,
    val email: String,
    val name: String?,
    val role: String,
    val status: String,
    val tenantId: String?,
    val tenantSlug: String?,
    /** Campo legacy numérico en algunas respuestas; no sustituye a [deviceQuota]. */
    val devices: Int?,
    val createdAt: String?,
    val deviceQuota: DeviceQuota? = null,
)

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
)

data class LoginResult(
    val tokens: AuthTokens,
    val user: User,
)
