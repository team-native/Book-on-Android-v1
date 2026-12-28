package com.teamnative.bookon.feature.my.presentation.favorites

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teamnative.bookon.core.ui.component.loading.BookOnLoadingScreen

/** 즐겨찾기 샘플 상태와 도서 선택 이벤트를 연결한다. */
@Composable
fun BookOnFavoriteBooksRoute(
    onBackClick: () -> Unit,
    onBookClick: (Long, String?) -> Unit,
    viewModel: BookOnFavoriteBooksViewModel = hiltViewModel(),
) {
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value
    if (uiState.isInitialLoading) {
        BookOnLoadingScreen()
    } else {
        BookOnFavoriteBooksScreen(
            uiState = uiState,
            onBackClick = onBackClick,
            onBookClick = { bookId, coverImageUrl ->
                viewModel.markDetailOpened()
                onBookClick(bookId, coverImageUrl)
            },
            onRetryClick = viewModel::retry,
            onLoadMoreClick = viewModel::loadNextPage,
            onRemoveFavoriteClick = viewModel::removeFavorite,
        )
    }
}
