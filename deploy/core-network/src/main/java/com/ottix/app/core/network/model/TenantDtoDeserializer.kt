package com.ottix.app.core.network.model

import com.google.gson.Gson
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.lang.reflect.Type

/**
 * Algunos backends envían el flag con otro nombre, como número/string, o dentro de `branding` / `settings`.
 * Debe ser a prueba de tipos: si `branding` no es objeto, Gson lanzaba y rompía toda la carga del tenant.
 */
class TenantDtoDeserializer(
    private val gsonWithoutTenantAdapter: Gson,
) : JsonDeserializer<TenantDto> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?,
    ): TenantDto {
        if (json == null || !json.isJsonObject) {
            return gsonWithoutTenantAdapter.fromJson(json, TenantDto::class.java)
        }
        val root = json.asJsonObject
        val base = gsonWithoutTenantAdapter.fromJson(json, TenantDto::class.java)
        val withMedia = mergeMediaFromNested(root, base)
        val resolved = try {
            resolveShowSidebarFlag(root)
        } catch (_: Exception) {
            null
        }
        val merged = resolved ?: withMedia.showSidebarAppName
        return withMedia.copy(showSidebarAppName = merged)
    }

    /**
     * Varios backends envían logo/splash dentro de `branding` / `settings` en lugar del nivel raíz del tenant.
     */
    private fun mergeMediaFromNested(root: JsonObject, base: TenantDto): TenantDto {
        val logo =
            base.logoUrl?.trim()?.takeIf { it.isNotEmpty() }
                ?: findFirstStringInNestedObjects(root, NESTED_MEDIA_CONTAINERS, LOGO_URL_KEYS)
                ?: findStringByKeysRecursive(root, LOGO_URL_KEYS, depth = 0, maxDepth = LOGO_RECURSIVE_MAX_DEPTH)
        val splash =
            base.splashImage?.trim()?.takeIf { it.isNotEmpty() }
                ?: findFirstStringInNestedObjects(root, NESTED_MEDIA_CONTAINERS, SPLASH_IMAGE_KEYS)
                ?: findStringByKeysRecursive(root, SPLASH_IMAGE_KEYS, depth = 0, maxDepth = LOGO_RECURSIVE_MAX_DEPTH)
        return base.copy(
            logoUrl = logo ?: base.logoUrl,
            splashImage = splash ?: base.splashImage,
        )
    }

    /** Profundidad p. ej. `branding.media.logoUrl` (objetos anidados). */
    private fun findStringByKeysRecursive(
        obj: JsonObject,
        keys: List<String>,
        depth: Int,
        maxDepth: Int,
    ): String? {
        for (k in keys) {
            if (!obj.has(k)) continue
            jsonElementAsTrimmedString(obj.get(k))?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        if (depth >= maxDepth) return null
        for (e in obj.entrySet()) {
            val v = e.value
            if (v.isJsonObject) {
                findStringByKeysRecursive(v.asJsonObject, keys, depth + 1, maxDepth)?.let { return it }
            }
        }
        return null
    }

    private fun jsonElementAsTrimmedString(el: JsonElement): String? {
        if (el.isJsonNull || !el.isJsonPrimitive) return null
        val p = el.asJsonPrimitive
        return when {
            p.isString -> p.asString.trim()
            p.isNumber -> p.asNumber.toString().trim()
            else -> null
        }
    }

    private fun findFirstStringInNestedObjects(
        root: JsonObject,
        containerNames: List<String>,
        keys: List<String>,
    ): String? {
        for (n in containerNames) {
            val obj = root.getAsJsonObjectOrNull(n) ?: continue
            for (k in keys) {
                val el = obj.get(k) ?: continue
                jsonElementAsTrimmedString(el)?.takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        return null
    }

    private fun resolveShowSidebarFlag(root: JsonObject): Boolean? {
        // No usar "showTenantName" solo: en varias APIs es string con el nombre comercial, no boolean.
        val showKeys = listOf(
            "showSidebarAppName",
            "show_sidebar_app_name",
            "showTenantNameInSidebar",
            "show_tenant_name_in_sidebar",
            "tenant_sidebar_show_name",
            "showTenantNameInSideBar",
            "sidebar_show_tenant_name",
            "show_sidebar_tenant_name",
            "displayTenantName",
            "display_tenant_name",
            "mostrarNombreTenantEnSidebar",
            "mostrar_nombre_tenant_en_sidebar",
        )
        for (k in showKeys) {
            if (!root.has(k)) continue
            parseBool(root.get(k))?.let { return it }
        }
        val hideKeys = listOf("hideTenantName", "hide_tenant_name", "ocultarNombreTenant", "ocultar_nombre_tenant")
        for (k in hideKeys) {
            if (!root.has(k)) continue
            parseBool(root.get(k))?.let { hidden -> return !hidden }
        }
        val nested = listOf("branding", "theme", "ui", "settings", "config", "preferences", "tenantBranding")
        for (n in nested) {
            val obj = root.getAsJsonObjectOrNull(n) ?: continue
            for (k in showKeys) {
                if (!obj.has(k)) continue
                parseBool(obj.get(k))?.let { return it }
            }
            for (k in hideKeys) {
                if (!obj.has(k)) continue
                parseBool(obj.get(k))?.let { hidden -> return !hidden }
            }
        }
        return null
    }

    private fun JsonObject.getAsJsonObjectOrNull(member: String): JsonObject? {
        val el = get(member) ?: return null
        return if (el.isJsonObject) el.asJsonObject else null
    }

    private fun parseBool(el: JsonElement): Boolean? {
        if (el.isJsonNull) return null
        if (!el.isJsonPrimitive) return null
        val p = el.asJsonPrimitive
        return when {
            p.isBoolean -> p.asBoolean
            p.isNumber -> p.asNumber.toDouble() != 0.0
            p.isString -> {
                when (p.asString.trim().lowercase()) {
                    "true", "1", "yes", "si", "sí", "on" -> true
                    "false", "0", "no", "off" -> false
                    else -> null
                }
            }
            else -> null
        }
    }

    private companion object {
        val NESTED_MEDIA_CONTAINERS =
            listOf("branding", "tenantBranding", "theme", "ui", "settings", "config")
        val LOGO_URL_KEYS =
            listOf(
                "logoUrl",
                "logo_url",
                "logo",
                "logoImage",
                "logo_image",
                "logoImageUrl",
                "logo_image_url",
                "brandLogoUrl",
                "brand_logo_url",
            )
        val SPLASH_IMAGE_KEYS =
            listOf(
                "splashImage",
                "splash_url",
                "splashUrl",
                "splash_image",
                "splashImageUrl",
                "splash_image_url",
            )
        const val LOGO_RECURSIVE_MAX_DEPTH = 5
    }
}
