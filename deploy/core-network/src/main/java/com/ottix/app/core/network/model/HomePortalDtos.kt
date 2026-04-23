package com.ottix.app.core.network.model

import com.google.gson.annotations.SerializedName

data class HomeBannerDto(
    val id: String? = null,
    val title: String? = null,
    val subtitle: String? = null,
    @SerializedName(value = "imageUrl", alternate = ["image_url"])
    val imageUrl: String? = null,
    @SerializedName(value = "buttonText", alternate = ["button_text"])
    val buttonText: String? = null,
    val type: String? = null,
    @SerializedName(value = "channelId", alternate = ["channel_id"])
    val channelId: String? = null,
    @SerializedName(value = "externalUrl", alternate = ["external_url"])
    val externalUrl: String? = null,
    @SerializedName(value = "isActive", alternate = ["is_active"])
    val isActive: Boolean? = null,
    val order: Int? = null,
    @SerializedName(value = "sortOrder", alternate = ["sort_order"])
    val sortOrder: Int? = null,
)

data class HomePromoDto(
    val id: String? = null,
    @SerializedName(value = "imageUrl", alternate = ["image_url"])
    val imageUrl: String? = null,
    val title: String? = null,
    @SerializedName(value = "linkType", alternate = ["link_type"])
    val linkType: String? = null,
    @SerializedName(value = "channelId", alternate = ["channel_id"])
    val channelId: String? = null,
    @SerializedName(value = "externalUrl", alternate = ["external_url"])
    val externalUrl: String? = null,
    /** Compat API antigua */
    @SerializedName(value = "linkUrl", alternate = ["link_url", "targetUrl", "target_url"])
    val linkUrl: String? = null,
    val order: Int? = null,
    @SerializedName(value = "sortOrder", alternate = ["sort_order"])
    val sortOrder: Int? = null,
    @SerializedName(value = "isActive", alternate = ["is_active"])
    val isActive: Boolean? = null,
)

data class HomeFeaturedDto(
    val id: String? = null,
    val title: String? = null,
    @SerializedName(value = "channelId", alternate = ["channel_id"])
    val channelId: String? = null,
    val time: String? = null,
    val order: Int? = null,
    @SerializedName(value = "sortOrder", alternate = ["sort_order"])
    val sortOrder: Int? = null,
)
