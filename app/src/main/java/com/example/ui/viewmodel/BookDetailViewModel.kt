package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AnnotationEntity
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.repository.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BookDetailUiState(
    val book: BookEntity? = null,
    val chapters: List<ChapterEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val annotations: List<AnnotationEntity> = emptyList()
)

class BookDetailViewModel(
    private val bookId: String,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    val uiState: StateFlow<BookDetailUiState> = combine(
        libraryRepository.observeBookById(bookId),
        libraryRepository.observeChaptersForBook(bookId),
        libraryRepository.observeBookmarksForBook(bookId),
        libraryRepository.observeAnnotationsForBook(bookId)
    ) { book, chapters, bookmarks, annotations ->
        BookDetailUiState(
            book = book,
            chapters = chapters,
            bookmarks = bookmarks,
            annotations = annotations
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BookDetailUiState()
    )

    fun setOfflineCached(cached: Boolean) {
        viewModelScope.launch {
            libraryRepository.setBookOfflineCached(bookId, cached)
        }
    }

    class Factory(
        private val bookId: String,
        private val libraryRepository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BookDetailViewModel(bookId, libraryRepository) as T
        }
    }
}
