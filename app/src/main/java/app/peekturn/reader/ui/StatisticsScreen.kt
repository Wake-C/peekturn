package app.peekturn.reader.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.peekturn.reader.R
import app.peekturn.reader.model.Book
import app.peekturn.reader.model.ReadingStats
import app.peekturn.reader.video.VideoEntryMenu
import app.peekturn.reader.video.VideoItem
import app.peekturn.reader.video.rememberOpenYouTubeVideo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

internal data class ReadingSummary(val today: Long, val week: Long, val total: Long, val daily: List<Pair<LocalDate, Long>>)

/** Video learning time per item, summed exactly as book time is. */
internal fun videoSeconds(stats: ReadingStats): Map<Long, Long> =
    stats.videos.groupBy { it.itemId }.mapValues { (_, records) -> records.sumOf { it.seconds.coerceAtLeast(0L) } }

/** Videos with real learning time, most recently watched first; a deterministic order for equal times. */
internal fun recentlyWatchedVideos(videos: List<VideoItem>, totals: Map<Long, Long>): List<VideoItem> =
    videos.filter { (totals[it.id] ?: 0L) > 0L }
        .sortedWith(compareByDescending<VideoItem> { it.lastWatchedAt }.thenByDescending { it.id })

/** Local calendar dates, including zero days, with an explicit clock for deterministic callers. */
internal fun readingSummary(stats: ReadingStats, today: LocalDate, period: Int): ReadingSummary {
    val days = mutableMapOf<LocalDate, Long>()
    stats.days.forEach { record ->
        val date = runCatching { LocalDate.parse(record.date) }.getOrNull()
        if (date != null && !date.isAfter(today)) days[date] = (days[date] ?: 0L) + record.seconds.coerceAtLeast(0L)
    }
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    return ReadingSummary(
        today = days[today] ?: 0L,
        week = days.filterKeys { !it.isBefore(monday) }.values.sum(),
        total = days.values.sum(),
        daily = (period - 1 downTo 0).map { offset -> today.minusDays(offset.toLong()).let { it to (days[it] ?: 0L) } }
    )
}

internal enum class DurationUnit { Zero, Seconds, Minutes, Hours, HoursMinutes }

internal data class DurationParts(val unit: DurationUnit, val first: Long = 0, val second: Long = 0)

internal fun readingDuration(seconds: Long): DurationParts {
    val value = seconds.coerceAtLeast(0)
    return when {
        value == 0L -> DurationParts(DurationUnit.Zero)
        value < 60 -> DurationParts(DurationUnit.Seconds, value)
        value < 3600 -> DurationParts(DurationUnit.Minutes, value / 60)
        else -> DurationParts(DurationUnit.HoursMinutes, value / 3600, value % 3600 / 60)
    }
}

/**
 * The same durations for the metric columns, where each unit is glued to its numeral ("1h 26m"). Three
 * columns on a phone offer about a hundred dp each, and the spoken "1 hr 26 min" needs about 122dp, so
 * there it can only wrap and orphan its last unit. Prose lines and accessibility labels keep the spoken
 * form; every metric column shows the same compact notation at the same size.
 */
internal fun compactDuration(seconds: Long): DurationParts {
    val value = seconds.coerceAtLeast(0)
    val minutes = value % 3600 / 60
    return when {
        value == 0L -> DurationParts(DurationUnit.Zero)
        value < 60 -> DurationParts(DurationUnit.Seconds, value)
        value < 3600 -> DurationParts(DurationUnit.Minutes, value / 60)
        minutes == 0L -> DurationParts(DurationUnit.Hours, value / 3600)
        else -> DurationParts(DurationUnit.HoursMinutes, value / 3600, minutes)
    }
}

@Composable
private fun readingDurationText(seconds: Long): String {
    val parts = readingDuration(seconds)
    return when (parts.unit) {
        DurationUnit.Zero -> stringResource(R.string.shell_duration_zero)
        DurationUnit.Seconds -> stringResource(R.string.shell_duration_seconds, parts.first)
        DurationUnit.Minutes -> stringResource(R.string.shell_duration_minutes, parts.first)
        DurationUnit.Hours -> stringResource(R.string.shell_duration_hours, parts.first)
        DurationUnit.HoursMinutes -> stringResource(R.string.shell_duration_hours_minutes, parts.first, parts.second)
    }
}

@Composable
private fun compactDurationText(seconds: Long): String {
    val parts = compactDuration(seconds)
    return when (parts.unit) {
        DurationUnit.Zero -> stringResource(R.string.shell_compact_duration_zero)
        DurationUnit.Seconds -> stringResource(R.string.shell_compact_duration_seconds, parts.first)
        DurationUnit.Minutes -> stringResource(R.string.shell_compact_duration_minutes, parts.first)
        DurationUnit.Hours -> stringResource(R.string.shell_compact_duration_hours, parts.first)
        DurationUnit.HoursMinutes -> stringResource(R.string.shell_compact_duration_hours_minutes, parts.first, parts.second)
    }
}

@Composable
fun StatisticsScreen(
    stats: ReadingStats,
    books: List<Book>,
    videos: List<VideoItem>,
    onOpen: (Book) -> Unit,
    onOpenVideo: (VideoItem) -> Unit
) {
    var period by rememberSaveable { mutableIntStateOf(7) }
    val today by produceState(LocalDate.now()) {
        while (true) { value = LocalDate.now(); delay(30_000) }
    }
    val summary = remember(stats, today, period) { readingSummary(stats, today, period) }
    val totals = remember(stats.books) {
        stats.books.groupBy { it.bookId }.mapValues { (_, records) -> records.sumOf { it.seconds.coerceAtLeast(0L) } }
    }
    val recent = remember(books, totals) { books.filter { (totals[it.id] ?: 0L) > 0 }.sortedByDescending { it.lastReadAt } }
    val videoTotals = remember(stats.videos) { videoSeconds(stats) }
    val recentVideos = remember(videos, videoTotals) { recentlyWatchedVideos(videos, videoTotals) }
    val empty = summary.total == 0L && recent.isEmpty() && recentVideos.isEmpty()
    val glass = LocalLiquidGlass.current

    LazyColumn(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 104.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.shell_statistics_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp)
                )
                if (!empty) {
                    Row(
                        Modifier
                            .background(glass.glassFill, CircleShape)
                            .border(BorderStroke(1.dp, glass.specularBottomRim), CircleShape)
                            .padding(3.dp)
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(7, 30).forEach { days ->
                            val selected = period == days
                            Box(
                                Modifier
                                    .heightIn(min = 34.dp)
                                    .selectable(
                                        selected = selected,
                                        onClick = { period = days },
                                        role = Role.RadioButton
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    LiquidGlassPill(selected = true, elevation = 2.dp) {
                                        Text(
                                            stringResource(R.string.shell_days, days),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                } else {
                                    Text(
                                        stringResource(R.string.shell_days, days),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (empty) {
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    strong = true,
                    elevation = 4.dp
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.video_data_no_learning_time), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.video_data_empty_detail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            return@LazyColumn
        }
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                strong = true,
                elevation = 5.dp
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                    val horizontal = maxWidth / LocalDensity.current.fontScale >= 280.dp
                    if (horizontal) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            TimeMetric(R.string.shell_metric_today, summary.today, hero = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                TimeMetric(
                                    R.string.shell_metric_week,
                                    summary.week,
                                    compact = true,
                                    alignEnd = true,
                                    accessibleLabel = R.string.shell_metric_week_description
                                )
                                TimeMetric(
                                    R.string.shell_metric_total,
                                    summary.total,
                                    compact = true,
                                    alignEnd = true,
                                    accessibleLabel = R.string.video_data_metric_total_description
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            TimeMetric(R.string.shell_metric_today, summary.today, hero = true)
                            TimeMetric(
                                R.string.shell_metric_week,
                                summary.week,
                                accessibleLabel = R.string.shell_metric_week_description
                            )
                            TimeMetric(
                                R.string.shell_metric_total,
                                summary.total,
                                accessibleLabel = R.string.video_data_metric_total_description
                            )
                        }
                    }
                }
            }
        }
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                shape = RoundedCornerShape(22.dp),
                strong = false,
                elevation = 4.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        stringResource(R.string.video_data_learning_time),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        stringResource(
                            R.string.video_data_learning_time_last_days,
                            readingDurationText(summary.daily.sumOf { it.second }),
                            period
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    ReadingChart(summary.daily)
                }
            }
        }
        if (recent.isNotEmpty()) item {
            Text(
                stringResource(R.string.shell_recent_books),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
            )
        }
        items(recent, key = { it.id }) { book ->
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                strong = false,
                elevation = 2.dp
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.shell_read_book, book.title)
                        ) { onOpen(book) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BookCover(book, Modifier.width(48.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            book.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            book.author.ifBlank { stringResource(R.string.shell_unknown_author) },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        compactDurationText(totals[book.id] ?: 0L),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        if (recentVideos.isNotEmpty()) item {
            Column(Modifier.padding(top = 14.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.video_data_recent_videos), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.video_data_recent_duration_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(recentVideos, key = { "video-${it.id}" }) { video ->
            val openSource = rememberOpenYouTubeVideo()
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                strong = false,
                elevation = 2.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        Modifier
                            .weight(1f)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.video_data_open_video, video.title)
                            ) { onOpenVideo(video) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassIconBadge(icon = PeekturnIcons.Video)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                video.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                video.author.ifBlank { stringResource(R.string.shell_unknown_author) },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            compactDurationText(videoTotals[video.id] ?: 0L),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    VideoEntryMenu(title = video.title, onOpenSource = { openSource(video) })
                }
            }
        }
    }
}

@Composable
private fun TimeMetric(
    @StringRes label: Int,
    seconds: Long,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    hero: Boolean = false,
    alignEnd: Boolean = false,
    @StringRes accessibleLabel: Int = label
) {
    val duration = readingDurationText(seconds)
    val description = stringResource(R.string.shell_metric_description, stringResource(accessibleLabel), duration)
    val figure = when {
        hero -> MaterialTheme.typography.headlineLarge.copy(
            fontSize = 38.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.4).sp
        )
        compact -> MaterialTheme.typography.headlineMedium.copy(
            fontSize = 18.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp
        )
        else -> MaterialTheme.typography.headlineMedium.copy(
            fontSize = 26.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp
        )
    }
    Column(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            stringResource(label),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            compactDurationText(seconds),
            maxLines = 1,
            softWrap = false,
            color = if (hero) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            style = figure.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun ReadingChart(days: List<Pair<LocalDate, Long>>) {
    val accent = MaterialTheme.colorScheme.primary
    val softAccent = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    val locale = LocalConfiguration.current.locales[0]
    val max = days.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
    val datePattern = stringResource(R.string.shell_chart_date_pattern)
    val dateFormat = remember(datePattern, locale) { DateTimeFormatter.ofPattern(datePattern, locale) }
    val weekdayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }
    val separator = stringResource(R.string.shell_list_separator)
    val dayDescriptions = ArrayList<String>(days.size)
    for ((day, seconds) in days) {
        dayDescriptions += stringResource(R.string.shell_chart_day, day.format(dateFormat), readingDurationText(seconds))
    }
    val description = stringResource(R.string.shell_chart_description, dayDescriptions.joinToString(separator))
    Column(Modifier.padding(top = 10.dp)) {
        Text(
            stringResource(R.string.shell_peak_day, readingDurationText(days.maxOfOrNull { it.second } ?: 0L)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(164.dp)
                .padding(top = 12.dp, bottom = 8.dp)
                .semantics { contentDescription = description }
        ) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()), 0f)
            for (line in 0..2) {
                val y = size.height * line / 2f
                drawLine(
                    grid,
                    Offset(0f, y),
                    Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (line == 2) null else dashEffect
                )
            }
            val slot = size.width / days.size.coerceAtLeast(1)
            val barWidth = slot * .52f
            val corner = CornerRadius(6.dp.toPx())
            days.forEachIndexed { index, (_, seconds) ->
                if (seconds > 0L) {
                    val height = (size.height * (seconds.toDouble() / max).toFloat()).coerceAtLeast(4.dp.toPx())
                    val left = slot * index + (slot - barWidth) / 2f
                    val top = size.height - height
                    if (index == days.lastIndex) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(accent.copy(alpha = 0.86f), accent),
                                startY = top,
                                endY = size.height
                            ),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, height),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.34f),
                            topLeft = Offset(left + 2.dp.toPx(), top + 1.dp.toPx()),
                            size = Size((barWidth - 4.dp.toPx()).coerceAtLeast(0f), 1.5.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx())
                        )
                    } else {
                        drawRoundRect(
                            color = softAccent,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, height),
                            cornerRadius = corner
                        )
                    }
                }
            }
        }
        if (days.size == 7) {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                days.forEachIndexed { index, (day, _) ->
                    val isToday = index == days.lastIndex
                    Text(
                        day.format(weekdayFormat),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    days.first().first.format(dateFormat),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    days.last().first.format(dateFormat),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
