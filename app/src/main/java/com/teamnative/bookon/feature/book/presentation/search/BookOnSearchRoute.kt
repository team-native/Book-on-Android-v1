package com.teamnative.bookon.feature.book.presentation.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** 서버 검색 전 로컬 검색어와 샘플 결과를 화면에 연결한다. */
@Composable
fun BookOnSearchRoute(
    onBackClick: () -> Unit,
    keyword: String? = null,
    onBookClick: (Long, String?, String?) -> Unit,
    viewModel: BookOnSearchViewModel = hiltViewModel(),
) {
    LaunchedEffect(keyword) { if (keyword != null) viewModel.searchKeyword(keyword) }
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value

    BookOnSearchScreen(
        uiState = uiState,
        onQueryChange = viewModel::search,
        onBackClick = onBackClick,
        onBookClick = {
            bookId,
            coverImageUrl,
            ->
            onBookClick(bookId, viewModel.searchSessionFor(bookId), coverImageUrl)
        },
        onLoadMore = viewModel::loadNextPage,
        onRetry = {
            viewModel.search(uiState.query)
        },
    )
}
