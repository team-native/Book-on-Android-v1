package com.teamnative.bookon.feature.home.presentation.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.GetTodayRecommendationsUseCase
import com.teamnative.bookon.feature.book.domain.TodayRecommendation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecommendationsState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val books: List<TodayRecommendation> = emptyList(),
)

@HiltViewModel
class BookOnRecommendationsViewModel
    @Inject
    constructor(
        private val getRecommendations: GetTodayRecommendationsUseCase,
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
                mutableState.value =
                    when (response) {
                        is NetworkResult.Success -> RecommendationsState(loading = false, books = response.data)
                        is NetworkResult.Failure -> RecommendationsState(loading = false, failed = true)
                    }
            }
        }
    }
