package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object PhotoEncoder {
    private const val MAX_DIMENSION = 440
    private const val JPEG_QUALITY = 62
    private const val MAX_ENCODED_LENGTH = 130_000

    suspend fun encodeUriToDataUrl(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@withContext null

            var sampleSize = 1
            while (srcW / (sampleSize * 2) >= MAX_DIMENSION && srcH / (sampleSize * 2) >= MAX_DIMENSION) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val longest = max(decoded.width, decoded.height)
            val scaled = if (longest > MAX_DIMENSION) {
                val scale = MAX_DIMENSION.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            var quality = JPEG_QUALITY
            var encoded = ""
            while (quality >= 30) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                encoded = "data:image/jpeg;base64,$b64"
                if (encoded.length <= MAX_ENCODED_LENGTH) break
                quality -= 10
            }

            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()

            if (encoded.length <= MAX_ENCODED_LENGTH) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDataUrl(dataUrl: String): Bitmap? {
        return try {
            val commaIdx = dataUrl.indexOf(',')
            val raw = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun ListingPhotoImage(
    photoRef: String?,
    category: ListingCategory,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val trimmed = photoRef?.trim().orEmpty()
    if (trimmed.startsWith("data:image/")) {
        val imageBitmap = remember(trimmed) {
            PhotoEncoder.decodeDataUrl(trimmed)?.asImageBitmap()
        }
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
            return
        }
    } else if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        AsyncImage(
            model = trimmed,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
        return
    }

    // Attractive category-themed visual placeholder when no photo is uploaded
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(MintSurface, MintContainer))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = contentDescription,
                tint = ForestGreen,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = category.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                color = ForestGreen
            )
        }
    }
}
