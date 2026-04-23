package com.ottix.app.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.ottix.app.core.ui.media.decodeDataUriToImageBitmap
import androidx.compose.ui.tooling.preview.Preview
import com.ottix.app.core.ui.theme.OttixTheme
import androidx.annotation.DrawableRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

private val LogoCornerRadius = 10.dp

/** Contenedor del bitmap: cuadrado o franja horizontal (altura fija, ancho hasta [maxWidth]). */
private fun Modifier.tenantLogoFrame(size: Dp, maxWidth: Dp?): Modifier {
    val base = clip(RoundedCornerShape(LogoCornerRadius))
    return if (maxWidth == null) {
        base.size(size)
    } else {
        base
            .height(size)
            .defaultMinSize(minWidth = size * 0.72f)
            .widthIn(max = maxWidth)
    }
}

@Composable
fun OttTenantLogo(
    appName: String,
    logoUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 35.dp,
    /**
     * Si no es null, el logo puede usar hasta este ancho (logos horizontales); la altura sigue siendo [size].
     */
    maxWidth: Dp? = null,
    /**
     * Si es false, no se muestran iniciales derivadas del nombre (solo icono neutro si no hay imagen).
     * La imagen del logo puede seguir conteniendo texto en el propio recurso gráfico.
     */
    showTenantName: Boolean = true,
    /**
     * Recurso empaquetado (tenant fijo): se muestra si [logoUrl] está vacío, y como loading/error al cargar la URL remota.
     * null = comportamiento anterior (iniciales o icono neutro).
     */
    @DrawableRes bundledFallbackResId: Int? = null,
) {
    val density = LocalDensity.current
    val longestDp = max(size.value, (maxWidth ?: size).value).dp
    val maxSidePx = with(density) { (longestDp * 3f).roundToPx() }.coerceIn(128, 512)
    val isDataUri = !logoUrl.isNullOrBlank() && logoUrl.startsWith("data:image", ignoreCase = true)
    val dataBitmap by produceState<ImageBitmap?>(null, logoUrl, maxSidePx) {
        val url = logoUrl
        value = if (!url.isNullOrBlank() && url.startsWith("data:image", ignoreCase = true)) {
            withContext(Dispatchers.Default) {
                decodeDataUriToImageBitmap(url, maxSidePx)
            }
        } else {
            null
        }
    }

    val cd = if (showTenantName) appName else null
    val bundledId = bundledFallbackResId?.takeIf { it != 0 }

    @Composable
    fun fallbackOrInitials() {
        if (bundledId != null) {
            TenantBundledLogoImage(
                resId = bundledId,
                contentDescription = cd,
                modifier = modifier,
                size = size,
                maxWidth = maxWidth,
            )
        } else if (showTenantName) {
            LogoPlaceholderText(appName = appName, size = size, modifier = modifier)
        } else {
            LogoPlaceholderNeutral(size = size, modifier = modifier)
        }
    }

    when {
        logoUrl.isNullOrBlank() -> {
            fallbackOrInitials()
        }
        isDataUri -> {
            val bmp = dataBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = cd,
                    modifier = modifier.tenantLogoFrame(size, maxWidth),
                    contentScale = ContentScale.Fit,
                )
            } else {
                fallbackOrInitials()
            }
        }
        else -> {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = cd,
                modifier = modifier.tenantLogoFrame(size, maxWidth),
                contentScale = ContentScale.Fit,
                loading = {
                    if (bundledId != null) {
                        TenantBundledLogoImage(
                            resId = bundledId,
                            contentDescription = cd,
                            modifier = Modifier,
                            size = size,
                            maxWidth = maxWidth,
                        )
                    } else if (showTenantName) {
                        LogoPlaceholderText(appName = appName, size = size)
                    } else {
                        LogoPlaceholderNeutral(size = size)
                    }
                },
                error = {
                    if (bundledId != null) {
                        TenantBundledLogoImage(
                            resId = bundledId,
                            contentDescription = cd,
                            modifier = Modifier,
                            size = size,
                            maxWidth = maxWidth,
                        )
                    } else if (showTenantName) {
                        LogoPlaceholderText(appName = appName, size = size)
                    } else {
                        LogoPlaceholderNeutral(size = size)
                    }
                },
            )
        }
    }
}

@Composable
private fun TenantBundledLogoImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier,
    size: Dp,
    maxWidth: Dp?,
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        modifier = modifier.tenantLogoFrame(size, maxWidth),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun LogoPlaceholderText(appName: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(LogoCornerRadius))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = appName.take(2).uppercase(),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.35f).sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun LogoPlaceholderNeutral(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(LogoCornerRadius))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.LiveTv,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0B)
@Composable
private fun OttTenantLogoPreview() {
    OttixTheme {
        OttTenantLogo(appName = "Marca", logoUrl = null)
    }
}
