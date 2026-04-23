package com.ottix.tv.screens.devicemgmt

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.app.domain.model.DeviceManagementSession
import com.ottix.tv.R
import com.ottix.tv.components.TvPill
import com.ottix.tv.components.rememberTvFocusSurfaceState
import com.ottix.tv.components.tvFocusShadowScale
import kotlinx.coroutines.delay

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvDeviceMgmtRequestScreen(
    vm: TvDeviceManagementViewModel,
    onNavigateToVerify: () -> Unit,
    onExitToLogin: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(ui.feedback) {
        if (!ui.feedback.isNullOrBlank()) {
            delay(2200)
            vm.clearFeedback()
        }
    }
    LaunchedEffect(Unit) {
        firstFocus.requestFocus()
    }
    DmScaffold(
        title = stringResource(R.string.tv_dm_request_title),
        isLoading = ui.isLoading,
        error = ui.error,
        feedback = ui.feedback,
        onDismissError = vm::dismissError,
        onBack = onExitToLogin,
    ) {
        OutlinedTextField(
            value = ui.identifier,
            onValueChange = vm::setIdentifier,
            label = { androidx.compose.material3.Text(stringResource(R.string.tv_login_user)) },
            singleLine = true,
            enabled = !ui.isLoading,
            textStyle = MaterialTheme.typography.bodySmall,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .focusRequester(firstFocus),
            colors = TextFieldDefaults.colors(),
        )
        Spacer(Modifier.height(12.dp))
        DmPrimaryButton(
            label = stringResource(R.string.tv_dm_send_code),
            onClick = { vm.requestCode(onNavigateToVerify) },
            enabled = !ui.isLoading && ui.identifier.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvDeviceMgmtVerifyScreen(
    vm: TvDeviceManagementViewModel,
    onNavigateToSessions: () -> Unit,
    onBack: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val codeFocus = remember { FocusRequester() }
    LaunchedEffect(ui.feedback) {
        if (!ui.feedback.isNullOrBlank()) {
            delay(2200)
            vm.clearFeedback()
        }
    }
    LaunchedEffect(Unit) {
        codeFocus.requestFocus()
    }
    DmScaffold(
        title = stringResource(R.string.tv_dm_verify_title),
        isLoading = ui.isLoading,
        error = ui.error,
        feedback = ui.feedback,
        onDismissError = vm::dismissError,
        onBack = onBack,
    ) {
        OutlinedTextField(
            value = ui.code,
            onValueChange = vm::setCode,
            label = { androidx.compose.material3.Text(stringResource(R.string.tv_dm_code_label)) },
            singleLine = true,
            enabled = !ui.isLoading,
            textStyle = MaterialTheme.typography.bodySmall,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .focusRequester(codeFocus),
            colors = TextFieldDefaults.colors(),
        )
        Spacer(Modifier.height(12.dp))
        DmPrimaryButton(
            label = stringResource(R.string.tv_dm_verify_button),
            onClick = { vm.verifyCode(onNavigateToSessions) },
            enabled = !ui.isLoading && ui.code.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvDeviceMgmtSessionsScreen(
    vm: TvDeviceManagementViewModel,
    onExitToLogin: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.loadSessions()
    }
    LaunchedEffect(ui.feedback) {
        if (!ui.feedback.isNullOrBlank()) {
            delay(2200)
            vm.clearFeedback()
        }
    }
    if (ui.showRevokeAllConfirm) {
        DmConfirmOverlay(
            title = stringResource(R.string.tv_dm_confirm_others_title),
            body = stringResource(R.string.tv_dm_confirm_others_body),
            onConfirm = { vm.revokeOtherSessions() },
            onDismiss = { vm.setRevokeAllConfirm(false) },
        )
        return
    }
    DmScaffold(
        title = stringResource(R.string.tv_dm_sessions_title),
        isLoading = ui.isLoading && ui.sessions.isEmpty(),
        error = ui.error,
        feedback = ui.feedback,
        onDismissError = vm::dismissError,
        onBack = null,
    ) {
        val activeStr = ui.quota?.activeDevices?.toString() ?: "—"
        val maxStr = ui.quota?.maxDevices?.toString() ?: "—"
        Text(
            text = stringResource(R.string.tv_dm_quota, activeStr, maxStr),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (!ui.isLoading && ui.sessions.isEmpty() && ui.error == null) {
            Text(
                text = stringResource(R.string.tv_dm_sessions_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(ui.sessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        onRevoke = { vm.revokeSession(session.id) },
                        enabled = !ui.isLoading,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        DmSecondaryButton(
            label = stringResource(R.string.tv_dm_close_others),
            onClick = { vm.setRevokeAllConfirm(true) },
            enabled = !ui.isLoading && ui.sessions.size > 1,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        DmPrimaryButton(
            label = stringResource(R.string.tv_dm_back_login),
            onClick = onExitToLogin,
            enabled = !ui.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DmConfirmOverlay(
    title: String,
    body: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(
            modifier =
                Modifier
                    .widthIn(max = 520.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.98f))
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f), shape)
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DmSecondaryButton(label = stringResource(R.string.tv_dm_confirm_no), onClick = onDismiss, enabled = true, modifier = Modifier.weight(1f))
                DmPrimaryButton(label = stringResource(R.string.tv_dm_confirm_yes), onClick = onConfirm, enabled = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SessionCard(
    session: DeviceManagementSession,
    onRevoke: () -> Unit,
    enabled: Boolean,
) {
    val shape = RoundedCornerShape(12.dp)
    val title = session.deviceName?.ifBlank { null } ?: stringResource(R.string.tv_dm_session_unnamed)
    val typeLine =
        listOfNotNull(
            session.deviceType?.takeIf { it.isNotBlank() },
            session.platform?.takeIf { it.isNotBlank() },
        ).joinToString(" + ")
            .ifBlank { null }
    val osLine =
        listOfNotNull(
            session.osName?.takeIf { it.isNotBlank() },
            session.osVersion?.takeIf { it.isNotBlank() },
        ).joinToString(" ")
            .ifBlank { null }
    val browserLine =
        listOfNotNull(
            session.browserName?.takeIf { it.isNotBlank() },
            session.browserVersion?.takeIf { it.isNotBlank() },
        ).joinToString(" ")
            .ifBlank { null }
    val loc =
        listOfNotNull(
            session.locationCity?.takeIf { it.isNotBlank() },
            session.locationCountry?.takeIf { it.isNotBlank() },
        ).joinToString(", ")
            .ifBlank { null }
    val last = session.lastActiveAt?.takeIf { it.isNotBlank() }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), shape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f), shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (session.isCurrentDevice) {
                Text(
                    text = stringResource(R.string.tv_dm_this_device),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        typeLine?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f))
        }
        osLine?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f))
        }
        browserLine?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f))
        }
        session.ipMasked?.takeIf { it.isNotBlank() }?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f))
        }
        loc?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f))
        }
        last?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.74f))
        }
        Spacer(Modifier.height(6.dp))
        DmSecondaryButton(
            label = stringResource(R.string.tv_dm_close_session),
            onClick = onRevoke,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DmScaffold(
    title: String,
    isLoading: Boolean,
    error: String?,
    feedback: String?,
    onDismissError: () -> Unit,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                ),
    ) {
        val formWidth = (maxWidth * 0.42f).coerceIn(420.dp, 560.dp)
        Column(
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .widthIn(max = formWidth)
                    .padding(24.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = title, style = MaterialTheme.typography.headlineSmall)
                onBack?.let { back ->
                    TvPill(label = stringResource(R.string.tv_dm_nav_back), onClick = back)
                }
            }
            feedback?.takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            error?.takeIf { it.isNotBlank() }?.let { err ->
                Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                TvPill(label = stringResource(R.string.tv_home_retry), onClick = onDismissError)
            }
            if (isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.primary)
                    Text(text = stringResource(R.string.tv_dm_loading), style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DmPrimaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val interaction = remember { MutableInteractionSource() }
    val focus = rememberTvFocusSurfaceState(primary = interaction, focusedScale = 1.04f, focusedShadow = 14.dp)
    val borderColor =
        if (focus.isFocused) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
    val bg =
        if (enabled) {
            Brush.horizontalGradient(listOf(Color(0xFF49B6F4), Color(0xFF4C5EF7)))
        } else {
            Brush.horizontalGradient(
                listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                ),
            )
        }
    Box(
        modifier =
            modifier
                .tvFocusShadowScale(
                    shape = shape,
                    scale = if (enabled) focus.scale else 1f,
                    shadowElevation = if (enabled) focus.shadowElevation else 1.dp,
                    spotColor = Color(0xFF4C5EF7).copy(alpha = 0.45f),
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                )
                .clip(shape)
                .border(width = 1.dp, color = borderColor, shape = shape)
                .background(bg, shape)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
                .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DmSecondaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val focus = rememberTvFocusSurfaceState(primary = interaction, focusedScale = 1.03f, focusedShadow = 10.dp)
    Box(
        modifier =
            modifier
                .tvFocusShadowScale(
                    shape = shape,
                    scale = focus.scale,
                    shadowElevation = focus.shadowElevation,
                    spotColor = Color(0xFF4C5EF7).copy(alpha = 0.24f),
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                )
                .clip(shape)
                .border(
                    1.dp,
                    if (focus.isFocused) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                    shape,
                )
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), shape)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.92f else 0.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
