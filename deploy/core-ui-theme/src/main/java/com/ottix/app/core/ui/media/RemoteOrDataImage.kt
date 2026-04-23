package com.ottix.app.core.ui.media

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Carga una imagen por URL http(s) con Coil, o decodifica `data:image/...;base64,...`.
 * [url] no debe estar en blanco (el llamador lo comprueba).
 */
@Composable
fun RemoteOrDataImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDecodeSidePx: Int,
) {
    val isDataUri = url.startsWith("data:image", ignoreCase = true)
    val dataBitmap by produceState<ImageBitmap?>(null, url, maxDecodeSidePx) {
        value = if (url.startsWith("data:image", ignoreCase = true)) {
            withContext(Dispatchers.Default) {
                decodeDataUriToImageBitmap(url, maxDecodeSidePx)
            }
        } else {
            null
        }
    }

    when {
        isDataUri && dataBitmap != null -> {
            Image(
                bitmap = dataBitmap!!,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
            )
        }
        isDataUri -> {
            Box(modifier.fillMaxSize())
        }
        else -> {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
            )
        }
    }
}
