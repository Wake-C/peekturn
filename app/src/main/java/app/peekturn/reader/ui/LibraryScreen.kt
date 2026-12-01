package app.peekturn.reader.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.peekturn.reader.R
import app.peekturn.reader.model.Book
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class ShelfFilter(@StringRes val label: Int) {
    All(R.string.shell_filter_all),
    Reading(R.string.shell_filter_reading),
    Unread(R.string.shell_filter_unread),
    Finished(R.string.shell_filter_finished)
}

@Composable
fun LibraryScreen(
    books: List<Book>,
    onOpen: (Book) -> Unit,
    onImportFile: () -> Unit,
    onImportUrl: () -> Unit,
    onDelete: (Book) -> Unit
) {
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val serif = app.peekturn.reader.reader.rememberReaderFontFamily("source-serif-4")
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(ShelfFilter.All.name) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val filter = ShelfFilter.valueOf(filterName)
    val shelfScroll = rememberLazyListState()
    val searchScroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val searchFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // Only a user opening search requests focus. Saved query / scroll restoration must stay quiet.
    var requestSearchFocus by remember { mutableStateOf(false) }
    LaunchedEffect(requestSearchFocus) {
        if (requestSearchFocus) {
            searchFocus.requestFocus()
            keyboard?.show()
            requestSearchFocus = false
        }
    }
    val updateQuery: (String) -> Unit = { value ->
        query = value
        scope.launch { searchScroll.scrollToItem(0) }
    }
    val ordered = remember(books) { books.sortedWith(compareByDescending<Book> { it.lastReadAt }.thenBy { it.title.lowercase() }) }
    val matches = remember(ordered, query, filter) {
        val term = query.trim()
        ordered.filter { book ->
            (book.title.contains(term, ignoreCase = true) || book.author.contains(term, ignoreCase = true)) &&
                when (filter) {
                    ShelfFilter.All -> true
                    ShelfFilter.Reading -> book.lastReadAt > 0L && book.progression < 1.0
                    ShelfFilter.Unread -> book.lastReadAt == 0L && book.progression < 1.0
                    ShelfFilter.Finished -> book.progression >= 1.0
                }
        }
    }
    val focus = if (!searchOpen && query.isBlank() && filter == ShelfFilter.All) ordered.firstOrNull { it.lastReadAt > 0L } else null
    val shelf = if (focus == null) matches else matches.filter { it.id != focus.id }
    Column(Modifier.fillMaxSize().padding(start = 20.dp, top = 16.dp, end = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.shell_library_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = {
                searchOpen = !searchOpen
                if (searchOpen) requestSearchFocus = true else {
                    query = ""
                    focusManager.clearFocus()
                    keyboard?.hide()
                }
            }) {
                Icon(if (searchOpen) PeekturnIcons.Close else PeekturnIcons.Search,
                    stringResource(if (searchOpen) R.string.library_design_close_search else R.string.shell_search_books_description),
                    Modifier.size(21.dp))
            }
            ImportSourceMenu(onImportFile, onImportUrl) { openMenu ->
                IconButton(onClick = openMenu) { Icon(PeekturnIcons.Add, stringResource(R.string.shell_add_book)) }
            }
        }
        if (searchOpen) {
            OutlinedTextField(value = query, onValueChange = updateQuery,
                modifier = Modifier.fillMaxWidth().focusRequester(searchFocus).padding(bottom = 12.dp),
                label = { Text(stringResource(R.string.shell_search_books_hint)) },
                singleLine = true, shape = RoundedCornerShape(10.dp),
                leadingIcon = { Icon(PeekturnIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { updateQuery("") }) {
                        Icon(PeekturnIcons.Close, stringResource(R.string.library_design_clear_search))
                    }
                })
        }
        if (books.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp)
                    .selectableGroup(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                ShelfFilter.entries.forEach { option ->
                    val selected = filter == option
                    Box(Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp)
                        .selectable(selected = selected, onClick = {
                            filterName = option.name
                            scope.launch { (if (searchOpen) searchScroll else shelfScroll).scrollToItem(0) }
                        }, role = Role.RadioButton), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(option.label), style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth().height(2.dp)
                                .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent))
                        }
                    }
                }
            }
            if (searchOpen) Text(
                androidx.compose.ui.res.pluralStringResource(R.plurals.library_design_book_count, matches.size, matches.size),
                Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = if (searchOpen) searchScroll else shelfScroll,
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            if (books.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text(stringResource(R.string.shell_empty_library), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        ImportSourceMenu(onImportFile, onImportUrl) { openMenu ->
                            Button(onClick = openMenu, modifier = Modifier.heightIn(min = 48.dp), shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = MaterialTheme.colorScheme.background
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp)) {
                                Icon(PeekturnIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.shell_add_book), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                if (focus != null) item(key = "focus-${focus.id}") {
                    Text(stringResource(if (focus.progression >= 1.0) R.string.library_design_read_again else R.string.design_continue_book), style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp))
                    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).clickable(role = Role.Button,
                            onClickLabel = stringResource(R.string.shell_open_book, focus.title)) { onOpen(focus) },
                            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            BookCover(focus, Modifier.width(92.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(focus.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = serif, fontSize = 25.sp, lineHeight = 30.sp),
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(focus.author.ifBlank { stringResource(R.string.shell_unknown_author) },
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(bookProgressText(focus),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        BookActions(focus, onRemove = { deletingId = focus.id }, modifier = Modifier.align(Alignment.Top))
                    }
                }
                if (!searchOpen && shelf.isNotEmpty()) item {
                    if (focus != null) Spacer(Modifier.height(22.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.shell_shelf_heading),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f))

                    }
                }
                if (shelf.isEmpty() && focus == null) item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.shell_no_matching_books), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = {
                            updateQuery("")
                            filterName = ShelfFilter.All.name
                            focusManager.clearFocus()
                            keyboard?.hide()
                        }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.library_design_show_all))
                        }
                    }
                }
                items(shelf, key = { it.id }) { book ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = stringResource(R.string.shell_open_book, book.title)) { onOpen(book) }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            BookCover(book, Modifier.width(54.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(book.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = serif, fontSize = 20.sp), color = MaterialTheme.colorScheme.onSurface)
                                Text(book.author.ifBlank { stringResource(R.string.shell_unknown_author) }, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(bookProgressText(book), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        BookActions(book, onRemove = { deletingId = book.id })
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
    books.firstOrNull { it.id == deletingId }?.let { book ->
        AlertDialog(onDismissRequest = { deletingId = null }, shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.shell_remove_book_title), style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.shell_remove_book_message, book.title),
                Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { deletingId = null; onDelete(book) }, modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.shell_remove)) } },
            dismissButton = { TextButton(onClick = { deletingId = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.shell_keep_book)) } })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportSourceMenu(onImportFile: () -> Unit, onImportUrl: () -> Unit,
    anchor: @Composable (openMenu: () -> Unit) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    anchor { expanded = true }
    if (expanded) ModalBottomSheet(onDismissRequest = { expanded = false },
        containerColor = MaterialTheme.colorScheme.surface) {
        Text(stringResource(R.string.shell_add_book), Modifier.padding(start = 22.dp, bottom = 12.dp),
            style = MaterialTheme.typography.headlineSmall)
        listOf(Triple(R.string.shell_import_from_file, PeekturnIcons.BookOpen, onImportFile),
            Triple(R.string.shell_import_from_url, PeekturnIcons.Contents, onImportUrl)).forEach { (name, icon, action) ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = false; action() }
                .heightIn(min = 62.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(icon, null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(name), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(PeekturnIcons.ChevronRight, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}


@Composable
private fun BookActions(book: Book, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember(book.id) { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)) {
            Icon(PeekturnIcons.More, contentDescription = stringResource(R.string.shell_book_options, book.title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.shell_remove)) }, onClick = { expanded = false; onRemove() })
        }
    }
}

private enum class BookProgressKind { Finished, NotStarted, Reading, Percent }

private data class BookProgress(val kind: BookProgressKind, val percent: Int = 0)

private fun bookProgress(book: Book): BookProgress = when {
    book.progression >= 1.0 -> BookProgress(BookProgressKind.Finished)
    book.lastReadAt <= 0L -> BookProgress(BookProgressKind.NotStarted)
    !book.progression.isFinite() || book.progression < 0.005 -> BookProgress(BookProgressKind.Reading)
    else -> BookProgress(BookProgressKind.Percent,
        (book.progression.takeIf { it.isFinite() }?.coerceIn(0.0, 1.0)?.times(100) ?: 0.0).roundToInt())
}

@Composable
private fun bookProgressText(book: Book): String {
    val progress = bookProgress(book)
    return when (progress.kind) {
        BookProgressKind.Finished -> stringResource(R.string.shell_progress_finished)
        BookProgressKind.NotStarted -> stringResource(R.string.shell_progress_not_started)
        BookProgressKind.Reading -> stringResource(R.string.shell_progress_reading)
        BookProgressKind.Percent -> stringResource(R.string.shell_progress_percent, progress.percent)
    }
}
