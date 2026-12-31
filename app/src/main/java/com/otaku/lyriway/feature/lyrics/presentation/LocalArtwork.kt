package com.otaku.lyriway.feature.lyrics.presentation

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import com.otaku.lyriway.feature.lyrics.data.SessionArtwork
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberLocalArtwork(reference: String?): Painter? {
    val bitmap = SessionArtwork.bitmapFor(reference)
    if (bitmap != null) return remember(bitmap) { BitmapPainter(bitmap.asImageBitmap()) }

    val resolver = LocalContext.current.contentResolver
    return produceState<Painter?>(null, reference) {
        val uri = reference?.let(Uri::parse) ?: return@produceState
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                resolver.decodeCover(uri)
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }.value
}

private fun ContentResolver.decodeCover(uri: Uri): Painter? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    if (options.outWidth <= 0 || options.outHeight <= 0) return null
    val longest = maxOf(options.outWidth, options.outHeight)
    options.inSampleSize = 1
    while (longest / options.inSampleSize > 768) options.inSampleSize *= 2
    options.inJustDecodeBounds = false
    val bitmap = openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    return bitmap?.let { BitmapPainter(it.asImageBitmap()) }
}
