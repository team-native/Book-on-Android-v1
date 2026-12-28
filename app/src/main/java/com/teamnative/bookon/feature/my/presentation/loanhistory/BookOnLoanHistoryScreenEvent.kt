package com.teamnative.bookon.feature.my.presentation.loanhistory

/** 대출·반납 내역 Screen이 Route에 전달하는 사용자 의도이다. */
sealed interface BookOnLoanHistoryScreenEvent {
    data object BackClicked : BookOnLoanHistoryScreenEvent

    data class FilterClicked(
        val filterIndex: Int,
    ) : BookOnLoanHistoryScreenEvent

    data class BookClicked(
        val bookId: Long,
        val coverImageUrl: String? = null,
    ) : BookOnLoanHistoryScreenEvent

    data class ExtendClicked(
        val loanId: Long,
    ) : BookOnLoanHistoryScreenEvent

    data object RetryClicked : BookOnLoanHistoryScreenEvent

    data object LoadMoreClicked : BookOnLoanHistoryScreenEvent
}
