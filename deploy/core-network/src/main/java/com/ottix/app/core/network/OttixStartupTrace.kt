package com.ottix.app.core.network

import android.os.SystemClock
import android.util.Log

/**
 * Marcas monotónicas (ms desde boot del dispositivo) para diagnosticar arranque.
 * Filtrar Logcat: `OttixStartup`.
 */
object OttixStartupTrace {
    const val TAG = "OttixStartup"

    private val lock = Any()
    private var originMs: Long = 0L
    private var lastMs: Long = 0L

    /** Reinicia el origen (p. ej. nueva Activity); normalmente no hace falta. */
    fun resetOrigin() {
        synchronized(lock) {
            originMs = 0L
            lastMs = 0L
        }
    }

    fun mark(phase: String) {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (originMs == 0L) {
                originMs = now
                lastMs = now
                Log.i(TAG, "origin_set wallElapsedMs=$now phase=$phase")
            }
            val cum = now - originMs
            val delta = now - lastMs
            lastMs = now
            Log.i(
                TAG,
                "phase=$phase deltaMs=$delta cumMs=$cum thread=${Thread.currentThread().name}",
            )
        }
    }

    /** Milisegundos desde [mark] inicial, o null si aún no hubo primera marca. */
    fun cumMsSinceOriginOrNull(): Long? {
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (originMs == 0L) return null
            return now - originMs
        }
    }
}
