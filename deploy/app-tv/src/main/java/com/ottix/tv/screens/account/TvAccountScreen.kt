package com.ottix.tv.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.app.domain.model.ConnectedDeviceInfo
import com.ottix.app.domain.model.CurrentDeviceInfo
import com.ottix.app.domain.model.User
import com.ottix.tv.R
import com.ottix.tv.components.TvCard
import com.ottix.tv.components.TvPill
import com.ottix.tv.di.TvDependencies

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvAccountScreen(
    dependencies: TvDependencies,
    branding: TenantBrandingPersisted?,
    onLogout: () -> Unit,
    /** Pestaña Cuenta (barra superior) para DPAD ↑ desde el primer control útil. */
    tabsUpFocusRequester: FocusRequester? = null,
) {
    val vm: TvAccountViewModel = viewModel(factory = TvAccountViewModel.factory(dependencies))
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.load()
    }

    LaunchedEffect(Unit) {
        vm.logoutDone.collect {
            onLogout()
        }
    }

    val appLabel =
        branding?.appName?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.app_name)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                )
                .padding(top = 24.dp, start = 48.dp, end = 48.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = stringResource(R.string.tv_account_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = appLabel,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.tv_account_app_version),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )

        when (val s = state) {
            TvAccountUiState.Loading -> {
                Column(
                    modifier = Modifier.padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.tv_account_loading),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    )
                }
            }

            is TvAccountUiState.Error -> {
                Text(
                    text =
                        if (s.isSessionLikelyExpired) {
                            stringResource(R.string.tv_account_session_expired)
                        } else {
                            s.message
                        },
                    style = MaterialTheme.typography.bodyLarge,
                    color =
                        if (s.isSessionLikelyExpired) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                )
                TvPill(
                    label = stringResource(R.string.tv_home_retry),
                    onClick = vm::load,
                    upFocusRequester = tabsUpFocusRequester,
                )
                TvPill(
                    label = stringResource(R.string.tv_account_logout),
                    onClick = { vm.logout() },
                )
            }

            is TvAccountUiState.Content -> {
                var showDevices by remember { mutableStateOf(false) }
                val hasDeviceList = s.user.deviceQuota?.connectedDevices?.isNotEmpty() == true
                TvAccountDeviceSection(
                    user = s.user,
                    showDevices = showDevices,
                    onToggleDevices = { showDevices = !showDevices },
                    hasDeviceList = hasDeviceList,
                    tabsUpFocusRequester = tabsUpFocusRequester,
                )
                Text(
                    text = stringResource(R.string.tv_account_session_ok),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.tv_account_email, s.user.email),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                )
                s.user.name?.takeIf { it.isNotBlank() }?.let { name ->
                    Text(
                        text = stringResource(R.string.tv_account_name, name),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    )
                }
                TvPill(
                    label = stringResource(R.string.tv_account_logout),
                    onClick = { vm.logout() },
                    modifier = Modifier.padding(top = 16.dp),
                    upFocusRequester = if (hasDeviceList) null else tabsUpFocusRequester,
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvAccountDeviceSection(
    user: User,
    showDevices: Boolean,
    onToggleDevices: () -> Unit,
    hasDeviceList: Boolean,
    tabsUpFocusRequester: FocusRequester?,
) {
    val q = user.deviceQuota
    if (q == null) {
        Text(
            text = stringResource(R.string.tv_account_devices_no_payload),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        )
        return
    }

    val active = q.activeDevices
    val max = q.maxDevices
    if (active != null && max != null) {
        Text(
            text = stringResource(R.string.tv_account_devices_quota, active, max),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    } else {
        val missing =
            buildList {
                if (active == null) add("active_devices")
                if (max == null) add("max_devices")
            }.joinToString(", ")
        Text(
            text = stringResource(R.string.tv_account_devices_quota_missing, missing),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.95f),
        )
    }

    val currentResolved =
        resolveCurrentDeviceLabel(
            explicit = q.currentDevice,
            fromList = q.connectedDevices,
        )
    Text(
        text =
            if (currentResolved != null) {
                stringResource(R.string.tv_account_current_device, currentResolved)
            } else {
                stringResource(R.string.tv_account_current_device_unknown)
            },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
    )

    if (hasDeviceList) {
        TvPill(
            label =
                if (showDevices) {
                    stringResource(R.string.tv_account_hide_devices)
                } else {
                    stringResource(R.string.tv_account_view_devices)
                },
            onClick = onToggleDevices,
            upFocusRequester = tabsUpFocusRequester,
        )
    }

    if (showDevices && q.connectedDevices.isNotEmpty()) {
        Text(
            text = stringResource(R.string.tv_account_device_list_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (d in q.connectedDevices) {
                TvAccountDeviceListRow(device = d)
            }
        }
    }
}

@Composable
private fun resolveCurrentDeviceLabel(
    explicit: CurrentDeviceInfo?,
    fromList: List<ConnectedDeviceInfo>,
): String? {
    val fromExplicit =
        explicit?.let { info ->
            friendlyDeviceName(info.deviceName, info.deviceType)
        }
    if (fromExplicit != null) return fromExplicit
    val marked = fromList.firstOrNull { it.isCurrent }
    if (marked != null) {
        return friendlyDeviceName(marked.deviceName, marked.deviceType)
    }
    return null
}

@Composable
private fun friendlyDeviceName(name: String?, type: String?): String? {
    val n = name?.trim()?.takeIf { it.isNotEmpty() }
    if (n != null) return n
    val t = type?.trim()?.lowercase()?.replace(' ', '_') ?: return null
    return when (t) {
        "android_tv", "android-tv" -> stringResource(R.string.tv_account_device_fallback_android_tv)
        "smart_tv", "smart-tv" -> stringResource(R.string.tv_account_device_fallback_smart_tv)
        "tv",
        "television",
        "televisor",
        -> stringResource(R.string.tv_account_device_fallback_tv_room)
        else -> null
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvAccountDeviceListRow(device: ConnectedDeviceInfo) {
    val primary =
        friendlyDeviceName(device.deviceName, device.deviceType)
            ?: stringResource(R.string.tv_account_device_kind_unknown)
    val kind = deviceKindLabel(device.deviceType)
    TvCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = {},
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text =
                    if (device.isCurrent) {
                        "$primary — ${stringResource(R.string.tv_account_device_this)}"
                    } else {
                        primary
                    },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = kind,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun deviceKindLabel(raw: String?): String {
    val t = raw?.trim()?.lowercase()?.replace(' ', '_').orEmpty()
    return when {
        t.isEmpty() -> stringResource(R.string.tv_account_device_kind_unknown)
        "web" in t || t == "browser" || t == "desktop_web" ->
            stringResource(R.string.tv_account_device_kind_web)
        "mobile" in t ||
            "phone" in t ||
            t == "ios" ||
            t == "android" && "tv" !in t ->
            stringResource(R.string.tv_account_device_kind_mobile)
        "tv" in t ||
            t == "television" ||
            t == "televisor" ||
            t == "smart_tv" ||
            t == "android_tv" ->
            stringResource(R.string.tv_account_device_kind_tv)
        else -> stringResource(R.string.tv_account_device_kind_unknown)
    }
}
