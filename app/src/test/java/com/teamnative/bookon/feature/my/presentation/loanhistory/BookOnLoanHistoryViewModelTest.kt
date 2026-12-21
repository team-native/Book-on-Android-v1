package com.teamnative.bookon.feature.my.presentation.loanhistory

import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.my.domain.AccountDeletion
import com.teamnative.bookon.feature.my.domain.FavoriteBookPage
import com.teamnative.bookon.feature.my.domain.GetCurrentLoansUseCase
import com.teamnative.bookon.feature.my.domain.GetLoanHistoryUseCase
import com.teamnative.bookon.feature.my.domain.MyLoan
import com.teamnative.bookon.feature.my.domain.MyLoanPage
import com.teamnative.bookon.feature.my.domain.MyProfile
import com.teamnative.bookon.feature.my.domain.MyRepository
import com.teamnative.bookon.feature.my.domain.MyUser
import com.teamnative.bookon.feature.my.domain.NotificationSettings
import com.teamnative.bookon.feature.my.domain.ProfileImage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookOnLoanHistoryViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test fun `늦은 현재 대출 응답이 선택한 반납 목록을 덮지 않는다`() =
        runTest {
            val pending = CompletableDeferred<NetworkResult<List<MyLoan>>>()
            val repository = LoanRepository(current = { pending.await() })
            val viewModel = model(repository)
            viewModel.selectFilter(1)
            pending.complete(NetworkResult.Success(listOf(loan("오래된 현재 대출"))))
            assertTrue(
                viewModel.uiState.value.filters[1]
                    .selected,
            )
            assertEquals(
                "반납 도서",
                viewModel.uiState.value.pastLoans
                    .single()
                    .title,
            )
            assertTrue(
                viewModel.uiState.value.currentLoans
                    .isEmpty(),
            )
        }

    @Test fun `늦은 다음 페이지 응답은 새 필터에 추가되지 않는다`() =
        runTest {
            val pending = CompletableDeferred<NetworkResult<MyLoanPage>>()
            val repository =
                LoanRepository(history = { page ->
                    if (page == 1) {
                        NetworkResult.Success(MyLoanPage(listOf(loan("반납 도서")), 1, true))
                    } else {
                        pending.await()
                    }
                })
            val viewModel = model(repository)
            viewModel.selectFilter(1)
            viewModel.loadMore()
            viewModel.selectFilter(0)
            val stalePage = MyLoanPage(listOf(loan("오래된 페이지")), 2, false)
            pending.complete(NetworkResult.Success(stalePage))
            assertTrue(
                viewModel.uiState.value.filters[0]
                    .selected,
            )
            assertTrue(
                viewModel.uiState.value.pastLoans
                    .isEmpty(),
            )
        }

    @Test fun `반납 완료 행은 예정일 대신 실제 반납일을 표시한다`() =
        runTest {
            val viewModel = model(LoanRepository())
            viewModel.selectFilter(1)
            assertEquals(
                "2026-12-10",
                viewModel.uiState.value.pastLoans
                    .single()
                    .metaText,
            )
        }

    private fun model(repository: MyRepository) =
        BookOnLoanHistoryViewModel(
            GetCurrentLoansUseCase(repository),
            GetLoanHistoryUseCase(repository),
        )

    private fun loan(title: String) = MyLoan(1, 2, title, "2026-12-15", null, "RETURNED", "2026-12-10")

    private inner class LoanRepository(
        val current: suspend () -> NetworkResult<List<MyLoan>> = { NetworkResult.Success(emptyList()) },
        val history: suspend (Int) -> NetworkResult<MyLoanPage> = {
            NetworkResult.Success(MyLoanPage(listOf(loan("반납 도서")), 1, false))
        },
    ) : MyRepository {
        override suspend fun currentLoans() = current()

        override suspend fun loanHistory(
            page: Int,
            size: Int,
            status: String,
        ) = history(page)

        override suspend fun profile(): NetworkResult<MyProfile> = error("unused")

        override suspend fun updateNotificationSettings(
            dueDateReminder: Boolean,
            newBookReminder: Boolean,
            noticeReminder: Boolean,
        ): NetworkResult<NotificationSettings> = error("unused")

        override suspend fun updateProfile(
            name: String?,
            department: String?,
            grade: Int?,
            classNo: Int?,
            studentNo: String?,
        ): NetworkResult<MyUser> = error("unused")

        override suspend fun requestAccountDeletion(reason: String?): NetworkResult<AccountDeletion> = error("unused")

        override suspend fun uploadProfileImage(
            contentType: String,
            imageBytes: ByteArray,
        ): NetworkResult<ProfileImage> = error("unused")

        override suspend fun deleteProfileImage(): NetworkResult<ProfileImage> = error("unused")

        override suspend fun favorites(
            page: Int,
            size: Int,
        ): NetworkResult<FavoriteBookPage> = error("unused")
    }
}
