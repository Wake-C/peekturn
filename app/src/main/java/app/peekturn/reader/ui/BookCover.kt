package app.peekturn.reader.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.peekturn.reader.R
import app.peekturn.reader.model.Book
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private val clothboundPalettes: List<Pair<Color, Color>> = listOf(
    Color(0xFF2C4B6E) to Color(0xFF17273B), // Slate Navy
    Color(0xFF8C4F3A) to Color(0xFF4D291D), // Warm Terracotta
    Color(0xFF34574A) to Color(0xFF1A2E27), // Forest Sage
    Color(0xFF5C473B) to Color(0xFF2E221C), // Espresso Umber
    Color(0xFF4C3D5C) to Color(0xFF271E30)  // Deep Plum
)

private val clothCreamInk = Color(0xFFF8F3EA)

private fun clothPaletteFor(book: Book): Pair<Color, Color> {
    val seed = book.title.trim().lowercase().ifEmpty { book.id.toString() }.hashCode()
    return clothboundPalettes[abs(seed) % clothboundPalettes.size]
}

/** Decodes a sampled local cover off the UI thread, never a full-resolution EPUB image. */
@Composable
internal fun BookCover(book: Book, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val target = with(density) { 200.dp.roundToPx() }
    val cover by produceState<ImageBitmap?>(null, book.coverPath, target) {
        value = withContext(Dispatchers.IO) {
            val path = book.coverPath ?: return@withContext null
            try {
                val file = File(path)
                if (!file.isFile || file.length() > 20L * 1024 * 1024) return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > target * 2) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
    val coverDescription = stringResource(R.string.shell_cover_description, book.title)
    // Asymmetric book-jacket corners: tight spine edge on start, softer page edge on end.
    val coverShape = RoundedCornerShape(topStart = 3.dp, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = 3.dp)
    if (cover != null) {
        val frame = modifier.aspectRatio(2f / 3f)
            .shadow(3.dp, coverShape)
            .clip(coverShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), coverShape)
            .semantics { contentDescription = coverDescription }
        Image(cover!!, contentDescription = null, modifier = frame, contentScale = ContentScale.Fit)
    } else {
        val (topColor, bottomColor) = remember(book.id, book.title) { clothPaletteFor(book) }
        val clothFrame = modifier.aspectRatio(2f / 3f)
            .shadow(3.dp, coverShape)
            .clip(coverShape)
            .background(Brush.linearGradient(listOf(topColor, bottomColor)))
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), coverShape)
            .semantics { contentDescription = coverDescription }
        BoxWithConstraints(clothFrame) {
            val compact = maxWidth < 68.dp
            // Subtle 3dp left spine highlight sheen
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                        )
                    )
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (compact) 7.dp else 10.dp,
                        end = if (compact) 5.dp else 8.dp,
                        top = if (compact) 7.dp else 10.dp,
                        bottom = if (compact) 7.dp else 10.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    Modifier
                        .width(if (compact) 12.dp else 18.dp)
                        .height(1.5.dp)
                        .background(clothCreamInk.copy(alpha = 0.55f))
                )
                Text(
                    book.title.trim().ifEmpty { "Peekturn" },
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 8.5.sp else 11.sp,
                    lineHeight = if (compact) 10.5.sp else 13.5.sp,
                    color = clothCreamInk,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
