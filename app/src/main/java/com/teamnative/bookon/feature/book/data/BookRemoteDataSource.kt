package com.teamnative.bookon.feature.book.data

import com.teamnative.bookon.core.network.ApiExecutor
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.SearchSource
import javax.inject.Inject

interface BookRemoteDataSource {
    suspend fun books(
        page: Int,
        size: Int,
        sort: String,
        category: String?,
    ): NetworkResult<BookPageDto>

    suspend fun search(
        keyword: String?,
        libraryNumber: String?,
        page: Int,
        size: Int,
        source: SearchSource,
    ): NetworkResult<BookPageDto>

    suspend fun newBooks(
        page: Int,
        size: Int,
    ): NetworkResult<BookPageDto>

    suspend fun categories(): NetworkResult<CategoryListDto>

    suspend fun popularKeywords(): NetworkResult<PopularKeywordsDto>

    suspend fun personalizedRecommendations(limit: Int): NetworkResult<PersonalizedRecommendationsDto>

    suspend fun todayRecommendations(): NetworkResult<TodayRecommendationsDto>

    suspend fun purchaseLinks(bookId: Long): NetworkResult<PurchaseLinkListDto>

    suspend fun book(
        bookId: Long,
        searchSessionId: String?,
    ): NetworkResult<BookDetailDto>

    suspend fun favorite(
        bookId: Long,
        favorite: Boolean,
        searchSessionId: String?,
    ): NetworkResult<FavoriteDto>

    suspend fun loan(bookId: Long): NetworkResult<LoanDto>

    suspend fun extendLoan(loanId: Long): NetworkResult<LoanExtensionDto>
}

class BookRemoteDataSourceImpl
    @Inject
    constructor(
        private val publicBookApiService: BookPublicApiService,
        private val authenticatedBookApiService: BookAuthenticatedApiService,
        private val executor: ApiExecutor,
    ) : BookRemoteDataSource {
        override suspend fun books(
            page: Int,
            size: Int,
            sort: String,
            category: String?,
        ) = executor.execute { publicBookApiService.books(page, size, sort, category) }

        override suspend fun search(
            keyword: String?,
            libraryNumber: String?,
            page: Int,
            size: Int,
            source: SearchSource,
        ) = executor.execute {
            authenticatedBookApiService.search(keyword, libraryNumber, page, size, source.name)
        }

        override suspend fun newBooks(
            page: Int,
            size: Int,
        ) = executor.execute { publicBookApiService.newBooks(page, size) }

        override suspend fun categories() = executor.execute { publicBookApiService.categories() }

        override suspend fun popularKeywords() = executor.execute { publicBookApiService.popularKeywords(10) }

        override suspend fun personalizedRecommendations(limit: Int) =
            executor.execute {
                authenticatedBookApiService.personalizedRecommendations(limit)
            }

        override suspend fun todayRecommendations() = executor.execute { publicBookApiService.todayRecommendations() }

        override suspend fun purchaseLinks(bookId: Long) =
            executor.execute { publicBookApiService.purchaseLinks(bookId) }

        override suspend fun book(
            bookId: Long,
            searchSessionId: String?,
        ) = executor.execute {
            authenticatedBookApiService.book(bookId, searchSessionId)
        }

        override suspend fun favorite(
            bookId: Long,
            favorite: Boolean,
            searchSessionId: String?,
        ) = executor.execute {
            if (favorite) {
                authenticatedBookApiService.addFavorite(
                    bookId,
                    FavoriteRequestDto(searchSessionId),
                )
            } else {
                authenticatedBookApiService.removeFavorite(bookId)
            }
        }

        override suspend fun loan(bookId: Long) =
            executor.execute { authenticatedBookApiService.loan(LoanRequestDto(bookId)) }

        override suspend fun extendLoan(loanId: Long) =
            executor.execute { authenticatedBookApiService.extendLoan(loanId) }
    }
