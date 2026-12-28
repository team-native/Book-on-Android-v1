package com.teamnative.bookon.feature.my.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MyPageSerializationTest {
    @Test
    fun `대출과 즐겨찾기 표지는 누락을 허용하고 응답 주소를 읽는다`() {
        val json = Json { ignoreUnknownKeys = true }
        val loan =
            json.decodeFromString<LoanHistoryDto>(
                """{"loanId":1,"bookId":2,"title":"책","status":"BORROWED","coverImageUrl":"https://example.com/loan.jpg"}""",
            )
        val favorite =
            json.decodeFromString<FavoriteBookDto>(
                """{"bookId":2,"title":"책","author":"저자","libraryNumber":"813","availableQuantity":1,"loanAvailable":true,"favoritedAt":"2026-12-01"}""",
            )
        assertEquals("https://example.com/loan.jpg", loan.coverImageUrl)
        assertNull(favorite.coverImageUrl)
    }

    @Test
    fun `DLS current loans with string ids do not prevent profile decoding`() {
        val response =
            """
            {"user":{"userId":1,"email":"test@example.org","name":"test","department":"test","gender":"X"},
            "loanSummary":{"currentLoanCount":1,"overdueCount":0},
            "currentLoans":[{"loanId":"dls-key","bookId":null,"dueDate":null,"dDay":null}],
            "notificationSettings":{"dueDateReminder":true,"newBookReminder":false,"noticeReminder":false}}
            """.trimIndent()
        val profile = Json { ignoreUnknownKeys = true }.decodeFromString<MyPageDto>(response)
        assertEquals(1, profile.loanSummary.currentLoanCount)
        assertNull(profile.loanSummary.totalLoanCount)
    }
}
