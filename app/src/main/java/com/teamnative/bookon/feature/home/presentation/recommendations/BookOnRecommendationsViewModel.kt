package com.teamnative.bookon.feature.home.presentation.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.GetPersonalizedRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.GetPopularKeywordsUseCase
import com.teamnative.bookon.feature.book.domain.GetTodayRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.TodayRecommendation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecommendationsState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val books: List<TodayRecommendation> = emptyList(),
    val popularKeywords: List<String> = emptyList(),
)

@HiltViewModel
class BookOnRecommendationsViewModel
    @Inject
    constructor(
        private val getRecommendations: GetPersonalizedRecommendationsUseCase,
        private val getPopularKeywords: GetPopularKeywordsUseCase,
        private val getTodayRecommendations: GetTodayRecommendationsUseCase,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(RecommendationsState(loading = true))
        val state = mutableState.asStateFlow()
        private var requestGeneration = 0

        init {
            load()
        }

        fun retry() {
            if (!mutableState.value.loading) {
                mutableState.value = RecommendationsState(loading = true)
                load()
            }
        }

        private fun load() {
            val generation = ++requestGeneration
            viewModelScope.launch {
                val response = getRecommendations()
                if (generation != requestGeneration) return@launch
                val needsKeywords =
                    response is NetworkResult.Success && response.data.books.isEmpty() &&
                        response.data.popularKeywords.isEmpty()
                val needsToday =
                    when (response) {
                        is NetworkResult.Success -> response.data.books.isEmpty()
                        is NetworkResult.Failure -> (response.error as? NetworkError.Http)?.statusCode == 401
                    }
                val (fallbackKeywords, fallbackBooks) =
                    coroutineScope {
                        val keywords = if (needsKeywords) async { getPopularKeywords() } else null
                        val books = if (needsToday) async { getTodayRecommendations() } else null
                        val keywordResult = keywords?.await()
                        val bookResult = books?.await()
                        (keywordResult as? NetworkResult.Success)?.data.orEmpty() to
                            (bookResult as? NetworkResult.Success)?.data.orEmpty()
                    }
                if (generation != requestGeneration) return@launch
                mutableState.value =
                    when (response) {
                        is NetworkResult.Success -> {
                            RecommendationsState(
                                loading = false,
                                books = response.data.books.ifEmpty { fallbackBooks },
                                popularKeywords = response.data.popularKeywords.ifEmpty { fallbackKeywords },
                            )
                        }

                        is NetworkResult.Failure -> {
                            RecommendationsState(
                                loading = false,
                                failed = !needsToday || fallbackBooks.isEmpty(),
                                books = fallbackBooks,
                            )
                        }
                    }
            }
        }
    }
