@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.ottix.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import com.ottix.app.core.ui.theme.R as CoreUiR
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ottix.app.core.ui.components.GradientOverlayBottomScrim
import com.ottix.app.core.ui.components.GradientOverlayFullVertical
import com.ottix.app.core.ui.components.GradientOverlayTopBar
import com.ottix.app.core.ui.components.LiveBadge
import com.ottix.app.core.ui.components.OttHomeTopBar
import com.ottix.app.core.ui.media.RemoteOrDataImage
import com.ottix.app.core.ui.theme.OttSpacing
import com.ottix.app.domain.model.HomeBanner
import com.ottix.app.domain.model.Tenant

@Composable
fun BannerSection(
    tenant: Tenant,
    banners: List<HomeBanner>,
    onOpenChannel: (channelId: String) -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val decodePx = with(density) { 1080.dp.roundToPx() }.coerceIn(720, 2160)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val heroHeight = maxOf(
            minOf(maxWidth * 9f / 16f, 400.dp),
            260.dp,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight),
        ) {
            when {
                banners.isEmpty() -> {
                    BannerEmptySlide(tenant = tenant, modifier = Modifier.fillMaxSize())
                    HeroGradientStack(modifier = Modifier.fillMaxSize())
                }
                banners.size == 1 -> {
                    BannerHeroMedia(
                        tenant = tenant,
                        banner = banners[0],
                        decodePx = decodePx,
                        modifier = Modifier.fillMaxSize(),
                    )
                    HeroGradientStack(modifier = Modifier.fillMaxSize())
                    BannerHeroFooter(
                        tenant = tenant,
                        banner = banners[0],
                        onOpenChannel = onOpenChannel,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(),
                    )
                }
                else -> {
                    val pagerState = rememberPagerState(pageCount = { banners.size })
                    Box(Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            BannerHeroMedia(
                                tenant = tenant,
                                banner = banners[page],
                                decodePx = decodePx,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        HeroGradientStack(modifier = Modifier.fillMaxSize())
                        BannerHeroFooter(
                            tenant = tenant,
                            banner = banners[pagerState.currentPage],
                            onOpenChannel = onOpenChannel,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 132.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            repeat(banners.size) { i ->
                                val active = pagerState.currentPage == i
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(if (active) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) Color.White
                                            else Color.White.copy(alpha = 0.4f),
                                        ),
                                )
                            }
                        }
                    }
                }
            }
            OttHomeTopBar(
                tenantName = tenant.appName,
                logoUrl = tenant.logoUrl,
                onSearchClick = onSearchClick,
                onProfileClick = onProfileClick,
                logoDisplayMode = tenant.logoDisplayMode,
                showTenantName = tenant.showSidebarAppName,
                bundledFallbackResId = CoreUiR.drawable.ic_tenant_veloox_bundled_logo,
            )
        }
    }
}

@Composable
private fun HeroGradientStack(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        GradientOverlayFullVertical(Modifier.fillMaxSize())
        GradientOverlayTopBar(topAlpha = 0.75f)
        GradientOverlayBottomScrim(heightFraction = 0.55f, bottomAlpha = 0.9f)
    }
}

@Composable
private fun BannerEmptySlide(
    tenant: Tenant,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        when {
            !tenant.logoUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = tenant.logoUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    Color(0xFF0B0B0B),
                                ),
                            ),
                        ),
                )
            }
        }
        if (tenant.showSidebarAppName) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = OttSpacing.lg)
                    .padding(bottom = OttSpacing.lg),
            ) {
                Text(
                    text = tenant.appName,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Solo imagen / fondo del hero (queda debajo de los gradientes). */
@Composable
private fun BannerHeroMedia(
    tenant: Tenant,
    banner: HomeBanner,
    decodePx: Int,
    modifier: Modifier = Modifier,
) {
    val imageUrl = banner.imageUrl?.takeIf { it.isNotBlank() }
    Box(modifier = modifier) {
        when {
            !imageUrl.isNullOrBlank() -> {
                RemoteOrDataImage(
                    url = imageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    maxDecodeSidePx = decodePx,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                )
            }
            !tenant.logoUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = tenant.logoUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    Color(0xFF0B0B0B),
                                ),
                            ),
                        ),
                )
            }
        }
    }
}

/** Título + CTA encima del gradiente (no queda tapado por el scrim inferior). */
@Composable
private fun BannerHeroFooter(
    tenant: Tenant,
    banner: HomeBanner,
    onOpenChannel: (channelId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val rawTitle = when {
        banner.title.isNotBlank() -> banner.title
        tenant.showSidebarAppName -> tenant.appName
        else -> ""
    }
    val rawSubtitle = banner.subtitle.takeIf { it.isNotBlank() }.orEmpty()
    val title = if (tenant.showSidebarAppName) rawTitle else stripTenantBranding(rawTitle, tenant.appName)
    val subtitle = if (tenant.showSidebarAppName) rawSubtitle else stripTenantBranding(rawSubtitle, tenant.appName)
    val buttonTextRaw = banner.buttonText.takeIf { it.isNotBlank() } ?: "Ver ahora"
    val buttonText = run {
        val r = if (tenant.showSidebarAppName) buttonTextRaw else stripTenantBranding(buttonTextRaw, tenant.appName)
        r.ifBlank { "Ver ahora" }
    }
    val channelId = banner.channelId?.trim()?.takeIf { it.isNotEmpty() }
    val externalUrl = banner.externalUrl?.trim()?.takeIf { it.isNotEmpty() }
    val typ = banner.type?.trim()?.lowercase().orEmpty()

    val showCta = when (typ) {
        "external" -> externalUrl != null
        "channel" -> channelId != null
        else -> channelId != null || externalUrl != null
    }

    val showLiveBadge =
        subtitle.contains("VIVO", ignoreCase = true) ||
            typ == "channel" ||
            (banner.type?.equals("live", ignoreCase = true) == true)

    val onCtaClick: () -> Unit = {
        when {
            typ == "external" && externalUrl != null -> uriHandler.openUri(externalUrl)
            typ == "channel" && channelId != null -> onOpenChannel(channelId)
            typ.isEmpty() -> {
                when {
                    channelId != null -> onOpenChannel(channelId)
                    externalUrl != null -> uriHandler.openUri(externalUrl)
                    else -> Unit
                }
            }
            else -> {
                if (channelId != null) onOpenChannel(channelId)
                else externalUrl?.let(uriHandler::openUri)
            }
        }
    }

    Column(
        modifier = modifier
            .padding(horizontal = OttSpacing.lg)
            .padding(bottom = OttSpacing.lg),
    ) {
        if (showLiveBadge) {
            LiveBadge()
            Spacer(Modifier.height(OttSpacing.sm))
        }
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(OttSpacing.sm))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showCta) {
            Spacer(Modifier.height(OttSpacing.md))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(12.dp), spotColor = Color.Black.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCtaClick),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                contentColor = Color(0xFF0D1117),
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0D1117),
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 20.dp),
                )
            }
        }
    }
}

/**
 * Elimina el nombre de app/tenant del copy del CMS (p. ej. "Bienvenido a Veloox Plus") cuando
 * [Tenant.showSidebarAppName] es false.
 */
private fun stripTenantBranding(text: String, appName: String): String {
    if (text.isBlank() || appName.isBlank()) return text
    val needles = listOfNotNull(
        "$appName Plus",
        "$appName+",
        appName,
    ).distinctBy { it.lowercase() }.sortedByDescending { it.length }
    var t = text
    for (n in needles) {
        t = t.replace(n, "", ignoreCase = true)
    }
    return t.replace(Regex("\\s{2,}"), " ").trim()
}
