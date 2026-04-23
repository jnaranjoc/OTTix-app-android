package com.ottix.app.feature.tenant

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ottix.app.core.ui.theme.R as UiThemeR
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.model.Tenant
import com.ottix.app.domain.model.TenantSummary

@Composable
@Suppress("UNUSED_PARAMETER")
fun TenantSelectionScreen(
    vm: TenantViewModel,
    /** Valor inicial del campo URL (p. ej. [BuildConfig.BOOTSTRAP_BASE_URL]). */
    initialBaseUrl: String = "",
    onApplyBaseUrl: (String) -> Unit,
    onTenantChosen: (String) -> Unit,
    onTenantTheme: (Tenant) -> Unit,
    onLogin: () -> Unit,
    onSuspended: () -> Unit,
    onNotFound: () -> Unit,
    qaAutoTenantSlug: String = "",
) {
    val tenants by vm.tenants.collectAsStateWithLifecycle()
    val tenantBundle by vm.tenantBundle.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<String?>(null) }
    var baseUrl by remember { mutableStateOf(initialBaseUrl) }
    var baseUrlError by remember { mutableStateOf<String?>(null) }
    var didAutoSelectQaTenant by remember { mutableStateOf(false) }

    LaunchedEffect(tenants, qaAutoTenantSlug) {
        if (didAutoSelectQaTenant || qaAutoTenantSlug.isBlank()) return@LaunchedEffect
        val list = (tenants as? UiState.Success<List<TenantSummary>>)?.data ?: return@LaunchedEffect
        if (list.any { it.slug == qaAutoTenantSlug }) {
            didAutoSelectQaTenant = true
            selected = qaAutoTenantSlug
            vm.selectTenant(qaAutoTenantSlug)
        }
    }

    LaunchedEffect(tenantBundle) {
        val bundleState = tenantBundle as? UiState.Success ?: return@LaunchedEffect
        val bundle = bundleState.data
        when {
            bundle.tenant.status != "active" -> onSuspended()
            !bundle.access.allowed -> onSuspended()
            else -> {
                onTenantTheme(bundle.tenant)
                onTenantChosen(selected ?: bundle.tenant.slug)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = stringResource(UiThemeR.string.brand_app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item {
                Text(
                    text = "Conecta tu backend y elige un tenant",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                )
            }
            item {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL del backend") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                    ),
                )
            }
            item {
                Card(
                    onClick = {
                        runCatching { onApplyBaseUrl(baseUrl) }
                            .onSuccess {
                                baseUrlError = null
                                vm.loadTenants()
                            }
                            .onFailure {
                                baseUrlError = it.message ?: "Base URL invalida"
                            }
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "Guardar URL y cargar tenants",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            item {
                baseUrlError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }

            when (tenants) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is UiState.Error -> item { Text((tenants as UiState.Error).message) }
                is UiState.Success -> {
                    items((tenants as UiState.Success<List<TenantSummary>>).data, key = { it.slug }) { t ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = t.slug
                                    vm.selectTenant(t.slug)
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    t.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    t.slug,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                )
                            }
                        }
                    }
                }
            }

            when (tenantBundle) {
                is UiState.Error -> item { Text((tenantBundle as UiState.Error).message) }
                else -> {}
            }

            item {
                Card(
                    onClick = onLogin,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "Iniciar sesión",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}
