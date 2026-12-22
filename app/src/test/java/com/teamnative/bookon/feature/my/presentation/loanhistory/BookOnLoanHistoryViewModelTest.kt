package com.teamnative.bookon.feature.my.presentation.loanhistory

import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.feature.book.domain.ExtendLoanUseCase
import com.teamnative.bookon.feature.book.domain.LoanExtension
import com.teamnative.bookon.feature.book.presentation.recovery.RecoveryBookRepository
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

    @Test fun `전체 필터는 연체 항목을 포함하도록 ALL 상태를 요청한다`() =
        runTest {
            val repository = LoanRepository()
            val viewModel = model(repository)
            viewModel.selectFilter(2)
            assertEquals("ALL", repository.lastStatus)
        }

    @Test fun `연장 중 중복 요청을 막고 성공 후 현재 목록을 갱신한다`() =
        runTest {
            val pending = CompletableDeferred<NetworkResult<LoanExtension>>()
            var requests = 0
            var loads = 0
            val books =
                RecoveryBookRepository().apply {
                    onExtend = {
                        requests++
                        pending.await()
                    }
                }
            val repository =
                LoanRepository(current = {
                    loads++
                    NetworkResult.Success(listOf(loan("대출").copy(status = "BORROWED", extensionAvailable = true)))
                })
            val viewModel = model(repository, books)
            viewModel.extendLoan(1)
            viewModel.extendLoan(1)
            assertEquals(1, requests)
            pending.complete(NetworkResult.Success(LoanExtension(1, "old", "new", 1, false)))
            assertEquals(2, loads)
        }

    @Test fun `연장 충돌 시 기존 목록을 유지한다`() =
        runTest {
            val books =
                RecoveryBookRepository().apply {
                    onExtend = { NetworkResult.Failure(NetworkError.Http(409, 4091, "연장할 수 없습니다")) }
                }
            val repository =
                LoanRepository(current = {
                    NetworkResult.Success(listOf(loan("대출").copy(status = "BORROWED", extensionAvailable = true)))
                })
            val viewModel = model(repository, books)
            viewModel.extendLoan(1)
            assertEquals(1, viewModel.uiState.value.currentLoans.size)
            assertEquals("연장할 수 없습니다", viewModel.uiState.value.errorMessage)
        }

    private fun model(
        repository: MyRepository,
        books: RecoveryBookRepository = RecoveryBookRepository(),
    ) = BookOnLoanHistoryViewModel(
        GetCurrentLoansUseCase(repository),
        GetLoanHistoryUseCase(repository),
        ExtendLoanUseCase(books),
    )

    private fun loan(title: String) = MyLoan(1, 2, title, "2026-12-15", null, "RETURNED", "2026-12-10")

    private inner class LoanRepository(
        val current: suspend () -> NetworkResult<List<MyLoan>> = { NetworkResult.Success(emptyList()) },
        val history: suspend (Int) -> NetworkResult<MyLoanPage> = {
            NetworkResult.Success(MyLoanPage(listOf(loan("반납 도서")), 1, false))
        },
    ) : MyRepository {
        var lastStatus: String? = null

        override suspend fun currentLoans() = current()

        override suspend fun loanHistory(
            page: Int,
            size: Int,
            status: String,
        ): NetworkResult<MyLoanPage> {
            lastStatus = status
            return history(page)
        }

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
