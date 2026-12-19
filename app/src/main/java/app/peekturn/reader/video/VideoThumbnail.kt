package app.peekturn.reader.video

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.peekturn.reader.R
import app.peekturn.reader.ui.PeekturnIcons
import androidx.compose.ui.platform.LocalContext
import app.peekturn.reader.PeekturnApp
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import java.io.Closeable
import java.io.File
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Public artwork only. Older entries can still use the standard YouTube thumbnail for their id. */
internal fun videoThumbnailUrls(videoId: String?, vararg artwork: String?): List<String> = buildList {
    for (url in artwork) {
        if (!url.isNullOrBlank() && url !in this) add(url)
    }
    if (videoId != null && YouTubeUrls.isVideoId(videoId)) {
        val fallback = "https://i.ytimg.com/vi/$videoId/mqdefault.jpg"
        if (fallback !in this) add(fallback)
    }
}

@Composable
internal fun VideoThumbnail(
    urls: List<String>,
    durationMs: Long,
    modifier: Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    progressFraction: Float? = null
) {
    val fallback = stringResource(R.string.video_ui_thumbnail)
    val image = rememberVideoThumbnail(urls)
    val clampedProgress = progressFraction?.coerceIn(0f, 1f)
    Box(modifier.clip(shape).background(Color(0xFF1B2838))) {
        val bitmap = image
        if (bitmap != null) {
            Image(
                bitmap,
                contentDescription = fallback,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF334E68), Color(0xFF1B2838), Color(0xFF0F172A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape)
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        PeekturnIcons.PlayFilled,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }
        if (durationMs > 0L) {
            Text(
                formatClock(durationMs),
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(end = 5.dp, bottom = if (clampedProgress != null && clampedProgress > 0f) 6.dp else 4.dp)
                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
        if (clampedProgress != null && clampedProgress > 0f) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.30f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(clampedProgress)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
internal fun rememberVideoThumbnail(urls: List<String>): ImageBitmap? = key(urls) {
    val loader = (LocalContext.current.applicationContext as PeekturnApp).graph.videoThumbnails
    val cached = remember(loader) { loader.peek(urls) }
    val image by produceState<ImageBitmap?>(initialValue = cached, key1 = loader) {
        value = loader.load(urls) ?: cached
    }
    image
}

/** The HTTP cache holds only public artwork and follows the image server's cache directives. */
internal class VideoThumbnails(directory: File) : Closeable {
    private val bitmaps = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private val client = OkHttpClient.Builder()
        .cache(Cache(directory, 16L * 1024 * 1024))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun close() { client.cache?.close() }

    fun peek(urls: List<String>): ImageBitmap? = urls.firstNotNullOfOrNull(bitmaps::get)

    suspend fun load(urls: List<String>): ImageBitmap? {
        for (url in urls) {
            currentCoroutineContext().ensureActive()
            bitmaps.get(url)?.let { return it }
            val address = url.toHttpUrlOrNull() ?: continue
            val request = Request.Builder().url(address).build()
            val image = try {
                fetch(request)
            } catch (_: IOException) {
                currentCoroutineContext().ensureActive()
                try { fetch(request.newBuilder().cacheControl(CacheControl.FORCE_CACHE).build()) }
                catch (_: IOException) { null }
            }
            if (image != null) {
                bitmaps.put(url, image)
                return image
            }
        }
        return null
    }

    private suspend fun fetch(request: Request): ImageBitmap? = suspendCancellableCoroutine { result ->
        val call = client.newCall(request)
        result.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { result.resumeWith(Result.failure(e)) }
            override fun onResponse(call: Call, response: Response) {
                val image = runCatching {
                    response.use {
                        if (!it.isSuccessful) null
                        else it.body?.byteStream()?.use(BitmapFactory::decodeStream)?.asImageBitmap()
                    }
                }
                result.resumeWith(image)
            }
        })
    }
}
