package com.ottix.tv.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ottix.app.core.network.DataUriCoilModel
import com.ottix.tv.R
import com.ottix.tv.components.TvCard
import com.ottix.tv.components.TvPill
import com.ottix.tv.components.rememberTvFocusSurfaceState
import com.ottix.tv.components.tvFocusShadowScale
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvLoginScreen(
    vm: TvLoginViewModel,
    tenantName: String?,
    logoUrl: String?,
    onLoginSuccess: () -> Unit,
    onNavigateToDeviceManagement: (emailOrUserHint: String) -> Unit,
) {
    val ctx = LocalContext.current
    val coilLogoData = remember(logoUrl) { DataUriCoilModel.toCoilData(logoUrl) }
    val state by vm.state.collectAsStateWithLifecycle()
    val prefs by vm.rememberPrefs.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var showResetHelp by remember { mutableStateOf(false) }
    var hydrated by remember { mutableStateOf(false) }
    val emailFocusRequester = remember { FocusRequester() }
    val manageDevicesFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state) {
        when (state) {
            TvLoginUiState.Idle -> emailFocusRequester.requestFocus()
            is TvLoginUiState.DeviceLimitReached -> manageDevicesFocusRequester.requestFocus()
            else -> Unit
        }
    }
    LaunchedEffect(state) {
        if (state is TvLoginUiState.Success) onLoginSuccess()
    }
    LaunchedEffect(prefs) {
        if (!hydrated) {
            rememberMe = prefs.rememberMe
            if (prefs.email.isNotBlank()) email = prefs.email
            hydrated = true
        }
    }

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
        val topBand = (maxHeight * TOP_OFFSET_FRACTION).coerceIn(TOP_OFFSET_MIN, TOP_OFFSET_MAX)
        val formWidth = (maxWidth * FORM_WIDTH_FRACTION).coerceIn(FORM_MIN_WIDTH, FORM_MAX_WIDTH)
        val maxContentHeight = (maxHeight * 0.78f).coerceAtLeast(420.dp)

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .imePadding(),
        ) {
            Column(
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .padding(top = topBand * 0.25f)
                        .width(formWidth)
                        .heightIn(max = maxContentHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val logoMaxW =
                    (formWidth * LOGO_WIDTH_OF_FORM)
                        .coerceIn(LOGO_MIN_W, LOGO_MAX_W)
                val logoMaxH =
                    (logoMaxW * LOGO_ASPECT_H_PER_W).coerceIn(30.dp, 54.dp)

                if (coilLogoData != null) {
                    AsyncImage(
                        model =
                            ImageRequest.Builder(ctx)
                                .data(coilLogoData)
                                .crossfade(true)
                                .build(),
                        contentDescription = tenantName,
                        modifier =
                            Modifier
                                .widthIn(max = logoMaxW)
                                .heightIn(max = logoMaxH),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Text(
                        text =
                            tenantName?.ifBlank { stringResource(R.string.tv_login_tenant_fallback) }
                                ?: stringResource(R.string.tv_login_tenant_fallback),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                when (state) {
                    TvLoginUiState.DeviceLimitReached -> {
                        Text(
                            text = stringResource(R.string.tv_device_limit_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                        )
                        PremiumPrimaryButton(
                            label = stringResource(R.string.tv_device_limit_manage),
                            onClick = { onNavigateToDeviceManagement(email.trim()) },
                            enabled = true,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .focusRequester(manageDevicesFocusRequester),
                        )
                        CompactOptionChip(
                            label = stringResource(R.string.tv_device_limit_back),
                            onClick = vm::dismissDeviceLimit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.tv_login_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.74f),
                            modifier = Modifier.padding(bottom = 2.dp),
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = {
                                androidx.compose.material3.Text(
                                    stringResource(R.string.tv_login_user),
                                )
                            },
                            singleLine = true,
                            enabled = state !is TvLoginUiState.Loading,
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .focusRequester(emailFocusRequester),
                            colors = TextFieldDefaults.colors(),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = {
                                androidx.compose.material3.Text(
                                    stringResource(R.string.tv_login_password),
                                )
                            },
                            singleLine = true,
                            visualTransformation =
                                if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                            enabled = state !is TvLoginUiState.Loading,
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                            colors = TextFieldDefaults.colors(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CompactOptionChip(
                                label = if (rememberMe) "Recordar: sí" else "Recordar: no",
                                onClick = { rememberMe = !rememberMe },
                                modifier = Modifier.weight(1f),
                            )
                            CompactOptionChip(
                                label =
                                    if (passwordVisible) {
                                        stringResource(R.string.tv_login_hide_password)
                                    } else {
                                        "Mostrar"
                                    },
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        PremiumPrimaryButton(
                            label = "Entrar ->",
                            onClick = {
                                vm.login(
                                    email = email,
                                    password = password,
                                    rememberMe = rememberMe,
                                )
                            },
                            enabled =
                                state !is TvLoginUiState.Loading &&
                                    email.isNotBlank() &&
                                    password.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        CompactOptionChip(
                            label = stringResource(R.string.tv_login_forgot_password),
                            onClick = { showResetHelp = !showResetHelp },
                            modifier = Modifier.fillMaxWidth(),
                            subtle = true,
                        )
                        if (showResetHelp) {
                            Text(
                                text = stringResource(R.string.tv_login_reset_url),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        when (val s = state) {
                            TvLoginUiState.Idle -> Unit
                            TvLoginUiState.Loading -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.tv_login_validating),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            is TvLoginUiState.Error -> {
                                Text(
                                    text = s.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                TvPill(
                                    label = stringResource(R.string.tv_home_retry),
                                    onClick = vm::retry,
                                )
                            }

                            TvLoginUiState.Success -> {
                                Text(
                                    text = stringResource(R.string.tv_login_success),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }

                            TvLoginUiState.DeviceLimitReached -> Unit
                        }
                    }
                }
            }
        }
    }
}

private const val FORM_WIDTH_FRACTION = 0.42f
private val FORM_MIN_WIDTH = 420.dp
private val FORM_MAX_WIDTH = 560.dp

private const val LOGO_WIDTH_OF_FORM = 0.92f
private val LOGO_MIN_W = 72.dp
private val LOGO_MAX_W = 180.dp
private const val LOGO_ASPECT_H_PER_W = 0.42f

private const val TOP_OFFSET_FRACTION = 0.16f
private val TOP_OFFSET_MIN = 64.dp
private val TOP_OFFSET_MAX = 150.dp

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PremiumPrimaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val interaction = remember { MutableInteractionSource() }
    val focus = rememberTvFocusSurfaceState(primary = interaction, focusedScale = 1.04f, focusedShadow = 14.dp)
    val borderColor =
        if (focus.isFocused) {
            Color.White.copy(alpha = 0.9f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
        }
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
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                )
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
private fun CompactOptionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtle: Boolean = false,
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
                .background(
                    if (subtle) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.38f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                    },
                    shape,
                )
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (subtle) 0.82f else 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
