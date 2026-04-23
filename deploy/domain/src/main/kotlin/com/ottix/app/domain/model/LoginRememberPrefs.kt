package com.ottix.app.domain.model

/** Preferencias solo en cliente: recordar email; nunca contraseña. */
data class LoginRememberPrefs(
    val rememberMe: Boolean = false,
    val email: String = "",
)
