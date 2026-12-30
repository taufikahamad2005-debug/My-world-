package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Shared image compression, validation, and in-memory LRU decoding helper for
 * real-time User Profile DPs (300x300) and Room Cover DPs (400x400) stored as
 * compact Base64 data URLs inside Firestore (no extra storage bucket required).
 */
object AvatarImageHelper {

    const val USER_DP_SIZE_PX = 300
    const val ROOM_DP_SIZE_PX = 400
    const val MAX_USER_DP_DATA_URL_LEN = 180_000
    const val MAX_ROOM_DP_DATA_URL_LEN = 260_000

    private val bitmapCache = object : LruCache<String, ImageBitmap>(56) {}

    fun isValidImageDataUrl(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return value.startsWith("data:image/webp;base64,") ||
            value.startsWith("data:image/jpeg;base64,") ||
            value.startsWith("data:image/png;base64,")
    }

    private fun cacheKey(dataUrl: String): String = "${dataUrl.length}:${dataUrl.hashCode()}"

    fun getCachedBitmap(dataUrl: String?): ImageBitmap? {
        if (!isValidImageDataUrl(dataUrl)) return null
        return bitmapCache.get(cacheKey(dataUrl!!))
    }

    suspend fun decodeDataUrlAsync(dataUrl: String): ImageBitmap? {
        if (!isValidImageDataUrl(dataUrl)) return null
        val key = cacheKey(dataUrl)
        bitmapCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            bitmapCache.get(key)?.let { return@withContext it }
            runCatching {
                val base64Part = dataUrl.substringAfter("base64,", missingDelimiterValue = "")
                if (base64Part.isBlank()) return@runCatching null
                val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                decoded.asImageBitmap().also { bmp ->
                    bitmapCache.put(key, bmp)
                }
            }.getOrNull()
        }
    }

    /**
     * Reads an image URI selected via Android Photo Picker, center-crops it into a square,
     * scales to [targetSizePx]x[targetSizePx], compresses to WebP (or JPEG on older APIs),
     * and encodes it as a compact Base64 data URL strictly bounded by [maxDataUrlChars].
     */
    suspend fun compressUriToSquareDataUrl(
        context: Context,
        uri: Uri,
        targetSizePx: Int = USER_DP_SIZE_PX,
        maxDataUrlChars: Int = MAX_USER_DP_DATA_URL_LEN
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = decodeScaledBitmap(context, uri, targetSizePx * 2)
                ?: throw IllegalStateException("Could not read selected image.")
            val cropped = centerCropSquare(rawBitmap)
            if (cropped !== rawBitmap) rawBitmap.recycle()

            val scaled = if (cropped.width != targetSizePx || cropped.height != targetSizePx) {
                Bitmap.createScaledBitmap(cropped, targetSizePx, targetSizePx, true).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            try {
                val useWebp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                val format = if (useWebp) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    Bitmap.CompressFormat.JPEG
                }
                val mime = if (useWebp) "image/webp" else "image/jpeg"

                val qualities = intArrayOf(82, 72, 62, 52, 42, 32)
                var bestDataUrl = ""
                for (q in qualities) {
                    val out = ByteArrayOutputStream()
                    scaled.compress(format, q, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val candidate = "data:$mime;base64,$encoded"
                    bestDataUrl = candidate
                    if (candidate.length <= maxDataUrlChars) {
                        break
                    }
                }

                if (bestDataUrl.length > maxDataUrlChars) {
                    // One final fallback at JPEG q=28 & slightly smaller 240px if extremely noisy
                    val fallbackSize = min(targetSizePx, 240)
                    val smaller = Bitmap.createScaledBitmap(scaled, fallbackSize, fallbackSize, true)
                    val out = ByteArrayOutputStream()
                    smaller.compress(Bitmap.CompressFormat.JPEG, 40, out)
                    if (smaller !== scaled) smaller.recycle()
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    bestDataUrl = "data:image/jpeg;base64,$encoded"
                }

                if (bestDataUrl.length > maxDataUrlChars) {
                    throw IllegalStateException("Selected image is too large to upload. Try another photo.")
                }

                // Pre-warm cache immediately so preview & UI updates have zero flicker
                val imgBmp = scaled.copy(Bitmap.Config.ARGB_8888, false).asImageBitmap()
                bitmapCache.put(cacheKey(bestDataUrl), imgBmp)

                bestDataUrl
            } finally {
                scaled.recycle()
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > maxDimPx) {
                    val sample = (largest / maxDimPx).coerceAtLeast(1)
                    decoder.setTargetSampleSize(sample)
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDimPx * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }
    }

    private fun centerCropSquare(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w == h) return src
        val size = min(w, h)
        val x = (w - size) / 2
        val y = (h - size) / 2
        return Bitmap.createBitmap(src, x, y, size, size)
    }
}

@Composable
fun rememberDataUrlBitmap(dataUrl: String?): ImageBitmap? {
    var bitmap by remember(dataUrl) { mutableStateOf(AvatarImageHelper.getCachedBitmap(dataUrl)) }
    LaunchedEffect(dataUrl) {
        if (AvatarImageHelper.isValidImageDataUrl(dataUrl)) {
            if (bitmap == null) {
                bitmap = AvatarImageHelper.decodeDataUrlAsync(dataUrl!!)
            }
        } else {
            bitmap = null
        }
    }
    return bitmap
}

@Composable
fun RoomCoverImage(
    roomAvatar: String?,
    @DrawableRes fallbackResId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val decoded = rememberDataUrlBitmap(roomAvatar)
    if (decoded != null) {
        Image(
            bitmap = decoded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackResId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
