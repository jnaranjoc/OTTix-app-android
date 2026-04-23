package com.ottix.tv.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.ottix.app.core.network.DataUriCoilModel
import com.ottix.app.domain.model.Channel
import com.ottix.tv.R
import com.ottix.tv.ui.TvLayout
import com.ottix.tv.ui.theme.LocalTenantTheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvHero(
    title: String,
    subtitle: String?,
    imageUrl: String?,
    primaryChannel: Channel?,
    onWatchLive: (Channel) -> Unit,
    modifier: Modifier = Modifier,
    watchFocusRequester: FocusRequester? = null,
    firstRowBelowFocusRequester: FocusRequester? = null,
    /** Pestaña superior (p. ej. Inicio) para DPAD ↑ desde el CTA. */
    tabsUpFocusRequester: FocusRequester? = null,
    /** Logo del tenant (URL absoluta desde bootstrap). */
    tenantLogoUrl: String? = null,
) {
    val ctx = LocalContext.current
    val brand = LocalTenantTheme.current
    val coilHeroImage = remember(imageUrl) { DataUriCoilModel.toCoilData(imageUrl) }
    val coilTenantLogo = remember(tenantLogoUrl) { DataUriCoilModel.toCoilData(tenantLogoUrl) }
    val heroImageRequest =
        remember(ctx, coilHeroImage) {
            ImageRequest.Builder(ctx)
                .data(coilHeroImage)
                .crossfade(true)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    val tenantLogoRequest =
        remember(ctx, coilTenantLogo) {
            ImageRequest.Builder(ctx)
                .data(coilTenantLogo)
                .crossfade(true)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    val heroShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TvLayout.HeroHeight)
            .clip(heroShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)),
    ) {
        if (coilHeroImage != null) {
            AsyncImage(
                model = heroImageRequest,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                brand.primaryColor.copy(alpha = 0.5f),
                                brand.accentColor.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.surface,
                            ),
                        ),
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.22f),
                            Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.55f),
                            Color.Transparent,
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFF8FAFC),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFF1F5F9),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (primaryChannel != null) {
                TvPill(
                    label = stringResource(R.string.tv_hero_watch),
                    onClick = { onWatchLive(primaryChannel) },
                    focusRequester = watchFocusRequester,
                    downFocusRequester = firstRowBelowFocusRequester,
                    upFocusRequester = tabsUpFocusRequester,
                    heroCta = true,
                )
            }
        }
        if (coilTenantLogo != null) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.38f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                AsyncImage(
                    model = tenantLogoRequest,
                    contentDescription = title,
                    modifier =
                        Modifier
                            .widthIn(max = 176.dp)
                            .heightIn(max = 46.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}
