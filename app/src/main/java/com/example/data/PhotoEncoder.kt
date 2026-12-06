package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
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

private fun categoryVisualColors(category: ListingCategory): Triple<Color, Color, Color> {
    return when (category) {
        ListingCategory.MOBILES_ELECTRONICS -> Triple(Color(0xFFE3F4EA), Color(0xFFBFE7D0), Color(0xFF0F5E34))
        ListingCategory.LAPTOPS_COMPUTERS -> Triple(Color(0xFFE6F0F5), Color(0xFFC5DDE9), Color(0xFF1A4B66))
        ListingCategory.FURNITURE -> Triple(Color(0xFFF6EFE6), Color(0xFFE7D6BF), Color(0xFF6B4721))
        ListingCategory.HOME_APPLIANCES -> Triple(Color(0xFFE7F3F1), Color(0xFFC3E4DE), Color(0xFF0E6256))
        ListingCategory.CLOTHES_SHOES -> Triple(Color(0xFFF6ECEF), Color(0xFFE9CCD5), Color(0xFF7D2E48))
        ListingCategory.BOOKS_EDUCATION -> Triple(Color(0xFFEAF3E6), Color(0xFFCBE3C2), Color(0xFF286320))
        ListingCategory.TOYS_BABY -> Triple(Color(0xFFFFF4E3), Color(0xFFFBE0B5), Color(0xFF9C5407))
        ListingCategory.BICYCLES_SPORTS -> Triple(Color(0xFFE3F5EC), Color(0xFFB9E7D1), Color(0xFF116237))
        ListingCategory.KITCHEN_ITEMS -> Triple(Color(0xFFF9EFE8), Color(0xFFF0D4C1), Color(0xFF8C4118))
        ListingCategory.TOOLS_HARDWARE -> Triple(Color(0xFFECEFF1), Color(0xFFCFD8DC), Color(0xFF2F3E46))
        ListingCategory.VEHICLES_ACCESSORIES -> Triple(Color(0xFFE8EEF2), Color(0xFFC8D7E1), Color(0xFF264257))
        ListingCategory.OTHER_ITEMS -> Triple(Color(0xFFE8F5ED), Color(0xFFC8EBD6), Color(0xFF146C3A))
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
    when {
        trimmed == "res://phone" -> {
            Image(
                painter = painterResource(id = R.drawable.img_item_phone_1796568281619),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
            return
        }
        trimmed == "res://bicycle" -> {
            Image(
                painter = painterResource(id = R.drawable.img_item_bicycle_1796568282212),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
            return
        }
        trimmed == "res://hero" -> {
            Image(
                painter = painterResource(id = R.drawable.img_hero_belgaum_banner_1796400228973),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
            return
        }
        trimmed == "res://community" -> {
            Image(
                painter = painterResource(id = R.drawable.img_community_swap_art_1796400232160),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
            return
        }
        trimmed.startsWith("data:image/") -> {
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
        }
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> {
            AsyncImage(
                model = trimmed,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
            return
        }
    }

    // Editorial category-themed card visual when a listing uses category art
    val (bgStart, bgEnd, accent) = categoryVisualColors(category)
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(bgStart, bgEnd))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.32f),
                radius = size.minDimension * 0.48f,
                center = Offset(size.width * 0.85f, size.height * 0.18f)
            )
            drawCircle(
                color = accent.copy(alpha = 0.08f),
                radius = size.minDimension * 0.36f,
                center = Offset(size.width * 0.15f, size.height * 0.88f)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape),
                color = Color.White.copy(alpha = 0.82f),
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = contentDescription,
                        tint = accent,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = category.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
