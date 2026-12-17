package com.example.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

object CatalogSeeder {
    suspend fun seedIfEmpty(context: Context, dao: LibraryDao) = withContext(Dispatchers.IO) {
        if (dao.getBookCount() > 0) return@withContext

        val jsonText = context.assets.open("classic_books.json")
            .bufferedReader()
            .use { it.readText() }

        val rootArray = JSONArray(jsonText)
        val books = mutableListOf<BookEntity>()
        val chapters = mutableListOf<ChapterEntity>()

        for (i in 0 until rootArray.length()) {
            val bookObj = rootArray.getJSONObject(i)
            val bookId = bookObj.getString("id")
            val chaptersArray = bookObj.getJSONArray("chapters")

            books += BookEntity(
                id = bookId,
                title = bookObj.getString("title"),
                author = bookObj.getString("author"),
                genre = bookObj.getString("genre"),
                yearLabel = bookObj.getString("yearLabel"),
                synopsis = bookObj.getString("synopsis"),
                coverKey = bookObj.getString("coverKey"),
                readMinutes = bookObj.getInt("readMinutes"),
                totalChapters = chaptersArray.length(),
                isOfflineCached = true,
                lastChapterIndex = 0,
                lastParagraphIndex = 0,
                progressPercent = 0f,
                lastOpenedAt = 0L
            )

            for (c in 0 until chaptersArray.length()) {
                val chapterObj = chaptersArray.getJSONObject(c)
                val paragraphsArray = chapterObj.getJSONArray("paragraphs")
                val paragraphList = buildList {
                    for (p in 0 until paragraphsArray.length()) {
                        add(paragraphsArray.getString(p))
                    }
                }
                chapters += ChapterEntity(
                    id = "${bookId}_ch_$c",
                    bookId = bookId,
                    chapterIndex = c,
                    title = chapterObj.getString("title"),
                    content = paragraphList.joinToString(separator = "\n\n")
                )
            }
        }

        dao.insertBooks(books)
        dao.insertChapters(chapters)
    }
}
