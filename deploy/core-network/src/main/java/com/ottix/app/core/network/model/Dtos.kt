package com.ottix.app.core.network.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/** POST /api/auth/login — raíz del host; tenant solo en JSON (contrato OTTix). */
data class LoginRequest(
    val identifier: String,
    val password: String,
    val tenantSlug: String,
    /** Opcional en servidor; si falta el backend lo trata como “recordar”. */
    val rememberMe: Boolean = true,
)

/** POST /api/auth/forgot-password */
data class ForgotPasswordRequest(
    val identifier: String,
    val tenantSlug: String,
)

/** POST /api/auth/reset-password */
data class ResetPasswordRequest(
    val token: String,
    val password: String,
    val tenantSlug: String,
)

data class RefreshRequest(
    @SerializedName(value = "refreshToken", alternate = ["refresh_token"])
    val refreshToken: String,
)

data class LogoutRequest(
    @SerializedName(value = "refreshToken", alternate = ["refresh_token"])
    val refreshToken: String,
)
/** POST /api/me/recent — mismo estilo que [FavoriteAddRequest] (camelCase en producción). */
data class RecentRequest(
    @SerializedName(value = "channelId", alternate = ["channel_id"])
    val channelId: String,
    @SerializedName(value = "tenantSlug", alternate = ["tenant_slug"])
    val tenantSlug: String,
)

/** POST /api/me/favorites (producción: solo camelCase). */
data class FavoriteAddRequest(
    val tenantSlug: String,
    val channelId: String,
)

/** Respuesta plana o envuelta en data/result (API típica). */
data class LoginResponse(
    @SerializedName(value = "accessToken", alternate = ["access_token", "token", "jwt"])
    val accessToken: String? = null,
    @SerializedName(value = "refreshToken", alternate = ["refresh_token"])
    val refreshToken: String? = null,
    val user: UserDto? = null,
    val data: LoginAuthEnvelope? = null,
    @SerializedName("result")
    val result: LoginAuthEnvelope? = null,
    @SerializedName("payload")
    val payload: LoginAuthEnvelope? = null,
    @SerializedName(value = "user_devices", alternate = ["userDevices"])
    val userDevices: List<ConnectedDeviceDto>? = null,
)

data class LoginAuthEnvelope(
    @SerializedName(value = "accessToken", alternate = ["access_token", "token", "jwt"])
    val accessToken: String? = null,
    @SerializedName(value = "refreshToken", alternate = ["refresh_token"])
    val refreshToken: String? = null,
    val user: UserDto? = null,
    @SerializedName(value = "user_devices", alternate = ["userDevices"])
    val userDevices: List<ConnectedDeviceDto>? = null,
)

data class RefreshResponse(
    @SerializedName(value = "accessToken", alternate = ["access_token"])
    val accessToken: String? = null,
    @SerializedName(value = "refreshToken", alternate = ["refresh_token"])
    val refreshToken: String? = null,
    val user: UserDto? = null,
)

/**
 * Bloque típico dentro de `data`/`result` en /me: usuario anidado en [user] o campos planos del perfil.
 * Ej: `{"data":{"user":{"email":"..."}}}` o `{"data":{"email":"..."}}`.
 */
data class AuthMeBlock(
    val user: UserDto? = null,
    /** Algunos backends usan `profile` en lugar de `user`. */
    val profile: UserDto? = null,
    val id: String? = null,
    val email: String? = null,
    val name: String? = null,
    val role: String? = null,
    val status: String? = null,
    @SerializedName(value = "tenantId", alternate = ["tenant_id"])
    val tenantId: String? = null,
    @SerializedName(value = "tenantSlug", alternate = ["tenant_slug"])
    val tenantSlug: String? = null,
    /**
     * Legacy: algunas APIs envían `devices` como entero y otras como arreglo.
     * Se deja flexible y se normaliza en mappers.
     */
    val devices: JsonElement? = null,
    @SerializedName(value = "createdAt", alternate = ["created_at"])
    val createdAt: String? = null,
    @SerializedName(value = "maxDevices", alternate = ["max_devices"])
    val maxDevices: Int? = null,
    @SerializedName(value = "activeDevices", alternate = ["active_devices"])
    val activeDevices: Int? = null,
    @SerializedName(value = "currentDevice", alternate = ["current_device"])
    val currentDevice: CurrentDeviceDto? = null,
    /**
     * Lista de dispositivos. Evitar la clave JSON `devices` como array: choca con [devices] Int legacy.
     * Contrato recomendado: `connected_devices` o `device_list`.
     */
    @SerializedName(value = "connected_devices", alternate = ["device_list", "device_sessions"])
    val connectedDevices: List<ConnectedDeviceDto>? = null,
    /** Algunos backends envían la lista en `user_devices` (array); no debe mapearse a un entero. */
    @SerializedName(value = "user_devices", alternate = ["userDevices"])
    val userDevices: List<ConnectedDeviceDto>? = null,
)

/** GET /api/auth/me: cuerpo plano o envoltorio con data/result/payload. */
data class AuthMeResponse(
    val id: String? = null,
    val email: String? = null,
    val name: String? = null,
    val role: String? = null,
    val status: String? = null,
    @SerializedName(value = "tenantId", alternate = ["tenant_id"])
    val tenantId: String? = null,
    @SerializedName(value = "tenantSlug", alternate = ["tenant_slug"])
    val tenantSlug: String? = null,
    val devices: JsonElement? = null,
    @SerializedName(value = "createdAt", alternate = ["created_at"])
    val createdAt: String? = null,
    val user: UserDto? = null,
    val data: AuthMeBlock? = null,
    @SerializedName("result")
    val result: AuthMeBlock? = null,
    val payload: AuthMeBlock? = null,
    @SerializedName(value = "maxDevices", alternate = ["max_devices"])
    val maxDevices: Int? = null,
    @SerializedName(value = "activeDevices", alternate = ["active_devices"])
    val activeDevices: Int? = null,
    @SerializedName(value = "currentDevice", alternate = ["current_device"])
    val currentDevice: CurrentDeviceDto? = null,
    @SerializedName(value = "connected_devices", alternate = ["device_list", "device_sessions"])
    val connectedDevices: List<ConnectedDeviceDto>? = null,
    @SerializedName(value = "user_devices", alternate = ["userDevices"])
    val userDevices: List<ConnectedDeviceDto>? = null,
)

data class CurrentDeviceDto(
    @SerializedName(value = "deviceName", alternate = ["device_name", "name"])
    val deviceName: String? = null,
    @SerializedName(value = "deviceType", alternate = ["device_type", "type"])
    val deviceType: String? = null,
)

data class ConnectedDeviceDto(
    @SerializedName(value = "deviceName", alternate = ["device_name", "name"])
    val deviceName: String? = null,
    @SerializedName(value = "deviceType", alternate = ["device_type", "type"])
    val deviceType: String? = null,
    @SerializedName(value = "isCurrent", alternate = ["is_current", "current"])
    val isCurrent: Boolean? = null,
)

data class UserDto(
    val id: String? = null,
    val email: String? = null,
    val name: String? = null,
    val role: String? = null,
    val status: String? = null,
    @SerializedName(value = "tenantId", alternate = ["tenant_id"])
    val tenantId: String? = null,
    @SerializedName(value = "tenantSlug", alternate = ["tenant_slug"])
    val tenantSlug: String? = null,
    val devices: JsonElement? = null,
    @SerializedName(value = "createdAt", alternate = ["created_at"])
    val createdAt: String? = null,
    @SerializedName(value = "maxDevices", alternate = ["max_devices"])
    val maxDevices: Int? = null,
    @SerializedName(value = "activeDevices", alternate = ["active_devices"])
    val activeDevices: Int? = null,
    @SerializedName(value = "currentDevice", alternate = ["current_device"])
    val currentDevice: CurrentDeviceDto? = null,
    @SerializedName(value = "connected_devices", alternate = ["device_list", "device_sessions"])
    val connectedDevices: List<ConnectedDeviceDto>? = null,
    @SerializedName(value = "user_devices", alternate = ["userDevices"])
    val userDevices: List<ConnectedDeviceDto>? = null,
)

data class TenantSummaryDto(
    val id: String? = null,
    val slug: String? = null,
    val appName: String? = null,
    val status: String? = null,
)

data class TenantBundleDto(
    val tenant: TenantDto? = null,
    val channels: List<ChannelDto>? = null,
    val epgByChannelId: Map<String, EpgEntryDto>? = null,
    val access: AccessDto? = null,
    /**
     * Algunas APIs ponen logo/splash en la raíz del bundle en lugar de dentro de [tenant].
     * Se fusionan en el mapper con [TenantDto.logoUrl] / [TenantDto.splashImage].
     */
    @SerializedName(
        value = "logoUrl",
        alternate = [
            "logo_url",
            "logo",
            "logoImage",
            "logo_image",
            "logoImageUrl",
            "logo_image_url",
        ],
    )
    val bundleLogoUrl: String? = null,
    @SerializedName(
        value = "splashImage",
        alternate = ["splash_url", "splashUrl", "splash_image", "splashImageUrl", "splash_image_url"],
    )
    val bundleSplashImage: String? = null,
)

data class TenantDto(
    val id: String? = null,
    val slug: String? = null,
    @SerializedName(value = "appName", alternate = ["app_name"])
    val appName: String? = null,
    val status: String? = null,
    val appVersion: String? = null,
    val categories: List<String>? = null,
    /** Tras bootstrap, la app usa esta URL como base de Retrofit (si viene informada). */
    @SerializedName(value = "apiBaseUrl", alternate = ["api_base_url"])
    val apiBaseUrl: String? = null,
    @SerializedName(
        value = "logoUrl",
        alternate = [
            "logo_url",
            "logo",
            "brandLogoUrl",
            "brand_logo_url",
            "logoImage",
            "logo_image",
            "logoImageUrl",
            "logo_image_url",
        ],
    )
    val logoUrl: String? = null,
    @SerializedName(value = "logoDisplayMode", alternate = ["logo_display_mode"])
    val logoDisplayMode: String? = null,
    @SerializedName(value = "splashImage", alternate = ["splash_url", "splashUrl"])
    val splashImage: String? = null,
    val primaryColor: String? = null,
    val accentColor: String? = null,
    @SerializedName(value = "secondaryColor", alternate = ["secondary_color"])
    val secondaryColor: String? = null,
    val backgroundColor: String? = null,
    val textColor: String? = null,
    val fontFamily: String? = null,
    @SerializedName(value = "heroTitle", alternate = ["hero_title"])
    val heroTitle: String? = null,
    @SerializedName(value = "heroSubtitle", alternate = ["hero_subtitle"])
    val heroSubtitle: String? = null,
    val availableChannels: List<String>? = null,
    val featuredChannels: List<String>? = null,
    /**
     * API: mostrar [appName] en sidebar / header del home. `null` → el cliente asume mostrar (legacy).
     * Claves antiguas (`showTenantNameInSidebar`, etc.) las resuelve [TenantDtoDeserializer] y se unifican aquí.
     */
    @SerializedName(value = "showSidebarAppName", alternate = ["show_sidebar_app_name"])
    val showSidebarAppName: Boolean? = null,
)

data class ChannelDto(
    @SerializedName(value = "id", alternate = ["channelId", "channel_id"])
    val id: String? = null,
    val name: String? = null,
    @SerializedName(value = "slug", alternate = ["channel_slug", "channelSlug"])
    val slug: String? = null,
    val category: String? = null,
    @SerializedName(
        value = "poster",
        alternate = ["poster_url", "posterUrl", "thumbnail", "thumbnail_url", "thumb", "thumb_url"],
    )
    val poster: String? = null,
    @SerializedName(
        value = "banner",
        alternate = ["banner_url", "bannerUrl", "hero", "hero_url", "heroImage", "hero_image"],
    )
    val banner: String? = null,
    val streamUrl: String? = null,
    val isLive: Boolean? = null,
)

data class EpgEntryDto(
    val channelId: String? = null,
    val currentProgram: String? = null,
    val nextProgram: String? = null,
    val progressPercent: Int? = null,
)

data class AccessDto(val allowed: Boolean? = null)
