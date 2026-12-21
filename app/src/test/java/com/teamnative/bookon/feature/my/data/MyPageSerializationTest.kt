package com.teamnative.bookon.feature.my.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MyPageSerializationTest {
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
