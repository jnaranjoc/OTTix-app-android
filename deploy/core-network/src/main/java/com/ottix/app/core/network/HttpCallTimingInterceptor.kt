package com.ottix.app.core.network

import android.os.SystemClock
import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response

/** Mide wall-clock de cada request HTTP (incluye DNS, TCP, TLS, body). */
internal class HttpCallTimingInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url.toString()
        val method = chain.request().method
        val t0 = SystemClock.elapsedRealtime()
        val cum = OttixStartupTrace.cumMsSinceOriginOrNull()?.let { " cumSinceOriginMs=$it" } ?: ""
        Log.i(OttixStartupTrace.TAG, "http_begin$cum $method ${url.take(160)}")
        return try {
            val response = chain.proceed(chain.request())
            val dt = SystemClock.elapsedRealtime() - t0
            Log.i(
                OttixStartupTrace.TAG,
                "http_end ok=true wallMs=$dt code=${response.code} $method ${url.take(160)}",
            )
            response
        } catch (e: Throwable) {
            val dt = SystemClock.elapsedRealtime() - t0
            Log.e(
                OttixStartupTrace.TAG,
                "http_end ok=false wallMs=$dt err=${e.javaClass.simpleName} msg=${e.message?.take(80)} $method ${url.take(160)}",
            )
            throw e
        }
    }
}
