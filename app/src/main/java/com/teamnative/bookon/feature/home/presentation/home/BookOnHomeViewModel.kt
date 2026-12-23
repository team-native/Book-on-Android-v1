package com.teamnative.bookon.feature.home.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.core.ui.model.BookOnBookCardUiModel
import com.teamnative.bookon.feature.book.domain.BookSort
import com.teamnative.bookon.feature.book.domain.GetBooksUseCase
import com.teamnative.bookon.feature.book.domain.GetNewBooksUseCase
import com.teamnative.bookon.feature.book.domain.GetPersonalizedRecommendationsUseCase
import com.teamnative.bookon.feature.home.domain.GetHomeUseCase
import com.teamnative.bookon.feature.home.domain.GetNoticesUseCase
import com.teamnative.bookon.feature.home.presentation.model.BookOnHomeNoticeUiModel
import com.teamnative.bookon.feature.home.presentation.model.BookOnPopularBookRowUiModel
import com.teamnative.bookon.feature.my.domain.GetMyProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val HomeLimit = 5
private const val FirstPage = 1

/** 홈의 공개 데이터와 도서 목록을 병렬 조회해 표시 모델로 변환한다. */
@HiltViewModel
class BookOnHomeViewModel
    @Inject
    constructor(
        private val getHome: GetHomeUseCase,
        private val getNotices: GetNoticesUseCase,
        private val getBooks: GetBooksUseCase,
        private val getNewBooks: GetNewBooksUseCase,
        private val getMyProfile: GetMyProfileUseCase,
        private val getPersonalizedRecommendations: GetPersonalizedRecommendationsUseCase,
    ) : ViewModel() {
        private val mutableUiState =
            MutableStateFlow(
                emptyHomeUiState(),
            )
        val uiState: StateFlow<BookOnHomeScreenUiState> = mutableUiState.asStateFlow()

        init {
            load()
        }

        /** 각 홈 영역을 독립적으로 조회한다. */
        fun load() {
            HomeSection.entries.forEach(::retrySection)
        }

        fun retrySection(section: HomeSection) {
            if (section in mutableUiState.value.loadingSections) return
            mutableUiState.update { state ->
                state.copy(
                    loadingSections = state.loadingSections + section,
                    failedSections = state.failedSections - section,
                )
            }
            viewModelScope.launch {
                when (section) {
                    HomeSection.PROFILE -> {
                        when (val response = getMyProfile()) {
                            is NetworkResult.Success -> mutableUiState.update { it.copy(userName = response.data.name) }
                            is NetworkResult.Failure -> markFailure(section)
                        }
                    }

                    HomeSection.NOTICE -> {
                        when (val response = getNotices(FirstPage, 1)) {
                            is NetworkResult.Success -> {
                                mutableUiState.update {
                                    it.copy(
                                        notice =
                                            response.data.firstOrNull()?.let { notice ->
                                                BookOnHomeNoticeUiModel(
                                                    "공지",
                                                    notice.createdAt,
                                                    notice.title,
                                                    notice.summary,
                                                )
                                            },
                                    )
                                }
                            }

                            is NetworkResult.Failure -> {
                                markFailure(section)
                            }
                        }
                    }

                    HomeSection.RECOMMENDATION -> {
                        val personalized = getPersonalizedRecommendations(HomeLimit)
                        val recommendations = (personalized as? NetworkResult.Success)?.data?.books.orEmpty()
                        if (recommendations.isNotEmpty()) {
                            mutableUiState.update {
                                it.copy(
                                    aiRecommendationDescription = "",
                                    aiRecommendedBooks =
                                        recommendations.take(HomeLimit).map { book ->
                                            BookOnBookCardUiModel(
                                                title = book.title,
                                                author = book.author,
                                                coverImageUrl = book.coverImageUrl,
                                                id = book.bookId,
                                            )
                                        },
                                )
                            }
                        } else if (personalized is NetworkResult.Failure &&
                            (personalized.error as? NetworkError.Http)?.statusCode != 401
                        ) {
                            markFailure(section)
                        } else {
                            when (val response = getHome(HomeLimit)) {
                                is NetworkResult.Success -> {
                                    mutableUiState.update {
                                        val recommendation = response.data.todayRecommendation
                                        it.copy(
                                            aiRecommendationDescription = recommendation?.reason.orEmpty(),
                                            aiRecommendedBooks =
                                                recommendation
                                                    ?.let { today ->
                                                        listOf(
                                                            BookOnBookCardUiModel(
                                                                today.title,
                                                                today.author,
                                                                today.coverImageUrl,
                                                                today.bookId,
                                                            ),
                                                        )
                                                    }.orEmpty(),
                                        )
                                    }
                                }

                                is NetworkResult.Failure -> {
                                    markFailure(section)
                                }
                            }
                        }
                    }

                    HomeSection.POPULAR -> {
                        when (
                            val response = getBooks(FirstPage, HomeLimit, BookSort.POPULAR, null)
                        ) {
                            is NetworkResult.Success -> {
                                mutableUiState.update {
                                    it.copy(
                                        popularBooks =
                                            response.data.items.take(HomeLimit).map { book ->
                                                BookOnPopularBookRowUiModel(
                                                    id = book.id,
                                                    title = book.title,
                                                    metaText = "${book.author} · ${book.status}",
                                                    coverImageUrl = book.coverImageUrl,
                                                )
                                            },
                                    )
                                }
                            }

                            is NetworkResult.Failure -> {
                                markFailure(section)
                            }
                        }
                    }

                    HomeSection.NEW_BOOKS -> {
                        when (val response = getNewBooks(FirstPage, HomeLimit)) {
                            is NetworkResult.Success -> {
                                mutableUiState.update {
                                    it.copy(
                                        newBooks =
                                            response.data.items.take(HomeLimit).map { book ->
                                                BookOnBookCardUiModel(
                                                    book.title,
                                                    book.author,
                                                    book.coverImageUrl,
                                                    book.id,
                                                )
                                            },
                                    )
                                }
                            }

                            is NetworkResult.Failure -> {
                                markFailure(section)
                            }
                        }
                    }
                }
                mutableUiState.update { it.copy(loadingSections = it.loadingSections - section) }
            }
        }

        private fun markFailure(section: HomeSection) {
            mutableUiState.update { it.copy(failedSections = it.failedSections + section) }
        }
    }

private fun emptyHomeUiState() =
    BookOnHomeScreenUiState(
        greeting = "",
        userName = "",
        notice = null,
        aiRecommendationDescription = "",
        aiRecommendedBooks = emptyList(),
        popularBooks = emptyList(),
        newBooks = emptyList(),
    )
