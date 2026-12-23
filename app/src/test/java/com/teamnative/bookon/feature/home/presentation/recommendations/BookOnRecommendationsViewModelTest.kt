package com.teamnative.bookon.feature.home.presentation.recommendations

import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.BookRepository
import com.teamnative.bookon.feature.book.domain.GetPersonalizedRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.GetPopularKeywordsUseCase
import com.teamnative.bookon.feature.book.domain.GetTodayRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.PersonalizedRecommendations
import com.teamnative.bookon.feature.book.domain.TodayRecommendation
import com.teamnative.bookon.feature.book.presentation.recovery.RecoveryBookRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
class BookOnRecommendationsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `지연 중에는 로딩을 표시하고 중복 재시도를 요청하지 않는다`() =
        runTest {
            val pending = CompletableDeferred<NetworkResult<PersonalizedRecommendations>>()
            var calls = 0
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(
                        limit: Int,
                    ): NetworkResult<PersonalizedRecommendations> {
                        calls++
                        return pending.await()
                    }
                }
            val model =
                BookOnRecommendationsViewModel(
                    GetPersonalizedRecommendationsUseCase(repository),
                    GetPopularKeywordsUseCase(repository),
                    GetTodayRecommendationsUseCase(repository),
                )
            advanceUntilIdle()
            assertTrue(model.state.value.loading)
            model.retry()
            model.retry()
            assertEquals(1, calls)
            pending.complete(
                NetworkResult.Success(
                    PersonalizedRecommendations(listOf(TodayRecommendation(1, "제목", "저자", null, null)), emptyList()),
                ),
            )
            advanceUntilIdle()
            assertFalse(model.state.value.loading)
            assertEquals(
                "제목",
                model.state.value.books
                    .single()
                    .title,
            )
        }

    @Test
    fun `조회 실패 후 재시도에 성공하면 오류를 지운다`() =
        runTest {
            var calls = 0
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(
                        limit: Int,
                    ): NetworkResult<PersonalizedRecommendations> {
                        calls++
                        return if (calls == 1) {
                            NetworkResult.Failure(NetworkError.Network(IllegalStateException()))
                        } else {
                            NetworkResult.Success(
                                PersonalizedRecommendations(
                                    listOf(TodayRecommendation(1, "제목", "저자", null, null)),
                                    emptyList(),
                                ),
                            )
                        }
                    }
                }
            val model =
                BookOnRecommendationsViewModel(
                    GetPersonalizedRecommendationsUseCase(repository),
                    GetPopularKeywordsUseCase(repository),
                    GetTodayRecommendationsUseCase(repository),
                )
            advanceUntilIdle()
            assertTrue(model.state.value.failed)
            model.retry()
            advanceUntilIdle()
            assertFalse(model.state.value.loading)
            assertFalse(model.state.value.failed)
            assertEquals(2, calls)
        }
}
