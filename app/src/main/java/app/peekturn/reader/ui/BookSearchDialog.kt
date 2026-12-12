package app.peekturn.reader.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.peekturn.reader.R
import org.readium.r2.shared.publication.Locator

/**
 * A result row renders exactly `before + match + after` of the publication's own characters: the
 * boundary whitespace and punctuation around the match are kept, never re-invented. [chapter] is the
 * reader-resolved chapter for that match, or null when the publication has none; the dialog never
 * invents a label and never reads a locator title on its own.
 */
internal data class BookSearchRow(val chapter: String?, val before: String, val match: String, val after: String)

private const val SNIPPET_CONTEXT = 42
private const val MAX_MATCH = 200
private const val ELLIPSIS = "…"

private val WHITESPACE = Regex("\\s+")

/** Reflowed publication text: runs of whitespace become one space, the text's own edges stay. */
internal fun normalizeWhitespace(text: String): String = text.replace(WHITESPACE, " ")

/** Labels and the match itself have no meaningful edge whitespace. */
internal fun collapseWhitespace(text: String): String = normalizeWhitespace(text).trim()

/**
 * Keeps the tail of the preceding context, cut at a word boundary and marked when text was dropped.
 * The edge next to the match is untouched, so "known as " stays attached to the match.
 */
internal fun snippetBefore(text: String, context: Int = SNIPPET_CONTEXT): String {
    val normalized = normalizeWhitespace(text).trimStart()
    if (normalized.isEmpty()) return ""
    if (normalized.length <= context) return normalized
    val window = normalized.substring(normalized.length - context)
    val boundary = window.indexOf(' ')
    val kept = if (boundary >= 0) window.substring(boundary + 1) else window
    return ELLIPSIS + kept
}

/**
 * Keeps the head of the following context, cut at a sentence or word boundary and marked when the text
 * was dropped. A leading "s, and" stays glued to the match, so a suffix is never pushed away by a space.
 *
 * A sentence that closes in the back half of the budget wins over the raw cut: ending on the opening word
 * of the next sentence ("behind. A…") reads as a mistake, and the closing sentence is already a whole
 * thought, so it carries no ellipsis.
 */
internal fun snippetAfter(text: String, context: Int = SNIPPET_CONTEXT): String {
    val normalized = normalizeWhitespace(text).trimEnd()
    if (normalized.isEmpty()) return ""
    if (normalized.length <= context) return normalized
    val window = normalized.substring(0, context)
    val end = sentenceEnd(window)
    if (end != null && end >= context / 2) return window.substring(0, end)
    val boundary = window.lastIndexOf(' ')
    val kept = if (boundary > 0) window.substring(0, boundary) else window
    return kept + ELLIPSIS
}

/**
 * Index just past the last sentence terminator inside [window], or null when no sentence closes there. A
 * terminator only counts after a word of two or more letters and before a break, so "passage 1." and the
 * letters of "U.S." cannot end a snippet mid-sense.
 */
private fun sentenceEnd(window: String): Int? = window.indices.reversed().firstOrNull { index ->
    val terminator = window[index]
    (terminator == '.' || terminator == '!' || terminator == '?') &&
        index >= 2 && window[index - 1].isLetter() && window[index - 2].isLetter() &&
        (index == window.lastIndex || window[index + 1] == ' ')
}?.let { it + 1 }

/** A chapter label with no meaningful edge whitespace, or null when the publication resolves none. */
internal fun chapterLabel(chapter: String?): String? =
    collapseWhitespace(chapter.orEmpty()).takeIf { it.isNotEmpty() }

/**
 * True when a row opens a chapter run: it has a label and that label differs from the row above it. The
 * label then renders once as a group header instead of repeating on every match of the same chapter.
 */
internal fun chapterRunStart(previous: String?, current: String?): Boolean =
    current != null && !current.equals(previous, ignoreCase = true)

internal fun bookSearchRow(chapter: String?, before: String?, match: String?, after: String?): BookSearchRow {
    val term = collapseWhitespace(match.orEmpty()).let {
        if (it.length > MAX_MATCH) it.substring(0, MAX_MATCH).trimEnd() + ELLIPSIS else it
    }
    return BookSearchRow(
        chapter = chapterLabel(chapter),
        before = snippetBefore(before.orEmpty()),
        match = term,
        after = snippetAfter(after.orEmpty())
    )
}

/** Search state is owned by the reader Activity; this dialog only renders it and reports intent. */
internal sealed interface BookSearchStatus {
    data object Idle : BookSearchStatus
    data object Busy : BookSearchStatus
    data object NoMatches : BookSearchStatus
    data object Failed : BookSearchStatus
    /** [count] matches are loaded; [ended] is true once the iterator is exhausted. */
    data class Loaded(val count: Int, val ended: Boolean) : BookSearchStatus
}

internal data class BookSearchState(
    val query: String = "",
    val results: List<Locator> = emptyList(),
    val status: BookSearchStatus = BookSearchStatus.Idle,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false
)

/**
 * Book search as a top-hung Liquid Glass sheet: the query field and the status stay put while results scroll on their
 * own, so a keyboard, a short screen or large text cannot cover the field or the matches.
 */
@Composable
internal fun BookSearchDialog(
    state: BookSearchState,
    chapterTitle: (Locator) -> String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onMoreResults: () -> Unit,
    onOpen: (Locator) -> Unit,
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val hasResults = state.results.isNotEmpty()
    val busy = state.status == BookSearchStatus.Busy || state.loadingMore
    val glass = LocalLiquidGlass.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val submit = {
            if (state.query.isNotBlank()) {
                focus.clearFocus()
                keyboard?.hide()
                onSearch()
            }
        }
        // The sheet hangs from the top edge of the window, so a result set that grows or empties cannot
        // move the field under the reader's cursor.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 32.dp)
                    .then(if (hasResults) Modifier.fillMaxHeight() else Modifier)
                    .imePadding(),
                shape = RoundedCornerShape(24.dp),
                strong = true,
                elevation = 8.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onBack != null) {
                                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                    LiquidGlassPill(selected = false, elevation = 1.dp, modifier = Modifier.size(38.dp)) {
                                        Icon(
                                            PeekturnIcons.Contents,
                                            contentDescription = stringResource(R.string.reader_contents_back),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                stringResource(R.string.shell_search_title),
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = onQueryChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(R.string.shell_search_placeholder)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = glass.glassFillStrong,
                                unfocusedContainerColor = glass.glassFill,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            // Both submit paths require a term: the disabled magnifier and the IME action agree.
                            keyboardActions = KeyboardActions(onSearch = { submit() }),
                            trailingIcon = {
                                IconButton(onClick = submit, enabled = state.query.isNotBlank()) {
                                    Icon(PeekturnIcons.Search, contentDescription = stringResource(R.string.shell_search_this_book))
                                }
                            }
                        )
                        Text(
                            searchStatusText(state.status),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 16.dp)
                        )
                        // A constant slot keeps the field and the results from moving while a page loads.
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth()) else Spacer(Modifier.height(4.dp))
                    }
                    if (hasResults) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        LazyColumn(
                            Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(state.results) { index, locator ->
                                val row = bookSearchRow(
                                    chapterTitle(locator),
                                    locator.text.before,
                                    locator.text.highlight,
                                    locator.text.after
                                )
                                val previousChapter = if (index == 0) null
                                else chapterLabel(chapterTitle(state.results[index - 1]))
                                val opensChapter = chapterRunStart(previousChapter, row.chapter)
                                SearchResultRow(
                                    row = row,
                                    showChapter = opensChapter,
                                    modifier = if (opensChapter && index > 0) Modifier.padding(top = 6.dp) else Modifier,
                                    onClick = { onOpen(locator) }
                                )
                            }
                            if (state.hasMore) item {
                                TextButton(
                                    onClick = onMoreResults,
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    if (busy) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(stringResource(R.string.shell_more_results))
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.shell_close))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun searchStatusText(status: BookSearchStatus): String = when (status) {
    BookSearchStatus.Idle -> ""
    BookSearchStatus.Busy -> stringResource(R.string.shell_search_busy)
    BookSearchStatus.NoMatches -> stringResource(R.string.shell_search_no_matches)
    BookSearchStatus.Failed -> stringResource(R.string.shell_search_failed)
    is BookSearchStatus.Loaded -> if (status.ended) {
        pluralStringResource(R.plurals.shell_search_matches, status.count, status.count)
    } else {
        pluralStringResource(R.plurals.shell_search_matches_more, status.count, status.count)
    }
}

/**
 * A full-width Liquid Glass card tap target for the whole result. [showChapter] is false for the
 * repeats of a chapter run, whose label the first row of the run already carried.
 */
@Composable
private fun SearchResultRow(row: BookSearchRow, showChapter: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (showChapter) row.chapter?.let {
            Text(
                it,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            strong = false,
            elevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.shell_open_match), onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(snippet(row), style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun snippet(row: BookSearchRow): AnnotatedString {
    val highlight = SpanStyle(
        background = MaterialTheme.colorScheme.primaryContainer,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        fontWeight = FontWeight.Medium
    )
    return buildAnnotatedString {
        append(row.before)
        withStyle(highlight) { append(row.match) }
        append(row.after)
    }
}
