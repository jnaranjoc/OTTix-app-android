package com.ottix.tv.navigation

import kotlin.text.Charsets

sealed class TvDestination(val route: String) {
    data object Splash : TvDestination("splash")
    data object Login : TvDestination("login")
    /** Grafo anidado: comparte ViewModel entre solicitar / verificar / sesiones. */
    data object DeviceMgmtGraph : TvDestination("device_mgmt_flow")
    data object DeviceMgmtRequest : TvDestination("dm_request")
    data object DeviceMgmtVerify : TvDestination("dm_verify")
    data object DeviceMgmtSessions : TvDestination("dm_sessions")

    /** Contenedor con pestañas (Home, Guía, Favoritos, Recientes, Cuenta). */
    data object Main : TvDestination("main")

    data object Player : TvDestination("tv_player/{streamPayload}?channelName={channelName}") {
        fun createRoute(streamPayload: String, channelName: String): String {
            val enc = java.net.URLEncoder.encode(channelName, Charsets.UTF_8.name()).replace("+", "%20")
            return "tv_player/$streamPayload?channelName=$enc"
        }
    }
}
