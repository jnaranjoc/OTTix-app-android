package com.ottix.tv.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.util.Log
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.SubcomposeAsyncImage
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.ottix.app.core.network.DataUriCoilModel
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.tv.BuildConfig
import com.ottix.tv.R

private const val CompactNameLength = 22

/**
 * Marca del tenant a la izquierda del shell (logo remoto o nombre / iniciales).
 * No recibe foco para no interferir con las tabs ni con DPAD ↑ desde el contenido.
 *
 * Si hay [TenantBrandingPersisted.logoUrl] pero Coil falla o tarda, se muestra el fallback (nombre/iniciales)
 * para no dejar un hueco vacío.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvShellBrandMark(
    branding: TenantBrandingPersisted?,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val appName =
        branding?.appName?.trim()?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.app_name)
    val logoUrl = branding?.logoUrl?.trim()?.takeIf { it.isNotBlank() }
    val coilLogoData = remember(logoUrl) { DataUriCoilModel.toCoilData(logoUrl) }
    if (BuildConfig.DEBUG) {
        LaunchedEffect(logoUrl, appName, coilLogoData) {
            val desc =
                when {
                    logoUrl.isNullOrBlank() -> "(vacío → fallback texto)"
                    logoUrl.startsWith("data:", ignoreCase = true) ->
                        "data:… (${logoUrl.length} chars) → ${if (coilLogoData is ByteArray) "bytes=${coilLogoData.size}" else "fallo decode"}"
                    else -> logoUrl.take(120)
                }
            Log.d("OttixTvLogo", "shell marca: $desc appName=$appName")
        }
    }
    val cd = stringResource(R.string.tv_tenant_brand_cd, appName)
    val labelText =
        remember(appName) {
            if (appName.length > CompactNameLength) tenantInitials(appName) else appName
        }

    val logoModifier =
        Modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 52.dp)
            .heightIn(max = 64.dp)
            .widthIn(max = 240.dp)

    Box(
        modifier = modifier.focusable(false),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (coilLogoData != null) {
            SubcomposeAsyncImage(
                model =
                    ImageRequest.Builder(ctx)
                        .data(coilLogoData)
                        .crossfade(true)
                        .allowHardware(false)
                        .apply {
                            if (logoUrl?.startsWith("http", ignoreCase = true) == true) {
                                addHeader(
                                    "User-Agent",
                                    "OTTix-TV/${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})",
                                )
                            }
                        }
                        .listener(
                            object : ImageRequest.Listener {
                                override fun onSuccess(
                                    request: ImageRequest,
                                    result: SuccessResult,
                                ) {
                                    if (BuildConfig.DEBUG) {
                                        Log.d(
                                            "OttixTvLogo",
                                            "Coil OK url=${request.data}",
                                        )
                                    }
                                }

                                override fun onError(
                                    request: ImageRequest,
                                    result: ErrorResult,
                                ) {
                                    Log.e(
                                        "OttixTvLogo",
                                        "Coil error url=${request.data} cause=${result.throwable.message}",
                                        result.throwable,
                                    )
                                }
                            },
                        )
                        .build(),
                contentDescription = cd,
                modifier = logoModifier,
                contentScale = ContentScale.Fit,
                loading = {
                    BrandFallbackChip(labelText = labelText, desc = cd)
                },
                error = {
                    BrandFallbackChip(labelText = labelText, desc = cd)
                },
            )
        } else {
            BrandFallbackChip(labelText = labelText, desc = cd)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun BrandFallbackChip(
    labelText: String,
    desc: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 56.dp, minHeight = 52.dp)
                .heightIn(min = 52.dp, max = 64.dp)
                .widthIn(min = 56.dp, max = 240.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = labelText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun tenantInitials(name: String): String {
    val t = name.trim()
    if (t.isEmpty()) return "?"
    val parts = t.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 ->
            "${parts[0].first()}${parts[1].first()}".uppercase()
        t.length >= 2 -> t.take(2).uppercase()
        else -> t.first().uppercaseChar().toString()
    }
}
