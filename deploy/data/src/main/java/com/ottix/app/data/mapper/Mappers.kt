package com.ottix.app.data.mapper

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.ottix.app.core.network.model.AuthMeBlock
import com.ottix.app.core.network.model.AuthMeResponse
import com.ottix.app.core.network.model.ChannelDto
import com.ottix.app.core.network.model.ConnectedDeviceDto
import com.ottix.app.core.network.model.CurrentDeviceDto
import com.ottix.app.core.network.model.LoginAuthEnvelope
import com.ottix.app.core.network.model.LoginResponse
import com.ottix.app.core.network.model.TenantBundleDto
import com.ottix.app.core.network.model.TenantSummaryDto
import com.ottix.app.core.network.model.UserDto
import com.ottix.app.domain.model.Access
import com.ottix.app.domain.model.AuthTokens
import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.ConnectedDeviceInfo
import com.ottix.app.domain.model.CurrentDeviceInfo
import com.ottix.app.domain.model.DeviceQuota
import com.ottix.app.domain.model.EpgEntry
import com.ottix.app.domain.model.LoginResult
import com.ottix.app.domain.model.Tenant
import com.ottix.app.domain.model.TenantBundle
import com.ottix.app.domain.model.TenantSummary
import com.ottix.app.domain.model.User

fun TenantSummaryDto.toDomain(): TenantSummary = TenantSummary(
    id = id.orEmpty(),
    slug = slug.orEmpty(),
    appName = appName.orEmpty(),
    status = status.orEmpty(),
)

fun TenantBundleDto.toDomain(): TenantBundle {
    val t = tenant ?: error("Respuesta API sin objeto tenant")
    return TenantBundle(
        tenant = Tenant(
            id = t.id.orEmpty(),
            slug = t.slug.orEmpty(),
            appName = t.appName.orEmpty(),
            status = t.status.orEmpty(),
            appVersion = t.appVersion,
            categories = t.categories ?: emptyList(),
            logoUrl = firstNonBlank(t.logoUrl, bundleLogoUrl),
            logoDisplayMode = t.logoDisplayMode,
            splashImageUrl = firstNonBlank(t.splashImage, bundleSplashImage),
            primaryColor = t.primaryColor,
            accentColor = firstNonBlank(t.accentColor, t.secondaryColor),
            backgroundColor = t.backgroundColor,
            textColor = t.textColor,
            fontFamily = t.fontFamily,
            heroTitle = t.heroTitle,
            heroSubtitle = t.heroSubtitle,
            availableChannels = t.availableChannels ?: emptyList(),
            featuredChannels = t.featuredChannels ?: emptyList(),
            showSidebarAppName = t.showSidebarAppName ?: true,
        ),
        channels = channels.orEmpty().mapNotNull { it.toDomain() },
        epgByChannelId = epgByChannelId.orEmpty().mapValues { (_, v) ->
            EpgEntry(
                channelId = v.channelId.orEmpty(),
                currentProgram = v.currentProgram,
                nextProgram = v.nextProgram,
                progressPercent = v.progressPercent,
            )
        },
        access = Access(allowed = access?.allowed ?: false),
    )
}

fun ChannelDto.toDomain(): Channel? {
    val cid = id ?: return null
    val url = streamUrl ?: return null
    return Channel(
        id = cid,
        name = name ?: cid,
        slug = slug?.trim()?.takeIf { it.isNotEmpty() },
        category = category,
        posterUrl = poster,
        bannerUrl = banner,
        streamUrl = url,
        isLive = isLive ?: false,
    )
}

private fun firstNonBlank(vararg candidates: String?): String? =
    candidates.mapNotNull { it?.trim()?.takeIf { t -> t.isNotEmpty() } }.firstOrNull()

private fun <T> firstNonNull(vararg vals: T?): T? = vals.firstOrNull { it != null }

private fun CurrentDeviceDto.toDomain(): CurrentDeviceInfo? {
    val info =
        CurrentDeviceInfo(
            deviceName = deviceName?.trim()?.takeIf { it.isNotEmpty() },
            deviceType = deviceType?.trim()?.takeIf { it.isNotEmpty() },
        )
    return if (info.deviceName == null && info.deviceType == null) null else info
}

private fun ConnectedDeviceDto.toDomain(): ConnectedDeviceInfo =
    ConnectedDeviceInfo(
        deviceName = deviceName?.trim()?.takeIf { it.isNotEmpty() },
        deviceType = deviceType?.trim()?.takeIf { it.isNotEmpty() },
        isCurrent = isCurrent == true,
    )

private fun UserDto.toDeviceQuotaOrNull(): DeviceQuota? =
    mergeDeviceQuotaFields(
        maxDevices = maxDevices,
        activeDevices = activeDevices,
        current = currentDevice?.toDomain(),
        connected = (
            connectedDevices ?: userDevices ?: devices.toConnectedDevicesFromLegacyField()
        )?.map { it.toDomain() }.orEmpty(),
    )

private fun mergeDeviceQuotaFields(
    maxDevices: Int?,
    activeDevices: Int?,
    current: CurrentDeviceInfo?,
    connected: List<ConnectedDeviceInfo>,
): DeviceQuota? {
    if (maxDevices == null &&
        activeDevices == null &&
        current == null &&
        connected.isEmpty()
    ) {
        return null
    }
    return DeviceQuota(
        activeDevices = activeDevices,
        maxDevices = maxDevices,
        currentDevice = current,
        connectedDevices = connected,
    )
}

private fun mergeDeviceQuotaFromSources(
    resp: AuthMeResponse,
    block: AuthMeBlock?,
    inner: UserDto?,
): DeviceQuota? {
    val max = firstNonNull(resp.maxDevices, block?.maxDevices, inner?.maxDevices)
    val active = firstNonNull(resp.activeDevices, block?.activeDevices, inner?.activeDevices)
    val curDto = firstNonNull(resp.currentDevice, block?.currentDevice, inner?.currentDevice)
    val listDto =
        resp.connectedDevices ?: resp.userDevices ?:
            block?.connectedDevices ?: block?.userDevices ?:
            inner?.connectedDevices ?: inner?.userDevices ?: inner?.devices.toConnectedDevicesFromLegacyField()
    val cur = curDto?.toDomain()
    val list = listDto?.map { it.toDomain() }.orEmpty()
    return mergeDeviceQuotaFields(
        maxDevices = max,
        activeDevices = active,
        current = cur,
        connected = list,
    )
}

private fun mergeEnvelope(e: LoginAuthEnvelope?): Triple<String?, String?, UserDto?> =
    Triple(
        firstNonBlank(e?.accessToken),
        firstNonBlank(e?.refreshToken),
        e?.user,
    )

fun LoginResponse.toDomain(): LoginResult {
    val env = data ?: result ?: payload
    val (eAt, eRt, eUser) = mergeEnvelope(env)
    val at = firstNonBlank(accessToken, eAt) ?: error("Login sin accessToken")
    val rt = firstNonBlank(refreshToken, eRt).orEmpty()
    val uRaw = user ?: eUser ?: error("Login sin user")
    val listFromWrapper = userDevices ?: env?.userDevices
    val u =
        if (listFromWrapper != null &&
            uRaw.connectedDevices == null &&
            uRaw.userDevices == null
        ) {
            uRaw.copy(connectedDevices = listFromWrapper, userDevices = null)
        } else {
            uRaw
        }
    return LoginResult(
        tokens = AuthTokens(at, rt),
        user = User(
            id = u.id.orEmpty(),
            email = u.email.orEmpty(),
            name = u.name,
            role = u.role.orEmpty(),
            status = u.status.orEmpty(),
            tenantId = u.tenantId,
            tenantSlug = u.tenantSlug,
            devices = u.devices.toDeviceCountOrNull(),
            createdAt = u.createdAt,
            deviceQuota = u.toDeviceQuotaOrNull(),
        ),
    )
}

private fun AuthMeBlock?.toMergedUserDto(): UserDto? {
    if (this == null) return null
    val u = user ?: profile
    val flatHas =
        listOfNotNull(id, email, name).any { !it.isNullOrBlank() } ||
            listOfNotNull(role, status, tenantId, tenantSlug, createdAt).any { !it.isNullOrBlank() }
    if (u != null) {
        return UserDto(
            id = firstNonBlank(u.id, id).orEmpty(),
            email = firstNonBlank(u.email, email).orEmpty(),
            name = firstNonBlank(u.name, name),
            role = firstNonBlank(u.role, role).orEmpty(),
            status = firstNonBlank(u.status, status).orEmpty(),
            tenantId = firstNonBlank(u.tenantId, tenantId),
            tenantSlug = firstNonBlank(u.tenantSlug, tenantSlug),
            devices = u.devices ?: devices,
            createdAt = firstNonBlank(u.createdAt, createdAt),
            maxDevices = firstNonNull(u.maxDevices, maxDevices),
            activeDevices = firstNonNull(u.activeDevices, activeDevices),
            currentDevice = u.currentDevice ?: currentDevice,
            connectedDevices = u.connectedDevices ?: u.userDevices ?: connectedDevices ?: userDevices,
            userDevices = null,
        )
    }
    if (!flatHas) return null
    return UserDto(
        id = id,
        email = email,
        name = name,
        role = role,
        status = status,
        tenantId = tenantId,
        tenantSlug = tenantSlug,
        devices = devices,
        createdAt = createdAt,
        maxDevices = maxDevices,
        activeDevices = activeDevices,
        currentDevice = currentDevice,
        connectedDevices = connectedDevices ?: userDevices,
        userDevices = null,
    )
}

fun AuthMeResponse.toDomain(): User {
    val block = sequenceOf(data, result, payload).firstOrNull { it != null }
    val fromBlock =
        sequenceOf(data, result, payload).mapNotNull { it.toMergedUserDto() }.firstOrNull()
    val inner = user ?: fromBlock
    val quota = mergeDeviceQuotaFromSources(this, block, inner)
    return User(
        id = firstNonBlank(id, inner?.id).orEmpty(),
        email = firstNonBlank(email, inner?.email).orEmpty(),
        name = firstNonBlank(name, inner?.name),
        role = firstNonBlank(role, inner?.role).orEmpty(),
        status = firstNonBlank(status, inner?.status).orEmpty(),
        tenantId = firstNonBlank(tenantId, inner?.tenantId),
        tenantSlug = firstNonBlank(tenantSlug, inner?.tenantSlug),
        devices = (devices ?: inner?.devices).toDeviceCountOrNull(),
        createdAt = firstNonBlank(createdAt, inner?.createdAt),
        deviceQuota = quota,
    )
}

private fun JsonElement?.toDeviceCountOrNull(): Int? {
    val e = this ?: return null
    return when {
        e.isJsonNull -> null
        e.isJsonPrimitive -> {
            val p = e.asJsonPrimitive
            when {
                p.isNumber -> p.asInt
                p.isString -> p.asString.toIntOrNull()
                else -> null
            }
        }
        e.isJsonArray -> e.asJsonArray.size()
        else -> null
    }
}

private fun JsonElement?.toConnectedDevicesFromLegacyField(): List<ConnectedDeviceDto>? {
    val e = this ?: return null
    if (!e.isJsonArray) return null
    return e.asJsonArray.mapNotNull { item ->
        val o: JsonObject = item.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        ConnectedDeviceDto(
            deviceName = firstString(o, "deviceName", "device_name", "name"),
            deviceType = firstString(o, "deviceType", "device_type", "type"),
            isCurrent = firstBoolean(o, "isCurrent", "is_current", "current") ?: false,
        )
    }
}

private fun firstString(obj: JsonObject, vararg keys: String): String? =
    keys.firstNotNullOfOrNull { k ->
        val v = obj.get(k) ?: return@firstNotNullOfOrNull null
        if (!v.isJsonPrimitive || !v.asJsonPrimitive.isString) return@firstNotNullOfOrNull null
        v.asString.trim().takeIf { it.isNotEmpty() }
    }

private fun firstBoolean(obj: JsonObject, vararg keys: String): Boolean? =
    keys.firstNotNullOfOrNull { k ->
        val v = obj.get(k) ?: return@firstNotNullOfOrNull null
        if (!v.isJsonPrimitive) return@firstNotNullOfOrNull null
        val p = v.asJsonPrimitive
        when {
            p.isBoolean -> p.asBoolean
            p.isNumber -> p.asInt != 0
            p.isString -> {
                when (p.asString.trim().lowercase()) {
                    "true", "1", "yes", "si", "sí" -> true
                    "false", "0", "no" -> false
                    else -> null
                }
            }
            else -> null
        }
    }
