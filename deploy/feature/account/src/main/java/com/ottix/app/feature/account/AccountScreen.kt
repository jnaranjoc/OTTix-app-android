package com.ottix.app.feature.account

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ottix.app.domain.common.UiState
import com.ottix.app.feature.account.R

@Composable
fun AccountScreen(vm: AccountViewModel, onLogout: () -> Unit) {
    val state = vm.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current
    val appVersionName = remember(context.packageName) { readAppVersionName(context) }
    LaunchedEffect(Unit) { vm.loadProfile() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        when (state) {
            UiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            is UiState.Error -> {
                Text(
                    text = state.message,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            is UiState.Success -> {
                val user = state.data
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Text(
                        text = stringResource(R.string.account_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                        ),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.account_section_profile),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                AccountInfoRow(
                                    label = stringResource(R.string.account_label_name),
                                    value = user.name?.takeIf { it.isNotBlank() } ?: "—",
                                )
                                AccountInfoRow(
                                    label = stringResource(R.string.account_label_email),
                                    value = user.email.ifBlank { "—" },
                                )
                                if (user.role.isNotBlank()) {
                                    AccountInfoRow(
                                        label = stringResource(R.string.account_label_role),
                                        value = user.role,
                                    )
                                }
                                if (user.status.isNotBlank()) {
                                    AccountInfoRow(
                                        label = stringResource(R.string.account_label_status),
                                        value = user.status,
                                    )
                                }
                                user.tenantSlug?.takeIf { it.isNotBlank() }?.let { slug ->
                                    AccountInfoRow(
                                        label = stringResource(R.string.account_label_tenant),
                                        value = slug,
                                    )
                                }
                                user.tenantId?.takeIf { it.isNotBlank() && user.tenantSlug.isNullOrBlank() }?.let { tid ->
                                    AccountInfoRow(
                                        label = stringResource(R.string.account_label_tenant),
                                        value = tid,
                                    )
                                }
                                user.deviceQuota?.let { q ->
                                    val a = q.activeDevices
                                    val m = q.maxDevices
                                    if (a != null && m != null) {
                                        AccountInfoRow(
                                            label = stringResource(R.string.account_label_devices),
                                            value = "$a / $m",
                                        )
                                    }
                                }
                                if (user.deviceQuota == null) {
                                    user.devices?.let { d ->
                                        AccountInfoRow(
                                            label = stringResource(R.string.account_label_devices),
                                            value = d.toString(),
                                        )
                                    }
                                }
                                user.createdAt?.takeIf { it.isNotBlank() }?.let { created ->
                                    AccountInfoRow(
                                        label = stringResource(R.string.account_label_created),
                                        value = created,
                                    )
                                }
                                user.id.takeIf { it.isNotBlank() }?.let { uid ->
                                    AccountInfoRow(
                                        label = stringResource(R.string.account_label_user_id),
                                        value = uid,
                                        valueStyle = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                        ),
                        shape = RoundedCornerShape(16.dp),
                        onClick = { vm.logout(onLogout) },
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ExitToApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = stringResource(R.string.account_logout),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = "Versión $appVersionName",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        )
    }
}

@Composable
private fun AccountInfoRow(
    label: String,
    value: String,
    valueStyle: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        )
        Text(
            text = value,
            style = valueStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun readAppVersionName(context: android.content.Context): String =
    runCatching {
        val pm = context.packageManager
        val pkg = context.packageName
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0)).versionName
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0).versionName
        }
    }.getOrNull().orEmpty()
