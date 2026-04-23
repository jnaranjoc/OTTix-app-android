package com.ottix.app.feature.live

import com.ottix.app.domain.model.Channel

/**
 * Banner / deep links: id canónico, [Channel.slug], variantes con guiones o nombre visible (ej. Teleamazonas).
 */
fun List<Channel>.resolveChannelFromBannerKey(key: String): Channel? {
    val k = key.trim()
    if (k.isEmpty()) return null

    fun normalizeForCompare(s: String): String =
        s.lowercase()
            .replace(Regex("[-_\\s]+"), "")
            .trim()

    val kn = normalizeForCompare(k)

    firstOrNull { it.id == k }?.let { return it }
    firstOrNull { it.id.equals(k, ignoreCase = true) }?.let { return it }

    firstOrNull { ch ->
        val s = ch.slug?.trim().orEmpty()
        s.isNotEmpty() && s.equals(k, ignoreCase = true)
    }?.let { return it }

    firstOrNull { ch ->
        val s = ch.slug?.trim().orEmpty()
        s.isNotEmpty() && normalizeForCompare(s) == kn
    }?.let { return it }

    firstOrNull { ch ->
        val idn = normalizeForCompare(ch.id)
        idn.isNotEmpty() && idn == kn
    }?.let { return it }

    if (kn.length >= 4) {
        firstOrNull { ch ->
            val name = ch.name.trim()
            name.isNotEmpty() && normalizeForCompare(name) == kn
        }?.let { return it }
        firstOrNull { ch ->
            val name = ch.name.trim()
            name.length >= 4 && name.contains(k, ignoreCase = true)
        }?.let { return it }
        firstOrNull { ch ->
            k.length >= 4 && ch.name.trim().isNotEmpty() &&
                k.contains(ch.name.trim(), ignoreCase = true)
        }?.let { return it }
    }

    return null
}
