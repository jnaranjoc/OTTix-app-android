package com.ottix.app.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ottix.app.core.ui.media.RemoteOrDataImage
import com.ottix.app.core.ui.theme.OttSpacing
import com.ottix.app.domain.model.HomePromo

/**
 * Alineado al backend: [HomePromo.linkType] `channel` → [onOpenChannel];
 * `external` → abre [HomePromo.externalUrl] en el navegador.
 */
@Composable
fun PromoSection(
    promos: List<HomePromo>,
    onOpenChannel: (channelId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (promos.isEmpty()) return

    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(OttSpacing.md),
    ) {
        Text(
            text = stringResource(R.string.home_promo_section_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = OttSpacing.xs),
        )
        promos.forEach { promo ->
            val lt = promo.linkType?.trim()?.lowercase().orEmpty()
            val cid = promo.channelId?.trim()?.takeIf { it.isNotEmpty() }
            val ext = promo.externalUrl?.trim()?.takeIf { it.isNotEmpty() }
            val clickable = when (lt) {
                "external" -> ext != null
                "channel" -> cid != null
                else -> cid != null || ext != null
            }

            val mod = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .then(
                    if (clickable) {
                        Modifier.clickable {
                            when (lt) {
                                "external" -> ext?.let(uriHandler::openUri)
                                "channel" -> cid?.let(onOpenChannel)
                                else -> {
                                    when {
                                        cid != null -> onOpenChannel(cid)
                                        ext != null -> uriHandler.openUri(ext)
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                )

            Column(modifier = mod) {
                val img = promo.imageUrl?.takeIf { it.isNotBlank() }
                if (!img.isNullOrBlank()) {
                    RemoteOrDataImage(
                        url = img,
                        contentDescription = promo.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentScale = ContentScale.Crop,
                        maxDecodeSidePx = 720,
                    )
                } else {
                    Text(
                        text = promo.title.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(OttSpacing.lg),
                    )
                }
            }
        }
    }
}
