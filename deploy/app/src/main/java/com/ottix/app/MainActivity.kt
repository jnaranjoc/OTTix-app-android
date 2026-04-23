package com.ottix.app

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ottix.app.core.network.OttixStartupTrace
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.app.core.ui.theme.OttixTheme
import com.ottix.app.di.AppContainer
import com.ottix.app.feature.auth.AuthViewModel
import com.ottix.app.feature.auth.ForgotPasswordScreen
import com.ottix.app.feature.auth.ForgotPasswordViewModel
import com.ottix.app.feature.auth.LoginScreen
import com.ottix.app.feature.auth.ResetPasswordScreen
import com.ottix.app.feature.auth.ResetPasswordViewModel
import com.ottix.app.feature.tenant.TenantSelectionScreen
import com.ottix.app.feature.tenant.TenantViewModel
import com.ottix.app.presentation.navigation.Destination
import kotlinx.coroutines.yield

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        OttixStartupTrace.resetOrigin()
        OttixStartupTrace.mark("mainActivity_onCreate_start")
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val navEffects = ViewModelProvider(this)[MainNavEffectsViewModel::class.java]
        OttixStartupTrace.mark("mainActivity_navEffects_ingestDeepLink_begin")
        navEffects.ingestIfPasswordResetDeepLink(intent)
        OttixStartupTrace.mark("mainActivity_navEffects_ingestDeepLink_done")
        OttixStartupTrace.mark("mainActivity_appContainer_construct_begin")
        val container = AppContainer(applicationContext)
        OttixStartupTrace.mark("mainActivity_appContainer_construct_done")
        OttixStartupTrace.mark("mainActivity_setContent_begin")
        setContent {
            OttixApp(container, navEffects)
        }
        OttixStartupTrace.mark("mainActivity_setContent_done")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ViewModelProvider(this)[MainNavEffectsViewModel::class.java].ingestIfPasswordResetDeepLink(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Log.d(
            "OttixPlayer",
            "Activity onConfigurationChanged orientation=${newConfig.orientation} " +
                "screenLayout=${newConfig.screenLayout}",
        )
    }
}

/** Preparación del tenant Veloox (API base) en la misma pantalla de acceso. */
private sealed class LoginBootstrapState {
    data object Checking : LoginBootstrapState()
    data object Ready : LoginBootstrapState()
    data class Failed(val message: String) : LoginBootstrapState()
}

@Composable
private fun OttixApp(container: AppContainer, navEffects: MainNavEffectsViewModel) {
    val nav = rememberNavController()
    var primary by remember { mutableStateOf<String?>(null) }
    var accent by remember { mutableStateOf<String?>(null) }
    var bg by remember { mutableStateOf<String?>(null) }
    var themeRefresh by remember { mutableStateOf(0) }

    LaunchedEffect(themeRefresh) {
        OttixStartupTrace.mark("compose_theme_getTenantThemeColors_begin refresh=$themeRefresh")
        val t = container.configStore.getTenantThemeColors()
        OttixStartupTrace.mark("compose_theme_getTenantThemeColors_done")
        primary = t.primaryHex
        accent = t.accentHex
        bg = t.backgroundHex
    }

    val startDestination =
        if (BuildConfig.DEFAULT_TENANT_SLUG.isNotBlank()) {
            Destination.Login.route
        } else {
            Destination.TenantSelection.route
        }

    val pendingReset by navEffects.pendingPasswordResetToken.collectAsStateWithLifecycle()

    /** Deep link del correo → pantalla de nueva contraseña (bootstrap del tenant si hace falta). */
    LaunchedEffect(pendingReset) {
        val t = pendingReset?.trim().orEmpty().ifBlank { null } ?: return@LaunchedEffect
        OttixStartupTrace.mark("compose_deepLink_reset_begin")
        if (BuildConfig.DEFAULT_TENANT_SLUG.isNotBlank()) {
            OttixStartupTrace.mark("compose_deepLink_getBaseUrlOrNull_begin")
            val base = container.configStore.getBaseUrlOrNull()
            OttixStartupTrace.mark("compose_deepLink_getBaseUrlOrNull_done hasBase=${!base.isNullOrBlank()}")
            if (base.isNullOrBlank()) {
                OttixStartupTrace.mark("compose_deepLink_bootstrapTenant_begin")
                val ok = container.bootstrapTenant().isSuccess
                OttixStartupTrace.mark("compose_deepLink_bootstrapTenant_done ok=$ok")
                if (!ok) {
                    navEffects.clearPendingPasswordResetToken()
                    return@LaunchedEffect
                }
            }
        }
        if (container.configStore.getBaseUrlOrNull().isNullOrBlank()) {
            navEffects.clearPendingPasswordResetToken()
            OttixStartupTrace.mark("compose_deepLink_reset_abort_no_base")
            return@LaunchedEffect
        }
        OttixStartupTrace.mark("compose_deepLink_navigate_reset_begin")
        nav.navigate(Destination.ResetPassword.createRoute(t)) {
            launchSingleTop = true
        }
        navEffects.clearPendingPasswordResetToken()
        OttixStartupTrace.mark("compose_deepLink_navigate_reset_done")
    }

    /** Si hay base URL y sesión (tokens), entra a Main sin volver a pedir contraseña. La contraseña nunca se guarda. */
    LaunchedEffect(Unit) {
        OttixStartupTrace.mark("compose_autoMain_begin")
        if (!navEffects.pendingPasswordResetToken.value.isNullOrBlank()) {
            OttixStartupTrace.mark("compose_autoMain_skip_pending_reset")
            return@LaunchedEffect
        }
        OttixStartupTrace.mark("compose_autoMain_getBaseUrlOrNull_begin")
        val base = container.configStore.getBaseUrlOrNull()
        OttixStartupTrace.mark("compose_autoMain_getBaseUrlOrNull_done hasBase=${!base.isNullOrBlank()}")
        if (base.isNullOrBlank()) {
            OttixStartupTrace.mark("compose_autoMain_skip_no_base")
            return@LaunchedEffect
        }
        OttixStartupTrace.mark("compose_autoMain_isAuthenticated_begin")
        val authed = container.authRepository.isAuthenticated()
        OttixStartupTrace.mark("compose_autoMain_isAuthenticated_done authed=$authed")
        if (!authed) {
            OttixStartupTrace.mark("compose_autoMain_skip_not_authed")
            return@LaunchedEffect
        }
        yield()
        OttixStartupTrace.mark("compose_autoMain_navigate_main_begin")
        nav.navigate(Destination.Main.route) {
            popUpTo(0) { inclusive = true }
        }
        OttixStartupTrace.mark("compose_autoMain_navigate_main_done")
    }

    val invalidSessionEpoch by container.invalidSessionEpoch.collectAsStateWithLifecycle()
    LaunchedEffect(invalidSessionEpoch) {
        if (invalidSessionEpoch > 0) {
            nav.navigate(Destination.Login.route) {
                popUpTo(0) { inclusive = true }
            }
            // Sin esto el contador queda >0: un login exitoso vuelve a Main y el efecto re-navega a Login (bucle / OOM).
            container.resetInvalidSessionSignal()
        }
    }

    OttixTheme(primaryHex = primary, accentHex = accent, backgroundHex = bg) {
        NavHost(navController = nav, startDestination = startDestination) {
            composable(Destination.TenantSelection.route) {
                val vm: TenantViewModel = viewModel(factory = TenantViewModel.factory(container.tenantRepository))
                TenantSelectionScreen(
                    vm = vm,
                    initialBaseUrl = BuildConfig.BOOTSTRAP_BASE_URL,
                    onApplyBaseUrl = { baseUrl ->
                        container.applyBaseUrl(baseUrl)
                    },
                    onTenantChosen = {
                        container.refreshApiAfterTenantSelection()
                        nav.navigate(Destination.Login.route) {
                            popUpTo(Destination.TenantSelection.route) { inclusive = true }
                        }
                    },
                    onTenantTheme = { tenant ->
                        primary = tenant.primaryColor
                        accent = tenant.accentColor
                        bg = tenant.backgroundColor
                    },
                    onLogin = { nav.navigate(Destination.Login.route) },
                    onSuspended = { nav.navigate(Destination.TenantSuspended.route) },
                    onNotFound = { nav.navigate(Destination.TenantError.route) },
                    qaAutoTenantSlug = BuildConfig.DEFAULT_TENANT_SLUG,
                )
            }
            composable(Destination.Login.route) {
                val vm: AuthViewModel = viewModel(factory = AuthViewModel.factory(container.authRepository))
                var bootstrapAttempt by remember { mutableStateOf(0) }
                var bootstrapState by remember { mutableStateOf<LoginBootstrapState>(LoginBootstrapState.Checking) }
                var loginBranding by remember { mutableStateOf<TenantBrandingPersisted?>(null) }

                LaunchedEffect(bootstrapState, bootstrapAttempt) {
                    OttixStartupTrace.mark("compose_login_readBranding_begin state=$bootstrapState attempt=$bootstrapAttempt")
                    loginBranding = container.configStore.getTenantBranding()
                    OttixStartupTrace.mark("compose_login_readBranding_done")
                }

                LaunchedEffect(bootstrapState) {
                    if (bootstrapState is LoginBootstrapState.Ready) {
                        OttixStartupTrace.mark("compose_login_bootstrap_state_ready")
                    }
                }

                LaunchedEffect(bootstrapAttempt) {
                    OttixStartupTrace.mark("compose_login_bootstrap_effect_begin attempt=$bootstrapAttempt")
                    bootstrapState = LoginBootstrapState.Checking
                    OttixStartupTrace.mark("compose_login_getBaseUrlOrNull_begin")
                    val existing = container.configStore.getBaseUrlOrNull()
                    OttixStartupTrace.mark("compose_login_getBaseUrlOrNull_done hasSavedBase=${existing != null}")
                    if (existing != null) {
                        // Sin red solo si ya hay logo persistido (URL); con solo appName y sin logoUrl el skip dejaba iniciales "VE" sin refrescar.
                        val slug = BuildConfig.DEFAULT_TENANT_SLUG.trim()
                        OttixStartupTrace.mark("compose_login_savedBase_resolve_slug slugLen=${slug.length}")
                        val activeSlug = container.configStore.getActiveTenantSlug()?.trim().orEmpty()
                        val persisted = container.configStore.getTenantBranding()
                        val slugAligned =
                            slug.isEmpty() ||
                                activeSlug.isEmpty() ||
                                activeSlug.equals(slug, ignoreCase = true)
                        val hasPersistedLogo = persisted.logoUrl?.isNotBlank() == true
                        val skipTenantNetwork =
                            slug.isNotEmpty() && slugAligned && hasPersistedLogo
                        if (slug.isNotEmpty() && !skipTenantNetwork) {
                            OttixStartupTrace.mark("compose_login_savedBase_getTenantBySlug_begin")
                            runCatching { container.tenantRepository.getTenantBySlug(slug) }
                            OttixStartupTrace.mark("compose_login_savedBase_getTenantBySlug_done")
                        } else if (skipTenantNetwork) {
                            OttixStartupTrace.mark("compose_login_savedBase_skip_getTenantBySlug_use_persisted")
                        }
                        loginBranding = if (skipTenantNetwork) persisted else container.configStore.getTenantBranding()
                        OttixStartupTrace.mark("compose_login_savedBase_getTenantBranding_done")
                        themeRefresh++
                        bootstrapState = LoginBootstrapState.Ready
                        OttixStartupTrace.mark("compose_login_savedBase_path_complete")
                        return@LaunchedEffect
                    }
                    if (BuildConfig.DEFAULT_TENANT_SLUG.isBlank()) {
                        bootstrapState = LoginBootstrapState.Failed("Configura el servidor y el tenant.")
                        OttixStartupTrace.mark("compose_login_bootstrap_failed_blank_slug")
                        return@LaunchedEffect
                    }
                    OttixStartupTrace.mark("compose_login_call_bootstrapTenant_begin")
                    val r = container.bootstrapTenant()
                    OttixStartupTrace.mark("compose_login_call_bootstrapTenant_done ok=${r.isSuccess}")
                    if (r.isSuccess) {
                        // Mismo turno que bootstrap: evita carrera con el otro LaunchedEffect (solo leía branding al cambiar estado).
                        OttixStartupTrace.mark("compose_login_cold_getTenantBranding_begin")
                        loginBranding = container.configStore.getTenantBranding()
                        OttixStartupTrace.mark("compose_login_cold_getTenantBranding_done")
                        themeRefresh++
                        bootstrapState = LoginBootstrapState.Ready
                        OttixStartupTrace.mark("compose_login_cold_path_complete")
                    } else {
                        val msg = r.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                            ?: "No se pudo conectar con Veloox"
                        bootstrapState = LoginBootstrapState.Failed(msg)
                        OttixStartupTrace.mark("compose_login_bootstrap_failed msgLen=${msg.length}")
                    }
                }

                LoginScreen(
                    vm = vm,
                    defaultEmail = BuildConfig.DEFAULT_LOGIN_EMAIL,
                    defaultPassword = BuildConfig.DEFAULT_LOGIN_PASSWORD,
                    formEnabled = bootstrapState is LoginBootstrapState.Ready,
                    connectionStatus = when (val s = bootstrapState) {
                        is LoginBootstrapState.Checking -> "Conectando con Veloox…"
                        is LoginBootstrapState.Failed -> s.message
                        is LoginBootstrapState.Ready -> null
                    },
                    showRetryConnection = bootstrapState is LoginBootstrapState.Failed,
                    onRetryConnection = { bootstrapAttempt++ },
                    tenantAppName = loginBranding?.appName,
                    tenantLogoUrl = loginBranding?.logoUrl,
                    tenantLogoDisplayMode = loginBranding?.logoDisplayMode,
                    showTenantNameInHeader = loginBranding?.showSidebarAppName ?: true,
                    onForgotPassword = { nav.navigate(Destination.ForgotPassword.route) },
                    onSuccess = {
                        nav.navigate(Destination.Main.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
            composable(Destination.ForgotPassword.route) {
                val vm: ForgotPasswordViewModel =
                    viewModel(factory = ForgotPasswordViewModel.factory(container.authRepository))
                ForgotPasswordScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onSuccessNavigateToLogin = {
                        nav.popBackStack(Destination.Login.route, inclusive = false)
                    },
                )
            }
            composable(
                route = Destination.ResetPassword.route,
                arguments = listOf(
                    navArgument("token") { type = NavType.StringType },
                ),
            ) { entry ->
                val rawToken = entry.arguments?.getString("token").orEmpty()
                val vm: ResetPasswordViewModel =
                    viewModel(
                        factory = ResetPasswordViewModel.factory(container.authRepository, rawToken),
                    )
                ResetPasswordScreen(
                    vm = vm,
                    onDoneNavigateToLogin = {
                        nav.navigate(Destination.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
            composable(Destination.Main.route) {
                MainShell(
                    container = container,
                    onLogout = {
                        nav.navigate(Destination.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
            composable(Destination.TenantError.route) { Text("Tenant inexistente") }
            composable(Destination.TenantSuspended.route) { Text("Tenant suspendido: acceso no permitido") }
        }
    }
}
