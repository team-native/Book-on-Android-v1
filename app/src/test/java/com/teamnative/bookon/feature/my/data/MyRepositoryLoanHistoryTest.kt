package com.teamnative.bookon.feature.my.data

import com.teamnative.bookon.core.network.NetworkResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MyRepositoryLoanHistoryTest {
    @Test
    fun `반납 이력의 실제 반납일을 도메인까지 전달한다`() =
        runTest {
            val remote = HistoryRemote()
            val history = MyRepositoryImpl(remote).loanHistory(1, 20, "RETURNED")
            val page = (history as NetworkResult.Success).data
            assertEquals("2026-12-10", page.items.single().returnedAt)
            assertEquals("2026-12-15", page.items.single().dueDate)
            assertEquals("https://example.com/loan.jpg", page.items.single().coverImageUrl)
        }

    @Test
    fun `즐겨찾기 표지의 빈 기본 주소 대신 대체 주소를 전달한다`() =
        runTest {
            val books = MyRepositoryImpl(HistoryRemote()).favorites(1, 20) as NetworkResult.Success
            assertEquals(
                "https://example.com/favorite.jpg",
                books.data.items
                    .single()
                    .coverImageUrl,
            )
        }
}

private class HistoryRemote : MyRemoteDataSource {
    override suspend fun loanHistory(
        page: Int,
        size: Int,
        status: String,
    ) = NetworkResult.Success(
        LoanListDto(
            items =
                listOf(
                    LoanHistoryDto(
                        1,
                        2,
                        "책",
                        "2026-12-01",
                        "2026-12-15",
                        "2026-12-10",
                        null,
                        "RETURNED",
                        coverImageUrl = "https://example.com/loan.jpg",
                    ),
                ),
        ),
    )

    override suspend fun me(): NetworkResult<MyPageDto> = error("unused")

    override suspend fun updateNotificationSettings(
        dueDateReminder: Boolean,
        newBookReminder: Boolean,
        noticeReminder: Boolean,
    ): NetworkResult<NotificationSettingsDto> = error("unused")

    override suspend fun updateProfile(request: UpdateMyProfileRequestDto): NetworkResult<UpdateMyProfileResponseDto> =
        error("unused")

    override suspend fun requestAccountDeletion(reason: String?): NetworkResult<AccountDeletionResponseDto> =
        error("unused")

    override suspend fun uploadProfileImage(
        contentType: String,
        imageBytes: ByteArray,
    ): NetworkResult<ProfileImageDto> = error("unused")

    override suspend fun deleteProfileImage(): NetworkResult<ProfileImageDto> = error("unused")

    override suspend fun currentLoans(): NetworkResult<LoanListDto> = error("unused")

    override suspend fun favorites(
        page: Int,
        size: Int,
    ): NetworkResult<FavoriteBookPageDto> =
        NetworkResult.Success(
            FavoriteBookPageDto(
                listOf(
                    FavoriteBookDto(
                        2,
                        "책",
                        "저자",
                        "813",
                        1,
                        true,
                        "2026-12-01",
                        coverImageUrl = "https://example.com/favorite.jpg",
                        coverUrl = " ",
                    ),
                ),
            ),
        )
}
