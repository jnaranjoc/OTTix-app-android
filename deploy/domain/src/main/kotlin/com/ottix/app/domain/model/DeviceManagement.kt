package com.ottix.app.domain.model

data class DeviceManagementQuota(
    val activeDevices: Int?,
    val maxDevices: Int?,
)

data class DeviceManagementSession(
    /** Identificador para DELETE; vacío si la API no lo envía. */
    val id: String,
    val deviceName: String?,
    val deviceType: String?,
    val platform: String?,
    val osName: String?,
    val osVersion: String?,
    val browserName: String?,
    val browserVersion: String?,
    val ipMasked: String?,
    val locationCity: String?,
    val locationCountry: String?,
    val createdAt: String?,
    val lastActiveAt: String?,
    val isActive: Boolean?,
    val isCurrentDevice: Boolean,
)
