package com.teamnative.bookon.navigation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookOnBookDetailDestinationTest {
    @Test
    fun `상세 탐색 키는 검색 세션과 표지를 직렬화 후 복원한다`() {
        val destination: BookOnDestination =
            BookOnDestination.BookDetail(
                bookId = 42,
                searchSessionId = "search-session",
                coverImageUrl = "https://example.com/cover.jpg",
            )
        val encoded = Json.encodeToString(destination)
        val restored = Json.decodeFromString<BookOnDestination>(encoded)

        assertEquals(destination, restored)
    }

    @Test
    fun `표지가 없는 이전 상세 탐색 키를 복원한다`() {
        val destination: BookOnDestination = BookOnDestination.BookDetail(42, "search-session")
        val encoded = Json.parseToJsonElement(Json.encodeToString(destination)).jsonObject
        val previousJson = JsonObject(encoded - "coverImageUrl").toString()
        val restored =
            Json.decodeFromString<BookOnDestination>(previousJson) as BookOnDestination.BookDetail

        assertEquals(42L, restored.bookId)
        assertEquals("search-session", restored.searchSessionId)
        assertNull(restored.coverImageUrl)
    }
}
