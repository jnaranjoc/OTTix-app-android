package com.ottix.app.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ottix.app.core.ui.media.decodeDataUriToImageBitmap
import com.ottix.app.core.ui.theme.gradientColorsForKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ChannelPoster(
    channelName: String,
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val density = LocalDensity.current
    val maxSidePx = with(density) { 420.dp.roundToPx() }.coerceIn(256, 1200)
    val isDataUri = !imageUrl.isNullOrBlank() && imageUrl.startsWith("data:image", ignoreCase = true)
    val dataBitmap by produceState<ImageBitmap?>(null, imageUrl, maxSidePx) {
        val url = imageUrl
        value = if (!url.isNullOrBlank() && url.startsWith("data:image", ignoreCase = true)) {
            withContext(Dispatchers.Default) {
                decodeDataUriToImageBitmap(url, maxSidePx)
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier.clip(shape),
    ) {
        when {
            imageUrl.isNullOrBlank() -> PosterPlaceholder(channelName)
            isDataUri && dataBitmap != null -> {
                Image(
                    bitmap = dataBitmap!!,
                    contentDescription = channelName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                            ),
                        ),
                )
            }
            isDataUri -> PosterPlaceholder(channelName)
            else -> {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = channelName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                            ),
                        ),
                )
            }
        }
    }
}

@Composable
private fun PosterPlaceholder(channelName: String) {
    val stops = gradientColorsForKey(channelName.ifBlank { "default" })
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        stops[0].copy(alpha = 0.95f),
                        stops[1].copy(alpha = 0.75f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        Color.Black.copy(alpha = 0.65f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = channelName.take(2).uppercase(),
            color = Color.White.copy(alpha = 0.92f),
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            letterSpacing = 1.sp,
        )
    }
}
