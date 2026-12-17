package com.example.data.repository

import android.content.Context
import com.example.data.local.AnnotationEntity
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.CatalogSeeder
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterSearchHit
import com.example.data.local.LibraryDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

data class PassageSearchMatch(
    val bookId: String,
    val bookTitle: String,
    val bookAuthor: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val paragraphIndex: Int,
    val excerpt: String
)

class LibraryRepository(
    private val context: Context,
    private val dao: LibraryDao
) {
    suspend fun ensureSeeded() {
        CatalogSeeder.seedIfEmpty(context, dao)
    }

    fun observeAllBooks(): Flow<List<BookEntity>> = dao.observeAllBooks()

    fun observeBookById(bookId: String): Flow<BookEntity?> = dao.observeBookById(bookId)

    fun observeChaptersForBook(bookId: String): Flow<List<ChapterEntity>> =
        dao.observeChaptersForBook(bookId)

    fun observeBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForBook(bookId)

    fun observeAllBookmarks(): Flow<List<BookmarkEntity>> = dao.observeAllBookmarks()

    fun observeAnnotationsForBook(bookId: String): Flow<List<AnnotationEntity>> =
        dao.observeAnnotationsForBook(bookId)

    fun observeAllAnnotations(): Flow<List<AnnotationEntity>> = dao.observeAllAnnotations()

    fun searchPassages(query: String): Flow<List<ChapterSearchHit>> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return flowOf(emptyList())
        return dao.searchChaptersWithBook(trimmed)
    }

    suspend fun updateReadingProgress(
        bookId: String,
        chapterIndex: Int,
        paragraphIndex: Int,
        progressPercent: Float
    ) {
        dao.updateReadingProgress(
            bookId = bookId,
            chapterIndex = chapterIndex,
            paragraphIndex = paragraphIndex,
            progressPercent = progressPercent.coerceIn(0f, 1f),
            lastOpenedAt = System.currentTimeMillis()
        )
    }

    suspend fun setBookOfflineCached(bookId: String, cached: Boolean) {
        dao.setBookOfflineCached(bookId, cached)
    }

    suspend fun cacheAllBooksOffline() {
        dao.cacheAllBooksOffline()
    }

    suspend fun toggleBookmark(
        bookId: String,
        bookTitle: String,
        chapterIndex: Int,
        chapterTitle: String,
        paragraphIndex: Int,
        snippet: String,
        currentlyBookmarked: Boolean
    ) {
        if (currentlyBookmarked) {
            dao.deleteBookmarkAt(bookId, chapterIndex, paragraphIndex)
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    bookId = bookId,
                    bookTitle = bookTitle,
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                    paragraphIndex = paragraphIndex,
                    snippet = snippet.take(160)
                )
            )
        }
    }

    suspend fun deleteBookmarkById(id: Long) {
        dao.deleteBookmarkById(id)
    }

    suspend fun toggleHighlight(
        bookId: String,
        bookTitle: String,
        chapterIndex: Int,
        chapterTitle: String,
        paragraphIndex: Int,
        quotedText: String
    ) {
        val existing = dao.getAnnotationAt(bookId, chapterIndex, paragraphIndex)
        if (existing == null) {
            dao.upsertAnnotation(
                AnnotationEntity(
                    bookId = bookId,
                    bookTitle = bookTitle,
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                    paragraphIndex = paragraphIndex,
                    quotedText = quotedText,
                    noteText = "",
                    isHighlighted = true
                )
            )
        } else {
            val nextHighlighted = !existing.isHighlighted
            if (!nextHighlighted && existing.noteText.isBlank()) {
                dao.deleteAnnotationById(existing.id)
            } else {
                dao.upsertAnnotation(
                    existing.copy(
                        isHighlighted = nextHighlighted,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun saveNote(
        bookId: String,
        bookTitle: String,
        chapterIndex: Int,
        chapterTitle: String,
        paragraphIndex: Int,
        quotedText: String,
        noteText: String
    ) {
        val trimmedNote = noteText.trim()
        val existing = dao.getAnnotationAt(bookId, chapterIndex, paragraphIndex)
        if (existing == null) {
            if (trimmedNote.isNotEmpty()) {
                dao.upsertAnnotation(
                    AnnotationEntity(
                        bookId = bookId,
                        bookTitle = bookTitle,
                        chapterIndex = chapterIndex,
                        chapterTitle = chapterTitle,
                        paragraphIndex = paragraphIndex,
                        quotedText = quotedText,
                        noteText = trimmedNote,
                        isHighlighted = true
                    )
                )
            }
        } else if (trimmedNote.isEmpty() && !existing.isHighlighted) {
            dao.deleteAnnotationById(existing.id)
        } else {
            dao.upsertAnnotation(
                existing.copy(
                    noteText = trimmedNote,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteAnnotationById(id: Long) {
        dao.deleteAnnotationById(id)
    }

    companion object {
        fun extractMatchingParagraphs(
            hits: List<ChapterSearchHit>,
            query: String
        ): List<PassageSearchMatch> {
            val needle = query.trim().lowercase()
            if (needle.length < 2) return emptyList()
            val results = mutableListOf<PassageSearchMatch>()
            for (hit in hits) {
                val paragraphs = hit.content.split("\n\n")
                paragraphs.forEachIndexed { idx, para ->
                    if (para.lowercase().contains(needle)) {
                        results += PassageSearchMatch(
                            bookId = hit.bookId,
                            bookTitle = hit.bookTitle,
                            bookAuthor = hit.bookAuthor,
                            chapterIndex = hit.chapterIndex,
                            chapterTitle = hit.chapterTitle,
                            paragraphIndex = idx,
                            excerpt = para
                        )
                    }
                }
            }
            return results.take(30)
        }
    }
}
