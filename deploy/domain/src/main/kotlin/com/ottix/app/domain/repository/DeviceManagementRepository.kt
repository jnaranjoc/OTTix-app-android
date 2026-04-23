package com.ottix.app.domain.repository

import com.ottix.app.domain.model.DeviceManagementQuota
import com.ottix.app.domain.model.DeviceManagementSession

interface DeviceManagementRepository {
    suspend fun requestCode(identifier: String)

    suspend fun verifyCode(identifier: String, code: String): String

    suspend fun listSessions(managementBearerToken: String): Pair<DeviceManagementQuota, List<DeviceManagementSession>>

    suspend fun deleteSession(managementBearerToken: String, sessionId: String)

    suspend fun deleteOtherSessions(managementBearerToken: String)
}
