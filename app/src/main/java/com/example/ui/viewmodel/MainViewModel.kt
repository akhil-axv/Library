package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AnnotationEntity
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.repository.AppThemeMode
import com.example.data.repository.LibraryRepository
import com.example.data.repository.PassageSearchMatch
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ReaderPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val isLoading: Boolean = true,
    val allBooks: List<BookEntity> = emptyList(),
    val filteredBooks: List<BookEntity> = emptyList(),
    val currentReadingBook: BookEntity? = null,
    val genres: List<String> = listOf("All"),
    val selectedGenre: String = "All",
    val searchQuery: String = "",
    val passageMatches: List<PassageSearchMatch> = emptyList(),
    val offlineCachedCount: Int = 0,
    val totalBookCount: Int = 0
)

data class NotesUiState(
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val annotations: List<AnnotationEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: NotesFilter = NotesFilter.ALL
)

enum class NotesFilter(val label: String) {
    ALL("All"),
    BOOKMARKS("Bookmarks"),
    HIGHLIGHTS("Highlights"),
    NOTES("Notes")
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedGenre = MutableStateFlow("All")
    private val _notesSearchQuery = MutableStateFlow("")
    private val _notesFilter = MutableStateFlow(NotesFilter.ALL)

    val preferences: StateFlow<ReaderPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReaderPreferences()
        )

    private val passageMatchesFlow = _searchQuery.flatMapLatest { query ->
        libraryRepository.searchPassages(query).map { hits ->
            LibraryRepository.extractMatchingParagraphs(hits, query)
        }
    }

    val libraryUiState: StateFlow<LibraryUiState> = combine(
        libraryRepository.observeAllBooks(),
        _searchQuery,
        _selectedGenre,
        passageMatchesFlow
    ) { books, query, genre, passages ->
        val genres = listOf("All") + books.map { it.genre }.distinct().sorted()
        val trimmed = query.trim().lowercase()

        val filtered = books.filter { book ->
            val matchesGenre = genre == "All" || book.genre == genre
            val matchesQuery = trimmed.isEmpty() ||
                book.title.lowercase().contains(trimmed) ||
                book.author.lowercase().contains(trimmed) ||
                book.genre.lowercase().contains(trimmed) ||
                book.synopsis.lowercase().contains(trimmed)
            matchesGenre && matchesQuery
        }

        val currentBook = books
            .filter { it.lastOpenedAt > 0L || it.progressPercent > 0f }
            .maxByOrNull { it.lastOpenedAt }
            ?: books.firstOrNull()

        LibraryUiState(
            isLoading = books.isEmpty(),
            allBooks = books,
            filteredBooks = filtered,
            currentReadingBook = currentBook,
            genres = genres,
            selectedGenre = genre,
            searchQuery = query,
            passageMatches = passages,
            offlineCachedCount = books.count { it.isOfflineCached },
            totalBookCount = books.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    val notesUiState: StateFlow<NotesUiState> = combine(
        libraryRepository.observeAllBookmarks(),
        libraryRepository.observeAllAnnotations(),
        _notesSearchQuery,
        _notesFilter
    ) { bookmarks, annotations, query, filter ->
        val q = query.trim().lowercase()
        val filteredBookmarks = if (q.isEmpty()) bookmarks else bookmarks.filter {
            it.bookTitle.lowercase().contains(q) ||
                it.chapterTitle.lowercase().contains(q) ||
                it.snippet.lowercase().contains(q)
        }
        val filteredAnnotations = if (q.isEmpty()) annotations else annotations.filter {
            it.bookTitle.lowercase().contains(q) ||
                it.chapterTitle.lowercase().contains(q) ||
                it.quotedText.lowercase().contains(q) ||
                it.noteText.lowercase().contains(q)
        }
        NotesUiState(
            bookmarks = filteredBookmarks,
            annotations = filteredAnnotations,
            searchQuery = query,
            selectedFilter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NotesUiState()
    )

    init {
        viewModelScope.launch {
            libraryRepository.ensureSeeded()
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onGenreSelected(genre: String) {
        _selectedGenre.value = genre
    }

    fun onNotesSearchQueryChange(query: String) {
        _notesSearchQuery.value = query
    }

    fun onNotesFilterSelected(filter: NotesFilter) {
        _notesFilter.value = filter
    }

    fun toggleLightDarkMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAppThemeMode(
                if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
            )
        }
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setAppThemeMode(mode)
        }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setOfflineMode(enabled)
        }
    }

    fun toggleBookOfflineCached(bookId: String, cached: Boolean) {
        viewModelScope.launch {
            libraryRepository.setBookOfflineCached(bookId, cached)
        }
    }

    fun cacheAllBooksOffline() {
        viewModelScope.launch {
            libraryRepository.cacheAllBooksOffline()
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            libraryRepository.deleteBookmarkById(id)
        }
    }

    fun deleteAnnotation(id: Long) {
        viewModelScope.launch {
            libraryRepository.deleteAnnotationById(id)
        }
    }

    fun updateAnnotationNote(annotation: AnnotationEntity, newNote: String) {
        viewModelScope.launch {
            libraryRepository.saveNote(
                bookId = annotation.bookId,
                bookTitle = annotation.bookTitle,
                chapterIndex = annotation.chapterIndex,
                chapterTitle = annotation.chapterTitle,
                paragraphIndex = annotation.paragraphIndex,
                quotedText = annotation.quotedText,
                noteText = newNote
            )
        }
    }

    class Factory(
        private val libraryRepository: LibraryRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(libraryRepository, preferencesRepository) as T
        }
    }
}
