package com.ottix.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ottix.app.core.ui.components.OttTenantLogo
import com.ottix.app.core.ui.theme.R as UiThemeR
import com.ottix.app.domain.common.UiState
import kotlin.math.min

/** Solo pantalla de login: marca más presente que en la barra del home. */
private const val LoginLogoScale = 1.3f

@Composable
fun LoginScreen(
    vm: AuthViewModel,
    defaultEmail: String = "",
    defaultPassword: String = "",
    /** false mientras se prepara el tenant (Veloox) en segundo plano. */
    formEnabled: Boolean = true,
    /** Mensaje bajo el subtítulo: conexión o error de configuración. */
    connectionStatus: String? = null,
    showRetryConnection: Boolean = false,
    onRetryConnection: () -> Unit = {},
    /** Branding del tenant (misma fuente que la barra superior del home). */
    tenantAppName: String? = null,
    tenantLogoUrl: String? = null,
    tenantLogoDisplayMode: String? = null,
    showTenantNameInHeader: Boolean = true,
    onForgotPassword: () -> Unit = {},
    onSuccess: () -> Unit,
) {
    var email by remember { mutableStateOf(defaultEmail) }
    var password by remember { mutableStateOf(defaultPassword) }
    var rememberMe by remember { mutableStateOf(false) }
    val state by vm.state.collectAsStateWithLifecycle()
    val rememberPrefs by vm.rememberPrefs.collectAsStateWithLifecycle()

    val fallbackBrand = stringResource(UiThemeR.string.brand_app_name)
    val displayTitle =
        tenantAppName?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackBrand

    LaunchedEffect(rememberPrefs, defaultEmail) {
        val remembered = rememberPrefs.email.trim()
        if (remembered.isNotEmpty()) {
            email = remembered
        } else if (defaultEmail.isNotBlank()) {
            email = defaultEmail
        }
        rememberMe = rememberPrefs.rememberMe
    }

    LaunchedEffect(state) {
        if (state is UiState.Success) onSuccess()
    }

    val showName = showTenantNameInHeader
    val baseLogoH = loginLogoSize(showName, tenantLogoDisplayMode)
    val baseLogoW = loginLogoMaxWidth(baseLogoH, showName)
    val logoSize = (baseLogoH.value * LoginLogoScale).dp
    val logoMaxW = (baseLogoW.value * LoginLogoScale).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!formEnabled) {
                    Box(
                        modifier = Modifier
                            .height(logoSize)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(40.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 14.dp, start = 8.dp, end = 8.dp),
                    )
                } else {
                    when {
                        showName -> {
                            OttTenantLogo(
                                appName = displayTitle,
                                logoUrl = tenantLogoUrl,
                                size = logoSize,
                                maxWidth = logoMaxW,
                                showTenantName = true,
                                bundledFallbackResId = UiThemeR.drawable.ic_tenant_veloox_bundled_logo,
                            )
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 14.dp, start = 8.dp, end = 8.dp),
                            )
                        }
                        !tenantLogoUrl.isNullOrBlank() -> {
                            OttTenantLogo(
                                appName = displayTitle,
                                logoUrl = tenantLogoUrl,
                                size = logoSize,
                                maxWidth = logoMaxW,
                                showTenantName = false,
                                bundledFallbackResId = UiThemeR.drawable.ic_tenant_veloox_bundled_logo,
                            )
                        }
                        else -> {
                            OttTenantLogo(
                                appName = displayTitle,
                                logoUrl = null,
                                size = logoSize,
                                maxWidth = logoMaxW,
                                showTenantName = true,
                                bundledFallbackResId = UiThemeR.drawable.ic_tenant_veloox_bundled_logo,
                            )
                        }
                    }
                }
            }
            Text(
                text = "Ingresa usuario y contraseña",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            Text(
                text = "Acceso seguro a tu cuenta",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 20.dp),
            )
            if (!connectionStatus.isNullOrBlank()) {
                Text(
                    text = connectionStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (showRetryConnection) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    },
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            if (showRetryConnection) {
                TextButton(
                    onClick = onRetryConnection,
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Text("Reintentar conexión")
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                ),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Usuario") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        readOnly = !formEnabled,
                        enabled = formEnabled,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f),
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        ),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        readOnly = !formEnabled,
                        enabled = formEnabled,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f),
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onForgotPassword, enabled = formEnabled) {
                            Text("¿Olvidaste tu contraseña?")
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = { rememberMe = it },
                            enabled = formEnabled,
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recordar usuario",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            )
                            Text(
                                text = "No guardamos la contraseña. Si cierras sesión, vuelve a pedirla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            )
                        }
                    }
                    Card(
                        onClick = { if (formEnabled) vm.login(email, password, rememberMe) },
                        enabled = formEnabled,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "Entrar",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    when (state) {
                        is UiState.Loading -> Text(
                            "Validando credenciales…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        )
                        is UiState.Error -> {
                            val msg = (state as UiState.Error).message
                            if (msg.isNotBlank()) {
                                Text(
                                    msg,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        is UiState.Success -> {}
                    }
                }
            }
        }
    }
}

private fun loginLogoSize(showTenantName: Boolean, logoDisplayMode: String?): Dp {
    val m = logoDisplayMode?.trim()?.lowercase().orEmpty()
    return when (m) {
        "compact", "small" -> if (showTenantName) 40.dp else 52.dp
        "large", "hero", "wide", "tall" -> if (showTenantName) 52.dp else 72.dp
        else -> if (showTenantName) 46.dp else 60.dp
    }
}

private fun loginLogoMaxWidth(logoHeight: Dp, showTenantName: Boolean): Dp =
    if (showTenantName) {
        min(logoHeight.value * 1.42f, 120f).dp
    } else {
        min(logoHeight.value * 2.9f, 240f).dp
    }
