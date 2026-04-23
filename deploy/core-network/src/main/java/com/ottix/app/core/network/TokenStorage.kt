package com.ottix.app.core.network

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class TokenStorage(context: Context) {
    private val prefs: SharedPreferences

    init {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = createEncryptedPrefsWithRecovery(context, masterKey)
    }

    fun accessToken(): String? = prefs.getString("access_token", null)
    fun refreshToken(): String? = prefs.getString("refresh_token", null)

    fun saveTokens(access: String, refresh: String) {
        // commit() evita carrera: tras login, /api/me/* debe leer el token en el siguiente request.
        prefs.edit().putString("access_token", access).putString("refresh_token", refresh).commit()
    }

    fun clear() {
        prefs.edit().clear().commit()
    }

    /** Snapshot del último usuario conocido (login o /me) para mostrar Cuenta si la API falla. */
    fun saveSessionUserJson(json: String?) {
        val ed = prefs.edit()
        if (json.isNullOrBlank()) ed.remove("session_user_json") else ed.putString("session_user_json", json)
        ed.commit()
    }

    fun sessionUserJson(): String? = prefs.getString("session_user_json", null)
}

private fun createEncryptedPrefsWithRecovery(
    context: Context,
    masterKey: MasterKey,
): SharedPreferences {
    val fileName = "ottix_auth"
    return runCatching {
        EncryptedSharedPreferences.create(
            context,
            fileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.getOrElse { firstError ->
        // Algunos dispositivos invalidan/rotan el Keystore y dejan el payload cifrado ilegible.
        Log.w("OttixSecurity", "Encrypted prefs corruptas; reiniciando almacenamiento seguro", firstError)
        context.getSharedPreferences(fileName, Context.MODE_PRIVATE).edit().clear().commit()
        EncryptedSharedPreferences.create(
            context,
            fileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }
}
