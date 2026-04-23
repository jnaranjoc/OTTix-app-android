package com.ottix.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ottix.app.core.ui.theme.OttSpacing
import com.ottix.app.core.ui.theme.OttixTheme

@Composable
fun HeroPlayer(
    title: String,
    subtitle: String?,
    imageUrl: String?,
    brandName: String,
    brandLogoUrl: String?,
    modifier: Modifier = Modifier,
    heroHeight: Dp = 320.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight),
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                Color.Black.copy(0.92f),
                            ),
                        ),
                    ),
            )
        }
        GradientOverlayTopBar()
        GradientOverlayBottomScrim()
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(OttSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(OttSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(OttSpacing.md),
            ) {
                if (!brandLogoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = brandLogoUrl,
                        contentDescription = brandName,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = brandName.take(2).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    text = brandName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.95f),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = OttSpacing.lg, vertical = OttSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(OttSpacing.sm),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0B)
@Composable
private fun HeroPlayerPreview() {
    OttixTheme {
        HeroPlayer(
            title = "Tu próximo favorito",
            subtitle = "TV en vivo y más",
            imageUrl = null,
            brandName = "VelooxPlus",
            brandLogoUrl = null,
        )
    }
}
