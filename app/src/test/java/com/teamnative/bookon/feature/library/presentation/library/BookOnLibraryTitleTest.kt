package com.teamnative.bookon.feature.library.presentation.library

import com.teamnative.bookon.R
import org.junit.Assert.assertEquals
import org.junit.Test

class BookOnLibraryTitleTest {
    @Test
    fun `인기 목적지 제목은 선택된 정렬에 맞게 변경된다`() {
        assertEquals(R.string.popular_books_school, libraryTitleResource(true, false))
        assertEquals(R.string.new_books_recent, libraryTitleResource(true, true))
        assertEquals(R.string.nav_library, libraryTitleResource(false, true))
    }
}
