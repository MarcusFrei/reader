package com.example.bookreader.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bookreader.core.library.FilterOpt
import com.example.bookreader.core.library.SortOpt
import com.example.bookreader.data.db.BookEntity
import com.example.bookreader.di.AppContainer
import com.example.bookreader.ui.common.VMFactory
import com.example.bookreader.ui.common.label
import com.example.bookreader.ui.library.components.AboutDialog
import com.example.bookreader.ui.library.components.BookCard
import com.example.bookreader.ui.library.components.BookMenuDialog
import com.example.bookreader.ui.library.components.ContinueCard
import com.example.bookreader.ui.reader.settings.AdvancedSettingsDialog
import com.example.bookreader.ui.reader.settings.SettingsSheet
import com.example.bookreader.ui.theme.OrnamentDivider
import com.example.bookreader.ui.theme.ParchmentBox

/** Экран библиотеки: заголовок, поиск, фильтры, «Продолжить чтение» и сетка книг. */
@Composable
fun LibraryScreen(container: AppContainer, onOpenBook: (Long) -> Unit) {
    val vm: LibraryViewModel = viewModel(
        factory = VMFactory {
            LibraryViewModel(container.books, container.importer, container.settings, container.appScope)
        }
    )
    val state by vm.uiState.collectAsState()
    val readerSettings by vm.settings.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var menuBook by remember { mutableStateOf<BookEntity?>(null) }
    var showAbout by remember { mutableStateOf(false) }
    var settingsDialog by remember { mutableStateOf<LibrarySettingsDialog?>(null) }

    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.import(uris)
    }

    ParchmentBox(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                LibraryHeader(
                    sort = state.sort,
                    onSortChange = vm::onSortChange,
                    onSettings = { settingsDialog = LibrarySettingsDialog.SETTINGS },
                    onAbout = { showAbout = true }
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Добавить") }
                )
            }
        ) { padding ->
            Column(Modifier.padding(padding)) {
                SearchField(state.query, vm::onQueryChange)
                FilterChips(state.filter, vm::onFilterChange)
                state.lastRead?.let { book ->
                    if (state.query.isBlank()) ContinueCard(book) { onOpenBook(book.id) }
                }
                if (state.books.isEmpty()) {
                    EmptyShelf()
                } else {
                    BookGrid(state.books, onOpenBook, onLongClick = { menuBook = it })
                }
            }
        }
    }

    menuBook?.let { book -> BookMenuDialog(book, vm) { menuBook = null } }
    if (showAbout) AboutDialog { showAbout = false }

    when (settingsDialog) {
        LibrarySettingsDialog.SETTINGS -> SettingsSheet(
            settings = readerSettings,
            readerOnly = null, // из библиотеки меняются общие настройки всех книг
            onDismiss = { settingsDialog = null },
            onChange = { change -> vm.updateSettings(change) },
            onOpenAdvanced = { settingsDialog = LibrarySettingsDialog.ADVANCED }
        )
        LibrarySettingsDialog.ADVANCED -> AdvancedSettingsDialog(
            settings = readerSettings,
            onChange = { change -> vm.updateSettings(change) },
            onDismiss = { settingsDialog = LibrarySettingsDialog.SETTINGS }
        )
        null -> Unit
    }
}

private enum class LibrarySettingsDialog { SETTINGS, ADVANCED }

@Composable
private fun LibraryHeader(
    sort: SortOpt,
    onSortChange: (SortOpt) -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    Column(Modifier.statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Читалка", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text("книжная палата", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
            }
            Box {
                TextButton(onClick = { sortMenuOpen = true }) { Text(sort.label) }
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    SortOpt.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = { onSortChange(option); sortMenuOpen = false }
                        )
                    }
                }
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Настройки", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onAbout) {
                Icon(Icons.Filled.Info, contentDescription = "О программе", tint = MaterialTheme.colorScheme.outline)
            }
        }
        OrnamentDivider(Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        singleLine = true,
        placeholder = { Text("Поиск по названию и автору") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
    )
}

@Composable
private fun FilterChips(selected: FilterOpt, onSelect: (FilterOpt) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(FilterOpt.entries) { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(option.label) })
        }
    }
}

@Composable
private fun BookGrid(books: List<BookEntity>, onOpen: (Long) -> Unit, onLongClick: (BookEntity) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(112.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(books, key = { it.id }) { book ->
            BookCard(book, onClick = { onOpen(book.id) }, onLongClick = { onLongClick(book) })
        }
    }
}

@Composable
private fun EmptyShelf() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            OrnamentDivider(Modifier.width(160.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                "Полки пока пусты.\nНажмите «Добавить» и выберите книги: EPUB, FB2, TXT\nили архивы ZIP, 7z, RAR.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(12.dp))
            OrnamentDivider(Modifier.width(160.dp))
        }
    }
}
