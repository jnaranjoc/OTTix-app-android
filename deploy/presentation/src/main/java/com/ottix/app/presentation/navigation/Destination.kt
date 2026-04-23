package com.ottix.app.presentation.navigation

sealed class Destination(val route: String) {
    data object TenantSelection : Destination("tenant_selection")
    data object Login : Destination("login")
    data object ForgotPassword : Destination("forgot_password")
    data object ResetPassword : Destination("reset_password/{token}") {
        fun createRoute(token: String): String {
            val enc = java.net.URLEncoder.encode(token, Charsets.UTF_8.name()).replace("+", "%20")
            return "reset_password/$enc"
        }
    }

    data object Main : Destination("main")
    data object Home : Destination("home")
    data object Live : Destination("live")
    data object Favorites : Destination("favorites")
    data object Account : Destination("account")
    data object TenantError : Destination("tenant_error")
    data object TenantSuspended : Destination("tenant_suspended")
}
