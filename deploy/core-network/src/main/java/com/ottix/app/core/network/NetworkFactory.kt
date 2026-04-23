package com.ottix.app.core.network

import android.util.Log
import com.google.gson.GsonBuilder
import com.ottix.app.core.network.model.TenantDto
import com.ottix.app.core.network.model.TenantDtoDeserializer
import com.ottix.app.core.network.api.OttixApiService
import com.ottix.app.core.network.model.FavoriteChannelIdsResponse
import com.ottix.app.core.network.model.FavoriteChannelIdsDeserializer
import com.ottix.app.core.network.model.RefreshRequest
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import kotlinx.coroutines.runBlocking
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AuthInterceptor(private val tokenStorage: TokenStorage) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenStorage.accessToken()
        val request: Request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}

/**
 * Ante 401, renueva tokens con refresh y reintenta la petición original una vez
 * (incluye GET/POST/DELETE de /api/me/favorites).
 * Un solo refresh concurrente por cliente: el resto reutiliza el access ya rotado.
 */
class RefreshAuthenticator(
    private val tokenStorage: TokenStorage,
    private val refreshService: OttixApiService,
    private val onSessionInvalidated: () -> Unit = {},
) : Authenticator {
    private val refreshLock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath.contains("api/auth/refresh")) return null
        if (responseCount(response) >= 2) return null

        return synchronized(refreshLock) {
            val priorBearer = bearerFromAuthHeader(response.request.header("Authorization"))
            val currentAccess = tokenStorage.accessToken()?.trim().orEmpty()
            if (currentAccess.isNotEmpty() && currentAccess != priorBearer) {
                return@synchronized response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccess")
                    .build()
            }

            val refresh = tokenStorage.refreshToken() ?: run {
                tokenStorage.clear()
                onSessionInvalidated()
                return@synchronized null
            }

            val refreshed = runCatching {
                OttixStartupTrace.mark("auth_refresh_blocking_call_begin")
                runBlocking { refreshService.refresh(RefreshRequest(refresh)) }.also {
                    OttixStartupTrace.mark("auth_refresh_blocking_call_done")
                }
            }.getOrNull() ?: run {
                tokenStorage.clear()
                onSessionInvalidated()
                return@synchronized null
            }

            val newAccess = refreshed.accessToken
            val newRefresh = refreshed.refreshToken
            if (newAccess.isNullOrBlank() || newRefresh.isNullOrBlank()) {
                tokenStorage.clear()
                onSessionInvalidated()
                return@synchronized null
            }
            tokenStorage.saveTokens(newAccess, newRefresh)
            response.request.newBuilder()
                .header("Authorization", "Bearer $newAccess")
                .build()
        }
    }

    private fun bearerFromAuthHeader(header: String?): String {
        val h = header?.trim() ?: return ""
        if (!h.startsWith("Bearer", ignoreCase = true)) return ""
        return h.drop(6).trimStart()
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}

object NetworkFactory {
    /** Sin [TenantDtoDeserializer] para no recursar al hidratar [TenantDto] dentro del deserializador. */
    private fun gsonWithoutTenantDtoAdapter() = GsonBuilder()
        .registerTypeAdapter(FavoriteChannelIdsResponse::class.java, FavoriteChannelIdsDeserializer())
        .create()

    private fun gsonWithTenantAdapter() = GsonBuilder()
        .registerTypeAdapter(FavoriteChannelIdsResponse::class.java, FavoriteChannelIdsDeserializer())
        .registerTypeAdapter(TenantDto::class.java, TenantDtoDeserializer(gsonWithoutTenantDtoAdapter()))
        .create()

    fun create(
        baseUrl: String,
        tokenStorage: TokenStorage,
        onSessionInvalidated: () -> Unit = {},
        /** null → 15 s (conexión) / 20 s (lectura y escritura). */
        connectTimeoutSeconds: Long? = null,
        readTimeoutSeconds: Long? = null,
        writeTimeoutSeconds: Long? = null,
    ): OttixApiService {
        val connectSec = connectTimeoutSeconds ?: 15L
        val readSec = readTimeoutSeconds ?: 20L
        val writeSec = writeTimeoutSeconds ?: 20L
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val gson = gsonWithTenantAdapter()

        val refreshClient = OkHttpClient.Builder().build()
        val refreshRetrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(refreshClient)
            .build()
        val refreshService = refreshRetrofit.create(OttixApiService::class.java)

        val client = OkHttpClient.Builder()
            .addInterceptor(HttpCallTimingInterceptor())
            .addInterceptor(AuthInterceptor(tokenStorage))
            .addInterceptor(logging)
            .connectTimeout(connectSec, TimeUnit.SECONDS)
            .readTimeout(readSec, TimeUnit.SECONDS)
            .writeTimeout(writeSec, TimeUnit.SECONDS)
            .authenticator(RefreshAuthenticator(tokenStorage, refreshService, onSessionInvalidated))
            .build()

        Log.i(
            OttixStartupTrace.TAG,
            "okhttp_limits connectSec=$connectSec readSec=$readSec writeSec=$writeSec base=${baseUrl.trimEnd('/').take(72)}",
        )

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(client)
            .build()
            .create(OttixApiService::class.java)
    }

    /**
     * Cliente sin [AuthInterceptor] ni [RefreshAuthenticator]: rutas como gestión de dispositivos
     * por código usan solo el header `Authorization` explícito en cada llamada.
     */
    fun createUnauthenticatedOttixApi(
        baseUrl: String,
        connectTimeoutSeconds: Long? = null,
        readTimeoutSeconds: Long? = null,
        writeTimeoutSeconds: Long? = null,
    ): OttixApiService {
        val connectSec = connectTimeoutSeconds ?: 15L
        val readSec = readTimeoutSeconds ?: 20L
        val writeSec = writeTimeoutSeconds ?: 20L
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val gson = gsonWithTenantAdapter()
        val client =
            OkHttpClient.Builder()
                .addInterceptor(HttpCallTimingInterceptor())
                .addInterceptor(logging)
                .connectTimeout(connectSec, TimeUnit.SECONDS)
                .readTimeout(readSec, TimeUnit.SECONDS)
                .writeTimeout(writeSec, TimeUnit.SECONDS)
                .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(client)
            .build()
            .create(OttixApiService::class.java)
    }
}
