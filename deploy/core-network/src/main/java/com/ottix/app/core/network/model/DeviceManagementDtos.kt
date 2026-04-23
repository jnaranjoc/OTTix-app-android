package com.ottix.app.core.network.model

import com.google.gson.annotations.SerializedName

data class DeviceManagementRequestCodeRequest(
    val identifier: String,
    @SerializedName(value = "tenantSlug", alternate = ["tenant_slug"])
    val tenantSlug: String,
)

data class DeviceManagementVerifyCodeRequest(
    val identifier: String,
    val code: String,
    @SerializedName(value = "tenantSlug", alternate = ["tenant_slug"])
    val tenantSlug: String,
)

/** Respuesta flexible: el backend puede usar distintas claves para el token temporal. */
data class DeviceManagementVerifyCodeResponse(
    val token: String? = null,
    @SerializedName("management_token")
    val managementToken: String? = null,
    @SerializedName(value = "accessToken", alternate = ["access_token"])
    val accessToken: String? = null,
) {
    fun bearerTokenOrNull(): String? =
        listOfNotNull(token, managementToken, accessToken)
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
}

data class DeviceManagementSessionDto(
    val id: String? = null,
    @SerializedName("session_id")
    val sessionId: String? = null,
    @SerializedName(value = "deviceName", alternate = ["device_name"])
    val deviceName: String? = null,
    @SerializedName(value = "deviceType", alternate = ["device_type"])
    val deviceType: String? = null,
    val platform: String? = null,
    @SerializedName(value = "osName", alternate = ["os_name"])
    val osName: String? = null,
    @SerializedName(value = "osVersion", alternate = ["os_version"])
    val osVersion: String? = null,
    @SerializedName(value = "browserName", alternate = ["browser_name"])
    val browserName: String? = null,
    @SerializedName(value = "browserVersion", alternate = ["browser_version"])
    val browserVersion: String? = null,
    @SerializedName(value = "ipMasked", alternate = ["ip_masked"])
    val ipMasked: String? = null,
    @SerializedName(value = "locationCity", alternate = ["location_city"])
    val locationCity: String? = null,
    @SerializedName(value = "locationCountry", alternate = ["location_country"])
    val locationCountry: String? = null,
    @SerializedName(value = "createdAt", alternate = ["created_at"])
    val createdAt: String? = null,
    @SerializedName(value = "lastActiveAt", alternate = ["last_active_at", "last_active"])
    val lastActiveAt: String? = null,
    @SerializedName(value = "isActive", alternate = ["is_active"])
    val isActive: Boolean? = null,
    @SerializedName(value = "isCurrentDevice", alternate = ["is_current_device", "is_current"])
    val isCurrentDevice: Boolean? = null,
)

data class DeviceManagementSessionsEnvelope(
    @SerializedName(value = "activeDevices", alternate = ["active_devices"])
    val activeDevices: Int? = null,
    @SerializedName(value = "maxDevices", alternate = ["max_devices"])
    val maxDevices: Int? = null,
    val sessions: List<DeviceManagementSessionDto>? = null,
)

/**
 * GET /api/auth/device-management/sessions — cuerpo plano o envuelto en data/result.
 */
data class DeviceManagementSessionsResponse(
    @SerializedName(value = "activeDevices", alternate = ["active_devices"])
    val activeDevices: Int? = null,
    @SerializedName(value = "maxDevices", alternate = ["max_devices"])
    val maxDevices: Int? = null,
    val sessions: List<DeviceManagementSessionDto>? = null,
    val data: DeviceManagementSessionsEnvelope? = null,
    @SerializedName("result")
    val result: DeviceManagementSessionsEnvelope? = null,
)
