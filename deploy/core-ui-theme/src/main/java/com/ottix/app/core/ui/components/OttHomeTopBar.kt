package com.ottix.app.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import com.ottix.app.core.ui.theme.OttSpacing
import kotlin.math.min

/** Altura del logo; alineada con áreas táctiles ~48dp y jerarquía visual OTT. */
private fun homeTopBarLogoSize(showTenantName: Boolean, logoDisplayMode: String?): Dp {
    val m = logoDisplayMode?.trim()?.lowercase().orEmpty()
    return when (m) {
        "compact", "small" -> if (showTenantName) 40.dp else 54.dp
        "large", "hero", "wide", "tall" -> if (showTenantName) 54.dp else 76.dp
        else -> if (showTenantName) 48.dp else 66.dp
    }
}

/** Ancho máximo del slot del logo (marcas horizontales); tope para no desbalancear la barra. */
private fun homeTopBarLogoMaxWidth(logoHeight: Dp, showTenantName: Boolean): Dp =
    if (showTenantName) {
        min(logoHeight.value * 1.42f, 120f).dp
    } else {
        min(logoHeight.value * 2.9f, 228f).dp
    }

@Composable
fun OttHomeTopBar(
    tenantName: String,
    logoUrl: String?,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Opcional del API (`logoDisplayMode` / `logo_display_mode`): ajusta el tamaño en pantalla (sigue siendo la app quien pinta en dp).
     * Valores reconocidos (minúsculas): `compact` / `small`, `large` / `hero` / `wide` / `tall`; null u otro = intermedio.
     * Solo logo (sin nombre) usa un poco más de altura que logo+nombre.
     */
    logoDisplayMode: String? = null,
    /**
     * Si es false: no se muestra el texto del nombre, pero sí [logoUrl] cuando existe (logo sin wordmark).
         * Sin logo, se usa un icono neutro.
     */
    showTenantName: Boolean = true,
    /** Logo empaquetado si no hay URL o mientras carga / error al cargar remoto. */
    @DrawableRes bundledFallbackResId: Int? = null,
) {
    val logoSize = homeTopBarLogoSize(showTenantName, logoDisplayMode)
    val logoMaxW = homeTopBarLogoMaxWidth(logoSize, showTenantName)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = OttSpacing.lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OttSpacing.lg),
        ) {
            when {
                showTenantName -> {
                    OttTenantLogo(
                        appName = tenantName,
                        logoUrl = logoUrl,
                        showTenantName = true,
                        size = logoSize,
                        maxWidth = logoMaxW,
                        bundledFallbackResId = bundledFallbackResId,
                    )
                    Text(
                        text = tenantName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                !logoUrl.isNullOrBlank() -> {
                    OttTenantLogo(
                        appName = tenantName,
                        logoUrl = logoUrl,
                        showTenantName = false,
                        size = logoSize,
                        maxWidth = logoMaxW,
                        bundledFallbackResId = bundledFallbackResId,
                    )
                }
                else -> {
                    if (bundledFallbackResId != null && bundledFallbackResId != 0) {
                        OttTenantLogo(
                            appName = tenantName,
                            logoUrl = null,
                            showTenantName = false,
                            size = logoSize,
                            maxWidth = logoMaxW,
                            bundledFallbackResId = bundledFallbackResId,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.LiveTv,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(logoSize),
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
            IconButton(onClick = onSearchClick) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = "Buscar",
                    tint = Color.White.copy(alpha = 0.92f),
                )
            }
            IconButton(onClick = onProfileClick) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = "Perfil",
                    tint = Color.White.copy(alpha = 0.92f),
                )
            }
        }
    }
}
