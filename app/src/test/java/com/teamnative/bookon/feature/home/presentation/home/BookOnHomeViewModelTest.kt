package com.teamnative.bookon.feature.home.presentation.home

import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.BookRepository
import com.teamnative.bookon.feature.book.domain.GetBooksUseCase
import com.teamnative.bookon.feature.book.domain.GetNewBooksUseCase
import com.teamnative.bookon.feature.book.domain.GetPersonalizedRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.PersonalizedRecommendations
import com.teamnative.bookon.feature.book.presentation.recovery.RecoveryBookRepository
import com.teamnative.bookon.feature.book.presentation.recovery.RecoveryMyRepository
import com.teamnative.bookon.feature.home.domain.GetHomeUseCase
import com.teamnative.bookon.feature.home.domain.GetNoticesUseCase
import com.teamnative.bookon.feature.home.domain.HomeData
import com.teamnative.bookon.feature.home.domain.HomeNotice
import com.teamnative.bookon.feature.home.domain.HomeRecommendation
import com.teamnative.bookon.feature.home.domain.HomeRepository
import com.teamnative.bookon.feature.my.domain.GetMyProfileUseCase
import com.teamnative.bookon.feature.my.domain.MyProfile
import com.teamnative.bookon.feature.my.domain.MyRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookOnHomeViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `지연된 공지는 추천 결과 표시를 막지 않으며 실패한 공지만 재시도한다`() =
        runTest {
            val notice = CompletableDeferred<NetworkResult<List<HomeNotice>>>()
            var noticeCalls = 0
            val homeRepository =
                object : HomeRepository {
                    override suspend fun home(limit: Int) =
                        NetworkResult.Success(
                            HomeData(HomeRecommendation(1, "추천", "저자", null, null)),
                        )

                    override suspend fun notices(
                        page: Int,
                        size: Int,
                    ): NetworkResult<List<HomeNotice>> {
                        noticeCalls++
                        return if (noticeCalls == 1) notice.await() else NetworkResult.Success(emptyList())
                    }
                }
            val profileRepository =
                object : MyRepository by RecoveryMyRepository() {
                    override suspend fun profile(): NetworkResult<MyProfile> =
                        NetworkResult.Failure(NetworkError.Network(IllegalStateException()))
                }
            val books = RecoveryBookRepository()
            val viewModel =
                BookOnHomeViewModel(
                    GetHomeUseCase(homeRepository),
                    GetNoticesUseCase(homeRepository),
                    GetBooksUseCase(books),
                    GetNewBooksUseCase(books),
                    GetMyProfileUseCase(profileRepository),
                    GetPersonalizedRecommendationsUseCase(
                        object : BookRepository by books {
                            override suspend fun personalizedRecommendations() =
                                NetworkResult.Success(PersonalizedRecommendations(emptyList(), emptyList()))
                        },
                    ),
                )
            assertEquals(
                "추천",
                viewModel.uiState.value.aiRecommendedBooks
                    .single()
                    .title,
            )
            assertTrue(HomeSection.NOTICE in viewModel.uiState.value.loadingSections)
            assertFalse(HomeSection.RECOMMENDATION in viewModel.uiState.value.loadingSections)
            notice.complete(NetworkResult.Failure(NetworkError.Network(IllegalStateException())))
            assertTrue(HomeSection.NOTICE in viewModel.uiState.value.failedSections)
            viewModel.retrySection(HomeSection.NOTICE)
            assertEquals(2, noticeCalls)
            assertFalse(HomeSection.NOTICE in viewModel.uiState.value.failedSections)
            assertEquals(
                "추천",
                viewModel.uiState.value.aiRecommendedBooks
                    .single()
                    .title,
            )
        }
}
