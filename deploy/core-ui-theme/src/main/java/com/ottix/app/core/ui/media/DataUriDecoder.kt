package com.ottix.app.core.ui.media

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.max

internal fun decodeDataUriToImageBitmap(dataUri: String, maxSidePx: Int): ImageBitmap? {
    val comma = dataUri.indexOf(',')
    if (comma < 0) return null
    val header = dataUri.substring(0, comma)
    if (!header.contains("base64", ignoreCase = true)) return null
    val base64Part = dataUri.substring(comma + 1)
    return try {
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        val req = max(maxSidePx, 1)
        opts.inSampleSize = calculateInSampleSize(opts, req, req)
        opts.inJustDecodeBounds = false
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    } catch (_: IllegalArgumentException) {
        null
    }
}

internal fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}
