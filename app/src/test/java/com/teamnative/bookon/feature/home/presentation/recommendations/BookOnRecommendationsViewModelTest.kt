package com.teamnative.bookon.feature.home.presentation.recommendations

import androidx.lifecycle.viewModelScope
import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.BookRepository
import com.teamnative.bookon.feature.book.domain.GetPersonalizedRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.GetPopularKeywordsUseCase
import com.teamnative.bookon.feature.book.domain.GetTodayRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.PersonalizedRecommendations
import com.teamnative.bookon.feature.book.domain.TodayRecommendation
import com.teamnative.bookon.feature.book.presentation.recovery.RecoveryBookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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

    @Test
    fun `개인 추천이 비면 두 대체 요청을 함께 시작한다`() =
        runTest {
            var personalizedCalls = 0
            val keywordsStarted = CompletableDeferred<Unit>()
            val booksStarted = CompletableDeferred<Unit>()
            val keywords = CompletableDeferred<NetworkResult<List<String>>>()
            val books = CompletableDeferred<NetworkResult<List<TodayRecommendation>>>()
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(
                        limit: Int,
                    ): NetworkResult<PersonalizedRecommendations> {
                        personalizedCalls++
                        return NetworkResult.Success(PersonalizedRecommendations(emptyList(), emptyList()))
                    }

                    override suspend fun popularKeywords(): NetworkResult<List<String>> {
                        keywordsStarted.complete(Unit)
                        return keywords.await()
                    }

                    override suspend fun todayRecommendations(): NetworkResult<List<TodayRecommendation>> {
                        booksStarted.complete(Unit)
                        return books.await()
                    }
                }
            val model =
                BookOnRecommendationsViewModel(
                    GetPersonalizedRecommendationsUseCase(repository),
                    GetPopularKeywordsUseCase(repository),
                    GetTodayRecommendationsUseCase(repository),
                )
            advanceUntilIdle()
            assertTrue(keywordsStarted.isCompleted)
            assertTrue(booksStarted.isCompleted)
            assertTrue(model.state.value.loading)
            model.retry()
            model.retry()
            advanceUntilIdle()
            assertEquals(1, personalizedCalls)
            keywords.complete(NetworkResult.Success(listOf("소설")))
            books.complete(NetworkResult.Success(listOf(TodayRecommendation(1, "제목", "저자", null, null))))
            advanceUntilIdle()
            assertEquals(listOf("소설"), model.state.value.popularKeywords)
            assertEquals(
                "제목",
                model.state.value.books
                    .single()
                    .title,
            )
        }

    @Test
    fun `인증 실패는 오늘 추천만 조회한다`() =
        runTest {
            var todayCalls = 0
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(limit: Int) =
                        NetworkResult.Failure(NetworkError.Http(401, null, "인증 실패"))

                    override suspend fun todayRecommendations(): NetworkResult<List<TodayRecommendation>> {
                        todayCalls++
                        return NetworkResult.Success(listOf(TodayRecommendation(1, "오늘", "저자", null, null)))
                    }
                }
            val model = createModel(repository)
            advanceUntilIdle()
            assertEquals(1, todayCalls)
            assertFalse(model.state.value.failed)
            assertEquals(
                "오늘",
                model.state.value.books
                    .single()
                    .title,
            )
        }

    @Test
    fun `인증 실패 후 오늘 추천이 비면 오류를 표시한다`() =
        runTest {
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(limit: Int) =
                        NetworkResult.Failure(NetworkError.Http(401, null, "인증 실패"))

                    override suspend fun todayRecommendations(): NetworkResult<List<TodayRecommendation>> =
                        NetworkResult.Success(emptyList())
                }
            val model = createModel(repository)
            advanceUntilIdle()
            assertTrue(model.state.value.failed)
            assertFalse(model.state.value.loading)
            assertTrue(
                model.state.value.books
                    .isEmpty(),
            )
        }

    @Test
    fun `인증 실패 후 오늘 추천도 실패하면 오류를 표시한다`() =
        runTest {
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(limit: Int) =
                        NetworkResult.Failure(NetworkError.Http(401, null, "인증 실패"))

                    override suspend fun todayRecommendations() =
                        NetworkResult.Failure(NetworkError.Network(IllegalStateException()))
                }
            val model = createModel(repository)
            advanceUntilIdle()
            assertTrue(model.state.value.failed)
            assertFalse(model.state.value.loading)
            assertTrue(
                model.state.value.books
                    .isEmpty(),
            )
        }

    @Test
    fun `일반 실패는 대체 요청 없이 오류를 표시한다`() =
        runTest {
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(limit: Int) =
                        NetworkResult.Failure(NetworkError.Network(IllegalStateException()))
                }
            val model = createModel(repository)
            advanceUntilIdle()
            assertTrue(model.state.value.failed)
            assertTrue(
                model.state.value.books
                    .isEmpty(),
            )
        }

    @Test
    fun `대체 검색어가 실패해도 성공한 추천 도서는 표시한다`() =
        runTest {
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(limit: Int) =
                        NetworkResult.Success(PersonalizedRecommendations(emptyList(), emptyList()))

                    override suspend fun popularKeywords() =
                        NetworkResult.Failure(NetworkError.Network(IllegalStateException()))

                    override suspend fun todayRecommendations() =
                        NetworkResult.Success(listOf(TodayRecommendation(1, "오늘", "저자", null, null)))
                }
            val model = createModel(repository)
            advanceUntilIdle()
            assertFalse(model.state.value.failed)
            assertEquals(
                "오늘",
                model.state.value.books
                    .single()
                    .title,
            )
            assertTrue(
                model.state.value.popularKeywords
                    .isEmpty(),
            )
        }

    @Test
    fun `대체 도서가 실패해도 성공한 검색어는 표시한다`() =
        runTest {
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(limit: Int) =
                        NetworkResult.Success(PersonalizedRecommendations(emptyList(), emptyList()))

                    override suspend fun popularKeywords() = NetworkResult.Success(listOf("소설"))

                    override suspend fun todayRecommendations() =
                        NetworkResult.Failure(NetworkError.Network(IllegalStateException()))
                }
            val model = createModel(repository)
            advanceUntilIdle()
            assertFalse(model.state.value.failed)
            assertEquals(listOf("소설"), model.state.value.popularKeywords)
            assertTrue(
                model.state.value.books
                    .isEmpty(),
            )
        }

    @Test
    fun `화면 종료 시 두 대체 요청을 취소한다`() =
        runTest {
            var keywordsCancelled = false
            var booksCancelled = false
            val repository =
                object : BookRepository by RecoveryBookRepository() {
                    override suspend fun personalizedRecommendations(limit: Int) =
                        NetworkResult.Success(PersonalizedRecommendations(emptyList(), emptyList()))

                    override suspend fun popularKeywords(): NetworkResult<List<String>> {
                        try {
                            return CompletableDeferred<NetworkResult<List<String>>>().await()
                        } finally {
                            keywordsCancelled = true
                        }
                    }

                    override suspend fun todayRecommendations(): NetworkResult<List<TodayRecommendation>> {
                        try {
                            return CompletableDeferred<NetworkResult<List<TodayRecommendation>>>().await()
                        } finally {
                            booksCancelled = true
                        }
                    }
                }
            val model = createModel(repository)
            advanceUntilIdle()
            model.viewModelScope.cancel(CancellationException("화면 종료"))
            advanceUntilIdle()
            assertTrue(keywordsCancelled)
            assertTrue(booksCancelled)
        }

    private fun createModel(repository: BookRepository) =
        BookOnRecommendationsViewModel(
            GetPersonalizedRecommendationsUseCase(repository),
            GetPopularKeywordsUseCase(repository),
            GetTodayRecommendationsUseCase(repository),
        )
}
