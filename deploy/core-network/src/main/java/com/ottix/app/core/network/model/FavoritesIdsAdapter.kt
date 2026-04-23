package com.ottix.app.core.network.model

import com.google.gson.JsonArray
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.lang.reflect.Type

/**
 * GET /api/me/favorites: array, objeto con listas, anidado en data/result, o lista de objetos con id.
 */
class FavoriteChannelIdsDeserializer : JsonDeserializer<FavoriteChannelIdsResponse> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?,
    ): FavoriteChannelIdsResponse {
        val ids = extractIds(json)
        return FavoriteChannelIdsResponse(ids)
    }

    private fun extractIds(json: JsonElement?): List<String> {
        if (json == null || json.isJsonNull) return emptyList()
        return when {
            json.isJsonArray -> parseJsonArray(json.asJsonArray)
            json.isJsonObject -> parseJsonObject(json.asJsonObject)
            else -> emptyList()
        }
    }

    private fun parseJsonObject(o: JsonObject): List<String> {
        val directKeys = sequenceOf("channelIds", "ids", "favorites", "channels", "items")
        for (key in directKeys) {
            val el = o.get(key) ?: continue
            if (el.isJsonArray) {
                val out = parseJsonArray(el.asJsonArray)
                if (out.isNotEmpty()) return out
            }
        }
        val nestedKeys = sequenceOf("data", "result", "payload")
        for (key in nestedKeys) {
            o.get(key)?.let { inner ->
                val out = extractIds(inner)
                if (out.isNotEmpty()) return out
            }
        }
        return emptyList()
    }

    private fun parseJsonArray(arr: JsonArray): List<String> {
        if (arr.size() == 0) return emptyList()
        val first = arr[0]
        return when {
            first.isJsonPrimitive && first.asJsonPrimitive.isString ->
                arr.mapNotNull { el ->
                    if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                        el.asString.trim().takeIf { it.isNotEmpty() }
                    } else {
                        null
                    }
                }
            first.isJsonObject ->
                arr.mapNotNull { el ->
                    if (!el.isJsonObject) return@mapNotNull null
                    val obj = el.asJsonObject
                    sequenceOf("id", "channelId", "channel_id")
                        .mapNotNull { k -> obj.get(k)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() } }
                        .firstOrNull()
                }
            else -> emptyList()
        }
    }
}

/** Wrapper para deserialización flexible del listado de favoritos. */
data class FavoriteChannelIdsResponse(
    val channelIds: List<String>,
)
