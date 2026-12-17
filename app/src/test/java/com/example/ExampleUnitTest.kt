package com.example

import com.example.data.local.ChapterSearchHit
import com.example.data.repository.LibraryRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun extractMatchingParagraphs_findsCaseInsensitiveMatchesWithIndex() {
        val hit = ChapterSearchHit(
            chapterId = "meditations_ch_0",
            bookId = "meditations",
            bookTitle = "Meditations",
            bookAuthor = "Marcus Aurelius",
            chapterIndex = 0,
            chapterTitle = "Book I",
            content = "First paragraph about discipline.\n\nSecond paragraph about Reason and calm.\n\nThird paragraph."
        )

        val matches = LibraryRepository.extractMatchingParagraphs(listOf(hit), "reason")

        assertEquals(1, matches.size)
        assertEquals(1, matches.first().paragraphIndex)
        assertEquals("meditations", matches.first().bookId)
    }
}
