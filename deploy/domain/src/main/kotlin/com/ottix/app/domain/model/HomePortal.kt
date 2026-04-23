package com.ottix.app.domain.model

/** Banner de portada desde GET /api/public/home-banners */
data class HomeBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val buttonText: String,
    /** `channel` | `external` (u otros); si es null se infiere por channelId / externalUrl. */
    val type: String?,
    val channelId: String?,
    val externalUrl: String?,
    val isActive: Boolean,
    val order: Int,
)

/** Promo desde GET /api/public/home-promos */
data class HomePromo(
    val id: String,
    val imageUrl: String?,
    val title: String?,
    /** `channel` | `external` */
    val linkType: String?,
    val channelId: String?,
    val externalUrl: String?,
    val order: Int,
    val isActive: Boolean,
)

/** Destacado desde GET /api/public/home-featured */
data class HomeFeaturedItem(
    val id: String,
    val title: String,
    val channelId: String,
    val time: String?,
    val order: Int,
)
