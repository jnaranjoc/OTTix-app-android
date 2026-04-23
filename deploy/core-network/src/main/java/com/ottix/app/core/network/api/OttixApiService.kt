package com.ottix.app.core.network.api

import com.ottix.app.core.network.model.AuthMeResponse
import com.ottix.app.core.network.model.ChannelDto
import com.ottix.app.core.network.model.DeviceManagementRequestCodeRequest
import com.ottix.app.core.network.model.DeviceManagementSessionsResponse
import com.ottix.app.core.network.model.DeviceManagementVerifyCodeRequest
import com.ottix.app.core.network.model.DeviceManagementVerifyCodeResponse
import com.ottix.app.core.network.model.FavoriteAddRequest
import com.ottix.app.core.network.model.FavoriteChannelIdsResponse
import com.ottix.app.core.network.model.ForgotPasswordRequest
import com.ottix.app.core.network.model.ResetPasswordRequest
import com.ottix.app.core.network.model.HomeBannerDto
import com.ottix.app.core.network.model.HomeFeaturedDto
import com.ottix.app.core.network.model.HomePromoDto
import com.ottix.app.core.network.model.LoginRequest
import com.ottix.app.core.network.model.LoginResponse
import com.ottix.app.core.network.model.LogoutRequest
import com.ottix.app.core.network.model.RecentRequest
import com.ottix.app.core.network.model.RefreshRequest
import com.ottix.app.core.network.model.RefreshResponse
import com.ottix.app.core.network.model.TenantBundleDto
import com.ottix.app.core.network.model.TenantSummaryDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface OttixApiService {
    @POST("/api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("/api/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): RefreshResponse

    @POST("/api/auth/logout")
    suspend fun logout(@Body request: LogoutRequest)

    @GET("/api/auth/me")
    suspend fun me(): AuthMeResponse

    @POST("/api/auth/device-management/request-code")
    suspend fun deviceManagementRequestCode(@Body body: DeviceManagementRequestCodeRequest)

    @POST("/api/auth/device-management/verify-code")
    suspend fun deviceManagementVerifyCode(@Body body: DeviceManagementVerifyCodeRequest): DeviceManagementVerifyCodeResponse

    @GET("/api/auth/device-management/sessions")
    suspend fun deviceManagementSessions(
        @Header("Authorization") authorization: String,
    ): DeviceManagementSessionsResponse

    @DELETE("/api/auth/device-management/sessions/{sessionId}")
    suspend fun deviceManagementDeleteSession(
        @Header("Authorization") authorization: String,
        @Path("sessionId") sessionId: String,
    )

    @DELETE("/api/auth/device-management/sessions")
    suspend fun deviceManagementDeleteOtherSessions(
        @Header("Authorization") authorization: String,
    )

    @POST("/api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest)

    @POST("/api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest)

    @GET("/api/public/tenants")
    suspend fun getTenants(): List<TenantSummaryDto>

    @GET("/api/public/tenants/{slug}")
    suspend fun getTenantBySlug(@Path("slug") slug: String): TenantBundleDto

    @GET("/api/public/tenants/{slug}/epg")
    suspend fun getTenantEpg(
        @Path("slug") slug: String,
        @Query("date") date: String? = null,
    ): Map<String, Any>

    @GET("/api/public/home-banners")
    suspend fun getHomeBanners(@Query("tenantSlug") tenantSlug: String): List<HomeBannerDto>

    @GET("/api/public/home-promos")
    suspend fun getHomePromos(@Query("tenantSlug") tenantSlug: String): List<HomePromoDto>

    @GET("/api/public/home-featured")
    suspend fun getHomeFeatured(@Query("tenantSlug") tenantSlug: String): List<HomeFeaturedDto>

    @GET("/api/tenant/{slug}")
    suspend fun getTenantAlias(@Path("slug") slug: String): TenantBundleDto

    @GET("/api/me/favorites")
    suspend fun getFavoriteChannelIds(@Query("tenantSlug") tenantSlug: String): FavoriteChannelIdsResponse

    @POST("/api/me/favorites")
    suspend fun addFavorite(@Body body: FavoriteAddRequest)

    @DELETE("/api/me/favorites/{channelId}")
    suspend fun removeFavorite(
        @Path("channelId") channelId: String,
        @Query("tenantSlug") tenantSlug: String,
    )

    @GET("/api/me/recent")
    suspend fun getRecents(@Query("tenantSlug") tenantSlug: String): List<ChannelDto>

    @POST("/api/me/recent")
    suspend fun addRecent(@Body request: RecentRequest)
}
