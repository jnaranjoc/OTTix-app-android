package com.ottix.app.core.network.api

import com.ottix.app.core.network.OttixStartupTrace
import com.ottix.app.core.network.model.TenantBundleDto
import retrofit2.HttpException

/**
 * Algunos backends solo exponen [OttixApiService.getTenantAlias]; otros [getTenantBySlug].
 * Si la ruta pública devuelve 404, se intenta el alias.
 */
suspend fun OttixApiService.getTenantBundleWithFallback(slug: String): TenantBundleDto {
    OttixStartupTrace.mark("tenantBundle_fallback_begin slug=$slug")
    return runCatching {
        OttixStartupTrace.mark("tenantBundle_try_getTenantBySlug slug=$slug")
        getTenantBySlug(slug)
    }
        .recoverCatching { e ->
            OttixStartupTrace.mark("tenantBundle_slug_failed slug=$slug err=${e.javaClass.simpleName} http404=${e.isHttpNotFound()}")
            if (e.isHttpNotFound()) {
                OttixStartupTrace.mark("tenantBundle_try_getTenantAlias slug=$slug")
                getTenantAlias(slug)
            } else {
                throw e
            }
        }
        .getOrThrow()
        .also {
            OttixStartupTrace.mark("tenantBundle_fallback_done slug=$slug")
        }
}

private fun Throwable.isHttpNotFound(): Boolean =
    this is HttpException && code() == 404
