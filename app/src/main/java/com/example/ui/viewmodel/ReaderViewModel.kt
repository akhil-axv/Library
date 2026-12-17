package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AnnotationEntity
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.repository.LibraryRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ReaderFontFamily
import com.example.data.repository.ReaderPreferences
import com.example.data.repository.ReaderSurfaceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InBookSearchMatch(
    val chapterIndex: Int,
    val chapterTitle: String,
    val paragraphIndex: Int,
    val snippet: String
)

data class ReaderScrollTarget(
    val paragraphIndex: Int,
    val nonce: Long
)

data class ReaderUiState(
    val book: BookEntity? = null,
    val chapters: List<ChapterEntity> = emptyList(),
    val currentChapterIndex: Int = 0,
    val currentParagraphs: List<String> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val annotations: List<AnnotationEntity> = emptyList(),
    val preferences: ReaderPreferences = ReaderPreferences(),
    val isChromeVisible: Boolean = true,
    val inBookSearchQuery: String = "",
    val inBookSearchMatches: List<InBookSearchMatch> = emptyList(),
    val scrollTarget: ReaderScrollTarget? = null,
    val activeHighlightQuery: String = ""
) {
    val currentChapter: ChapterEntity?
        get() = chapters.getOrNull(currentChapterIndex)
}

class ReaderViewModel(
    private val bookId: String,
    initialChapterIndex: Int?,
    initialParagraphIndex: Int?,
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _currentChapterIndex = MutableStateFlow(initialChapterIndex ?: -1)
    private val _isChromeVisible = MutableStateFlow(true)
    private val _inBookSearchQuery = MutableStateFlow("")
    private val _activeHighlightQuery = MutableStateFlow("")
    private val _scrollTarget = MutableStateFlow(
        if (initialParagraphIndex != null && initialParagraphIndex > 0) {
            ReaderScrollTarget(initialParagraphIndex, System.nanoTime())
        } else null
    )
    private var initialPositionApplied = initialChapterIndex != null

    private data class ReaderControlsState(
        val chapterIndex: Int,
        val chromeVisible: Boolean,
        val searchQuery: String,
        val scrollTarget: ReaderScrollTarget?,
        val activeHighlightQuery: String
    )

    private val controlsFlow = combine(
        _currentChapterIndex,
        _isChromeVisible,
        _inBookSearchQuery,
        _scrollTarget,
        _activeHighlightQuery
    ) { chapterIdx, chromeVisible, searchQuery, scrollTarget, highlightQuery ->
        ReaderControlsState(
            chapterIndex = chapterIdx,
            chromeVisible = chromeVisible,
            searchQuery = searchQuery,
            scrollTarget = scrollTarget,
            activeHighlightQuery = highlightQuery
        )
    }

    private data class BookContentBundle(
        val book: BookEntity?,
        val chapters: List<ChapterEntity>,
        val bookmarks: List<BookmarkEntity>,
        val annotations: List<AnnotationEntity>,
        val preferences: ReaderPreferences
    )

    private val contentBundleFlow = combine(
        libraryRepository.observeBookById(bookId),
        libraryRepository.observeChaptersForBook(bookId),
        libraryRepository.observeBookmarksForBook(bookId),
        libraryRepository.observeAnnotationsForBook(bookId),
        preferencesRepository.preferencesFlow
    ) { book, chapters, bookmarks, annotations, prefs ->
        BookContentBundle(book, chapters, bookmarks, annotations, prefs)
    }

    val uiState: StateFlow<ReaderUiState> = combine(
        contentBundleFlow,
        controlsFlow
    ) { bundle, controls ->
        val book = bundle.book
        val chapters = bundle.chapters
        val resolvedChapterIndex = when {
            chapters.isEmpty() -> 0
            controls.chapterIndex in chapters.indices -> controls.chapterIndex
            !initialPositionApplied && book != null -> {
                initialPositionApplied = true
                val savedChapter = book.lastChapterIndex.coerceIn(0, chapters.lastIndex)
                _currentChapterIndex.value = savedChapter
                if (book.lastParagraphIndex > 0 && _scrollTarget.value == null) {
                    _scrollTarget.value = ReaderScrollTarget(book.lastParagraphIndex, System.nanoTime())
                }
                savedChapter
            }
            else -> 0
        }

        val currentParagraphs = chapters.getOrNull(resolvedChapterIndex)
            ?.content
            ?.split("\n\n")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val needle = controls.searchQuery.trim().lowercase()
        val matches = if (needle.length < 2) {
            emptyList()
        } else {
            buildList {
                chapters.forEach { chapter ->
                    val paras = chapter.content.split("\n\n")
                    paras.forEachIndexed { pIdx, para ->
                        if (para.lowercase().contains(needle)) {
                            add(
                                InBookSearchMatch(
                                    chapterIndex = chapter.chapterIndex,
                                    chapterTitle = chapter.title,
                                    paragraphIndex = pIdx,
                                    snippet = para
                                )
                            )
                        }
                    }
                }
            }.take(40)
        }

        ReaderUiState(
            book = book,
            chapters = chapters,
            currentChapterIndex = resolvedChapterIndex,
            currentParagraphs = currentParagraphs,
            bookmarks = bundle.bookmarks,
            annotations = bundle.annotations,
            preferences = bundle.preferences,
            isChromeVisible = controls.chromeVisible,
            inBookSearchQuery = controls.searchQuery,
            inBookSearchMatches = matches,
            scrollTarget = controls.scrollTarget,
            activeHighlightQuery = controls.activeHighlightQuery
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReaderUiState()
    )

    fun toggleChrome() {
        _isChromeVisible.update { !it }
    }

    fun selectChapter(chapterIndex: Int, paragraphIndex: Int = 0) {
        val totalChapters = uiState.value.chapters.size
        if (totalChapters == 0) return
        val clamped = chapterIndex.coerceIn(0, totalChapters - 1)
        initialPositionApplied = true
        _currentChapterIndex.value = clamped
        _scrollTarget.value = ReaderScrollTarget(paragraphIndex, System.nanoTime())
        saveProgress(clamped, paragraphIndex)
    }

    fun onVisibleParagraphChanged(paragraphIndex: Int) {
        val state = uiState.value
        if (state.chapters.isEmpty()) return
        saveProgress(state.currentChapterIndex, paragraphIndex)
    }

    private fun saveProgress(chapterIndex: Int, paragraphIndex: Int) {
        val state = uiState.value
        val totalChapters = state.chapters.size.coerceAtLeast(1)
        val paraCount = state.currentParagraphs.size.coerceAtLeast(1)
        val chapterFraction = (paragraphIndex + 1).toFloat() / paraCount.toFloat()
        val overallProgress = ((chapterIndex + chapterFraction.coerceIn(0f, 1f)) / totalChapters.toFloat())
            .coerceIn(0f, 1f)

        viewModelScope.launch {
            libraryRepository.updateReadingProgress(
                bookId = bookId,
                chapterIndex = chapterIndex,
                paragraphIndex = paragraphIndex,
                progressPercent = overallProgress
            )
        }
    }

    fun onInBookSearchChange(query: String) {
        _inBookSearchQuery.value = query
        if (query.trim().length >= 2) {
            _activeHighlightQuery.value = query.trim()
        } else {
            _activeHighlightQuery.value = ""
        }
    }

    fun clearActiveHighlightQuery() {
        _activeHighlightQuery.value = ""
    }

    fun jumpToSearchMatch(match: InBookSearchMatch) {
        initialPositionApplied = true
        _activeHighlightQuery.value = _inBookSearchQuery.value.trim()
        _currentChapterIndex.value = match.chapterIndex
        _scrollTarget.value = ReaderScrollTarget(match.paragraphIndex, System.nanoTime())
        saveProgress(match.chapterIndex, match.paragraphIndex)
    }

    fun consumeScrollTarget() {
        _scrollTarget.value = null
    }

    fun toggleBookmark(paragraphIndex: Int, snippet: String) {
        val state = uiState.value
        val book = state.book ?: return
        val chapter = state.currentChapter ?: return
        val exists = state.bookmarks.any {
            it.chapterIndex == chapter.chapterIndex && it.paragraphIndex == paragraphIndex
        }
        viewModelScope.launch {
            libraryRepository.toggleBookmark(
                bookId = book.id,
                bookTitle = book.title,
                chapterIndex = chapter.chapterIndex,
                chapterTitle = chapter.title,
                paragraphIndex = paragraphIndex,
                snippet = snippet,
                currentlyBookmarked = exists
            )
        }
    }

    fun toggleHighlight(paragraphIndex: Int, quotedText: String) {
        val state = uiState.value
        val book = state.book ?: return
        val chapter = state.currentChapter ?: return
        viewModelScope.launch {
            libraryRepository.toggleHighlight(
                bookId = book.id,
                bookTitle = book.title,
                chapterIndex = chapter.chapterIndex,
                chapterTitle = chapter.title,
                paragraphIndex = paragraphIndex,
                quotedText = quotedText
            )
        }
    }

    fun saveNote(paragraphIndex: Int, quotedText: String, noteText: String) {
        val state = uiState.value
        val book = state.book ?: return
        val chapter = state.currentChapter ?: return
        viewModelScope.launch {
            libraryRepository.saveNote(
                bookId = book.id,
                bookTitle = book.title,
                chapterIndex = chapter.chapterIndex,
                chapterTitle = chapter.title,
                paragraphIndex = paragraphIndex,
                quotedText = quotedText,
                noteText = noteText
            )
        }
    }

    fun setReaderSurface(mode: ReaderSurfaceMode) {
        viewModelScope.launch { preferencesRepository.setReaderSurfaceMode(mode) }
    }

    fun setFontFamily(family: ReaderFontFamily) {
        viewModelScope.launch { preferencesRepository.setFontFamily(family) }
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setFontSize(sizeSp) }
    }

    fun setLineHeight(multiplier: Float) {
        viewModelScope.launch { preferencesRepository.setLineHeight(multiplier) }
    }

    fun setOfflineCached(cached: Boolean) {
        viewModelScope.launch { libraryRepository.setBookOfflineCached(bookId, cached) }
    }

    class Factory(
        private val bookId: String,
        private val initialChapterIndex: Int?,
        private val initialParagraphIndex: Int?,
        private val libraryRepository: LibraryRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReaderViewModel(
                bookId = bookId,
                initialChapterIndex = initialChapterIndex,
                initialParagraphIndex = initialParagraphIndex,
                libraryRepository = libraryRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
