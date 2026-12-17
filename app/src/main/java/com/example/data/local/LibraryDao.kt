package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ChapterSearchHit(
    val chapterId: String,
    val bookId: String,
    val bookTitle: String,
    val bookAuthor: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val content: String
)

@Dao
interface LibraryDao {

    @Query("SELECT COUNT(*) FROM books")
    suspend fun getBookCount(): Int

    @Query("SELECT * FROM books ORDER BY lastOpenedAt DESC, title ASC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBookById(bookId: String): Flow<BookEntity?>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY chapterIndex ASC")
    fun observeChaptersForBook(bookId: String): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY chapterIndex ASC")
    suspend fun getChaptersForBookOnce(bookId: String): List<ChapterEntity>

    @Query(
        """
        SELECT 
            c.id AS chapterId,
            c.bookId AS bookId,
            b.title AS bookTitle,
            b.author AS bookAuthor,
            c.chapterIndex AS chapterIndex,
            c.title AS chapterTitle,
            c.content AS content
        FROM chapters c
        INNER JOIN books b ON c.bookId = b.id
        WHERE c.content LIKE '%' || :query || '%'
           OR c.title LIKE '%' || :query || '%'
        ORDER BY b.title ASC, c.chapterIndex ASC
        LIMIT 40
        """
    )
    fun searchChaptersWithBook(query: String): Flow<List<ChapterSearchHit>>

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY chapterIndex ASC, paragraphIndex ASC")
    fun observeBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM annotations WHERE bookId = :bookId ORDER BY chapterIndex ASC, paragraphIndex ASC")
    fun observeAnnotationsForBook(bookId: String): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations ORDER BY updatedAt DESC")
    fun observeAllAnnotations(): Flow<List<AnnotationEntity>>

    @Query(
        """
        SELECT * FROM annotations
        WHERE bookId = :bookId AND chapterIndex = :chapterIndex AND paragraphIndex = :paragraphIndex
        LIMIT 1
        """
    )
    suspend fun getAnnotationAt(
        bookId: String,
        chapterIndex: Int,
        paragraphIndex: Int
    ): AnnotationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Query(
        """
        UPDATE books
        SET lastChapterIndex = :chapterIndex,
            lastParagraphIndex = :paragraphIndex,
            progressPercent = :progressPercent,
            lastOpenedAt = :lastOpenedAt
        WHERE id = :bookId
        """
    )
    suspend fun updateReadingProgress(
        bookId: String,
        chapterIndex: Int,
        paragraphIndex: Int,
        progressPercent: Float,
        lastOpenedAt: Long
    )

    @Query("UPDATE books SET isOfflineCached = :cached WHERE id = :bookId")
    suspend fun setBookOfflineCached(bookId: String, cached: Boolean)

    @Query("UPDATE books SET isOfflineCached = 1")
    suspend fun cacheAllBooksOffline()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query(
        """
        DELETE FROM bookmarks
        WHERE bookId = :bookId AND chapterIndex = :chapterIndex AND paragraphIndex = :paragraphIndex
        """
    )
    suspend fun deleteBookmarkAt(bookId: String, chapterIndex: Int, paragraphIndex: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnotation(annotation: AnnotationEntity)

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun deleteAnnotationById(id: Long)
}
