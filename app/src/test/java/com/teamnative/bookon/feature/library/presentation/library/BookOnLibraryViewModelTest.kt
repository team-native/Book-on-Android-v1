package com.teamnative.bookon.feature.library.presentation.library

import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.Book
import com.teamnative.bookon.feature.book.domain.BookCategory
import com.teamnative.bookon.feature.book.domain.BookPage
import com.teamnative.bookon.feature.book.domain.BookRepository
import com.teamnative.bookon.feature.book.domain.BookSort
import com.teamnative.bookon.feature.book.domain.GetBookCategoriesUseCase
import com.teamnative.bookon.feature.book.domain.GetBooksUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookOnLibraryViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `정렬 요청 실패 시 이전 목록을 새 정렬 결과로 표시하지 않는다`() =
        runTest {
            val repository = LibraryRepository()
            repository.initialPage = bookPage(9)
            val viewModel = BookOnLibraryViewModel(GetBooksUseCase(repository), GetBookCategoriesUseCase(repository))
            val pending = CompletableDeferred<NetworkResult<BookPage>>()
            repository.pendingBooks = pending
            viewModel.onEvent(BookOnLibraryScreenEvent.SortClicked(1))
            assertEquals(
                emptyList<Long>(),
                viewModel.uiState.value.books
                    .map { it.id },
            )
            pending.complete(NetworkResult.Failure(NetworkError.Network(IllegalStateException())))
            assertEquals(
                emptyList<Long>(),
                viewModel.uiState.value.books
                    .map { it.id },
            )
            assertEquals(false, viewModel.uiState.value.isRefreshing)
            assertEquals(
                true,
                viewModel.uiState.value.sortOptions[1]
                    .selected,
            )
        }

    @Test
    fun `늦게 도착한 이전 정렬 결과는 새 정렬을 덮지 않는다`() =
        runTest {
            val repository = LibraryRepository()
            val viewModel = BookOnLibraryViewModel(GetBooksUseCase(repository), GetBookCategoriesUseCase(repository))
            val oldRequest = CompletableDeferred<NetworkResult<BookPage>>()
            val newRequest = CompletableDeferred<NetworkResult<BookPage>>()
            repository.pendingBooks = oldRequest
            viewModel.onEvent(BookOnLibraryScreenEvent.SortClicked(1))
            repository.pendingBooks = newRequest
            viewModel.onEvent(BookOnLibraryScreenEvent.SortClicked(0))
            newRequest.complete(NetworkResult.Success(bookPage(2)))
            oldRequest.complete(NetworkResult.Success(bookPage(1)))
            assertEquals(
                listOf(2L),
                viewModel.uiState.value.books
                    .map { it.id },
            )
            assertEquals(
                true,
                viewModel.uiState.value.sortOptions[0]
                    .selected,
            )
        }

    @Test
    fun `정렬 전환은 서버 응답 전에도 선택을 반영한다`() =
        runTest {
            val repository = LibraryRepository()
            val viewModel = BookOnLibraryViewModel(GetBooksUseCase(repository), GetBookCategoriesUseCase(repository))
            repository.pendingBooks = CompletableDeferred()

            viewModel.onEvent(BookOnLibraryScreenEvent.SortClicked(1))

            assertEquals(
                true,
                viewModel.uiState.value.sortOptions[1]
                    .selected,
            )
            repository.pendingBooks?.complete(
                NetworkResult.Success(BookPage(items = emptyList(), page = 1, hasNext = false, totalCount = 0)),
            )
        }

    @Test
    fun `서버 카테고리 code를 도서 목록 요청에 전달한다`() =
        runTest {
            val repository = LibraryRepository()
            val viewModel =
                BookOnLibraryViewModel(
                    getBooks = GetBooksUseCase(repository),
                    getBookCategories = GetBookCategoriesUseCase(repository),
                )

            viewModel.onEvent(BookOnLibraryScreenEvent.CategoryClicked("NOVEL"))

            assertEquals(listOf(null, "NOVEL"), repository.requestedCategoryCodes)
            assertEquals(
                "NOVEL",
                viewModel.uiState.value.categories[1]
                    .code,
            )
            assertEquals(
                true,
                viewModel.uiState.value.categories[1]
                    .selected,
            )
        }
}

private fun bookPage(id: Long) =
    BookPage(
        items = listOf(Book(id, "title$id", "author", "publisher", "category", "number", null, true, "available")),
        page = 1,
        hasNext = false,
        totalCount = 1,
    )

private class LibraryRepository : BookRepository {
    val requestedCategoryCodes = mutableListOf<String?>()
    var pendingBooks: CompletableDeferred<NetworkResult<BookPage>>? = null
    var initialPage: BookPage? = null

    override suspend fun books(
        page: Int,
        size: Int,
        sort: BookSort,
        category: String?,
    ): NetworkResult<BookPage> {
        requestedCategoryCodes += category
        pendingBooks?.let { return it.await() }
        initialPage?.let { return NetworkResult.Success(it) }
        return NetworkResult.Success(BookPage(items = emptyList(), page = page, hasNext = false, totalCount = 0))
    }

    override suspend fun search(
        keyword: String?,
        libraryNumber: String?,
        page: Int,
        size: Int,
        source: com.teamnative.bookon.feature.book.domain.SearchSource,
    ) = error("not used")

    override suspend fun newBooks(
        page: Int,
        size: Int,
    ) = error("not used")

    override suspend fun categories(): NetworkResult<List<BookCategory>> =
        NetworkResult.Success(
            listOf(BookCategory(categoryId = 7L, code = "NOVEL", name = "소설", bookCount = 10)),
        )

    override suspend fun popularKeywords() = error("not used")

    override suspend fun personalizedRecommendations(limit: Int) = error("not used")

    override suspend fun todayRecommendations() = error("not used")

    override suspend fun purchaseLinks(bookId: Long) = error("not used")

    override suspend fun book(
        bookId: Long,
        searchSessionId: String?,
    ) = error("not used")

    override suspend fun favorite(
        bookId: Long,
        favorite: Boolean,
        searchSessionId: String?,
    ) = error("not used")

    override suspend fun loan(bookId: Long) = error("not used")

    override suspend fun extendLoan(loanId: Long) = error("not used")
}
