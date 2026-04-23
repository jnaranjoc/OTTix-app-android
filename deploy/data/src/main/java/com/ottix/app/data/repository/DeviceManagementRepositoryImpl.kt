package com.ottix.app.data.repository

import com.ottix.app.core.network.AppConfigStore
import com.ottix.app.core.network.humanReadableHttpMessage
import com.ottix.app.core.network.api.OttixApiService
import com.ottix.app.core.network.model.DeviceManagementRequestCodeRequest
import com.ottix.app.core.network.model.DeviceManagementSessionDto
import com.ottix.app.core.network.model.DeviceManagementSessionsResponse
import com.ottix.app.core.network.model.DeviceManagementVerifyCodeRequest
import com.ottix.app.domain.model.DeviceManagementQuota
import com.ottix.app.domain.model.DeviceManagementSession
import com.ottix.app.domain.repository.DeviceManagementRepository

class DeviceManagementRepositoryImpl(
    private val api: OttixApiService,
    private val configStore: AppConfigStore,
) : DeviceManagementRepository {

    private suspend fun tenantSlug(): String =
        configStore.getActiveTenantSlug()?.trim()?.takeIf { it.isNotEmpty() }
            ?: error("Tenant no configurado")

    override suspend fun requestCode(identifier: String) {
        val slug = tenantSlug()
        runCatching {
            api.deviceManagementRequestCode(
                DeviceManagementRequestCodeRequest(
                    identifier = identifier.trim(),
                    tenantSlug = slug,
                ),
            )
        }.getOrElse { throw Exception(it.humanReadableHttpMessage(), it) }
    }

    override suspend fun verifyCode(identifier: String, code: String): String {
        val slug = tenantSlug()
        val raw =
            runCatching {
                api.deviceManagementVerifyCode(
                    DeviceManagementVerifyCodeRequest(
                        identifier = identifier.trim(),
                        code = code.trim(),
                        tenantSlug = slug,
                    ),
                )
            }.getOrElse { throw Exception(it.humanReadableHttpMessage(), it) }
        return raw.bearerTokenOrNull()?.let { t ->
            if (t.startsWith("Bearer", ignoreCase = true)) t else "Bearer $t"
        } ?: error("Respuesta sin token de gestión")
    }

    override suspend fun listSessions(managementBearerToken: String): Pair<DeviceManagementQuota, List<DeviceManagementSession>> {
        val resp =
            runCatching {
                api.deviceManagementSessions(managementBearerToken.trim())
            }.getOrElse { throw Exception(it.humanReadableHttpMessage(), it) }
        return resp.toDomainPair()
    }

    override suspend fun deleteSession(managementBearerToken: String, sessionId: String) {
        runCatching {
            api.deviceManagementDeleteSession(managementBearerToken.trim(), sessionId.trim())
        }.getOrElse { throw Exception(it.humanReadableHttpMessage(), it) }
    }

    override suspend fun deleteOtherSessions(managementBearerToken: String) {
        runCatching {
            api.deviceManagementDeleteOtherSessions(managementBearerToken.trim())
        }.getOrElse { throw Exception(it.humanReadableHttpMessage(), it) }
    }

    private fun DeviceManagementSessionsResponse.toDomainPair(): Pair<DeviceManagementQuota, List<DeviceManagementSession>> {
        val env = data ?: result
        val active = activeDevices ?: env?.activeDevices
        val max = maxDevices ?: env?.maxDevices
        val list = sessions ?: env?.sessions
        val quota = DeviceManagementQuota(activeDevices = active, maxDevices = max)
        val mapped = list.orEmpty().mapNotNull { it.toDomain() }
        return quota to mapped
    }

    private fun DeviceManagementSessionDto.toDomain(): DeviceManagementSession? {
        val sid = listOfNotNull(sessionId, id).map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
        return DeviceManagementSession(
            id = sid,
            deviceName = deviceName?.trim()?.takeIf { it.isNotEmpty() },
            deviceType = deviceType?.trim()?.takeIf { it.isNotEmpty() },
            platform = platform?.trim()?.takeIf { it.isNotEmpty() },
            osName = osName?.trim()?.takeIf { it.isNotEmpty() },
            osVersion = osVersion?.trim()?.takeIf { it.isNotEmpty() },
            browserName = browserName?.trim()?.takeIf { it.isNotEmpty() },
            browserVersion = browserVersion?.trim()?.takeIf { it.isNotEmpty() },
            ipMasked = ipMasked?.trim()?.takeIf { it.isNotEmpty() },
            locationCity = locationCity?.trim()?.takeIf { it.isNotEmpty() },
            locationCountry = locationCountry?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = createdAt?.trim()?.takeIf { it.isNotEmpty() },
            lastActiveAt = lastActiveAt?.trim()?.takeIf { it.isNotEmpty() },
            isActive = isActive,
            isCurrentDevice = isCurrentDevice == true,
        )
    }
}
