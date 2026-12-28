package com.teamnative.bookon.feature.my.presentation.loanhistory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teamnative.bookon.R
import com.teamnative.bookon.core.ui.component.loading.BookOnLoadingScreen

/** 대출 현황·이력 서버 상태와 필터 및 도서 상세 이동 이벤트를 화면에 연결한다. */
@Composable
fun BookOnLoanHistoryRoute(
    onBackClick: () -> Unit,
    onBookClick: (Long, String?) -> Unit,
    viewModel: BookOnLoanHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    if (uiState.isInitialLoading) {
        BookOnLoadingScreen()
    } else {
        BookOnLoanHistoryScreen(
            uiState =
                uiState.copy(
                    pastLoans =
                        uiState.pastLoans.map { loan ->
                            loan.copy(
                                metaText =
                                    if (loan.metaText.isBlank()) {
                                        ""
                                    } else {
                                        stringResource(
                                            R.string.loan_returned_date,
                                            loan.metaText,
                                        )
                                    },
                            )
                        },
                ),
            onEvent = { event ->
                when (event) {
                    BookOnLoanHistoryScreenEvent.BackClicked -> onBackClick()
                    is BookOnLoanHistoryScreenEvent.FilterClicked -> viewModel.selectFilter(event.filterIndex)
                    is BookOnLoanHistoryScreenEvent.BookClicked -> onBookClick(event.bookId, event.coverImageUrl)
                    is BookOnLoanHistoryScreenEvent.ExtendClicked -> viewModel.extendLoan(event.loanId)
                    BookOnLoanHistoryScreenEvent.RetryClicked -> viewModel.retry()
                    BookOnLoanHistoryScreenEvent.LoadMoreClicked -> viewModel.loadMore()
                }
            },
        )
    }
}
