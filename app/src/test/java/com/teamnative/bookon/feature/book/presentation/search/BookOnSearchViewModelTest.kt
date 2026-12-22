package com.teamnative.bookon.feature.book.presentation.search

import com.teamnative.bookon.feature.book.domain.SearchBooksUseCase
import com.teamnative.bookon.feature.book.presentation.recovery.RecoveryBookRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookOnSearchViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `검색 중 검색어를 지우면 로딩과 페이지 상태가 초기화된다`() {
        val pending = CompletableDeferred<Unit>()
        val repository =
            RecoveryBookRepository().apply {
                onSearch = { _, _ ->
                    pending.await()
                    error("취소된 검색은 완료되지 않는다")
                }
            }
        val model = BookOnSearchViewModel(SearchBooksUseCase(repository))
        model.search("소설")
        assertFalse(model.uiState.value.hasNext)
        model.search("")
        assertFalse(model.uiState.value.isSearching)
        assertFalse(model.uiState.value.isPagingLoading)
        assertFalse(model.uiState.value.hasNext)
        model.loadNextPage()
        pending.complete(Unit)
        assertFalse(model.uiState.value.isSearching)
    }
}
