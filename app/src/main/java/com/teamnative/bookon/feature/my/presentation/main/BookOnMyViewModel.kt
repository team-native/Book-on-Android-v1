package com.teamnative.bookon.feature.my.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.teamnative.bookon.R
import com.teamnative.bookon.core.network.NetworkError
import com.teamnative.bookon.core.network.NetworkResult
import com.teamnative.bookon.core.ui.model.BookOnStatItemUiModel
import com.teamnative.bookon.core.ui.model.BookOnUiMessage
import com.teamnative.bookon.feature.fcm.domain.ClearFcmTokenOnLogoutUseCase
import com.teamnative.bookon.feature.marathon.domain.GetRead365MyInfoUseCase
import com.teamnative.bookon.feature.my.domain.GetMyProfileUseCase
import com.teamnative.bookon.feature.my.domain.RequestAccountDeletionUseCase
import com.teamnative.bookon.feature.my.domain.UpdateNotificationSettingsUseCase
import com.teamnative.bookon.feature.my.domain.UploadProfileImageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookOnMyViewModel
    @Inject
    constructor(
        private val getMyProfile: GetMyProfileUseCase,
        private val updateNotificationSettings: UpdateNotificationSettingsUseCase,
        private val getRead365MyInfo: GetRead365MyInfoUseCase,
        private val uploadProfileImageUseCase: UploadProfileImageUseCase,
        private val requestAccountDeletionUseCase: RequestAccountDeletionUseCase,
        private val clearFcmTokenOnLogoutUseCase: ClearFcmTokenOnLogoutUseCase,
    ) : ViewModel() {
        private val mutableUiState =
            MutableStateFlow(
                initialMyUiState(),
            )
        val uiState: StateFlow<BookOnMyScreenUiState> = mutableUiState.asStateFlow()
        private var profileRefreshJob: Job? = null
        private var read365RefreshJob: Job? = null
        private var notificationSettingsRevision = 0L

        init {
            refresh()
        }

        /** 마이페이지 진입과 재시도에서 프로필과 Read365 연동 상태를 함께 다시 조회한다. */
        fun refresh() {
            refreshProfile()
            refreshRead365Link()
        }

        fun retryRead365() {
            refreshRead365Link()
        }

        /** 사용자·대출 요약과 알림 설정을 조회하며 진행 중인 중복 요청은 만들지 않는다. */
        private fun refreshProfile() {
            if (profileRefreshJob?.isActive == true) {
                return
            }

            profileRefreshJob =
                viewModelScope.launch {
                    val settingsRevisionAtRequest = notificationSettingsRevision
                    val settingsUpdatingAtRequest = mutableUiState.value.isNotificationSettingsUpdating
                    mutableUiState.value =
                        mutableUiState.value.copy(
                            errorMessage = null,
                            isInitialLoading = !mutableUiState.value.hasProfile,
                        )
                    when (val result = getMyProfile()) {
                        is NetworkResult.Success -> {
                            mutableUiState.value =
                                mutableUiState.value.copy(
                                    userNameText = result.data.name,
                                    studentInfoText = result.data.department,
                                    profileImageUrl = result.data.profileImageUrl,
                                    stats =
                                        listOf(
                                            BookOnStatItemUiModel("대출 중", "${result.data.currentLoanCount}권"),
                                            BookOnStatItemUiModel("", "${result.data.overdueCount}권"),
                                            BookOnStatItemUiModel(
                                                "누적 대출",
                                                result.data.totalLoanCount?.let { "${it}권" } ?: "-",
                                            ),
                                        ),
                                    notificationSettings =
                                        if (settingsRevisionAtRequest == notificationSettingsRevision &&
                                            !settingsUpdatingAtRequest &&
                                            !mutableUiState.value.isNotificationSettingsUpdating
                                        ) {
                                            result.data.notificationSettings
                                        } else {
                                            mutableUiState.value.notificationSettings
                                        },
                                    profileImageErrorMessage = null,
                                    isInitialLoading = false,
                                    hasProfile = true,
                                )
                        }

                        is NetworkResult.Failure -> {
                            mutableUiState.value =
                                mutableUiState.value.copy(
                                    isInitialLoading = false,
                                    errorMessage = result.error.toUiMessage(),
                                )
                        }
                    }
                }
        }

        /** 사용자가 선택한 프로필 이미지를 업로드하고 성공한 URL을 Avatar 상태에 반영한다. */
        fun uploadProfileImage(
            contentType: String,
            imageBytes: ByteArray,
        ) = viewModelScope.launch {
            if (mutableUiState.value.isProfileImageUploading) {
                return@launch
            }

            mutableUiState.value =
                mutableUiState.value.copy(
                    isProfileImageUploading = true,
                    profileImageErrorMessage = null,
                )

            when (val result = uploadProfileImageUseCase(contentType, imageBytes)) {
                is NetworkResult.Success -> {
                    mutableUiState.value =
                        mutableUiState.value.copy(
                            profileImageUrl = result.data.profileImageUrl,
                            isProfileImageUploading = false,
                        )
                }

                is NetworkResult.Failure -> {
                    mutableUiState.value =
                        mutableUiState.value.copy(
                            isProfileImageUploading = false,
                            profileImageErrorMessage = result.error.toProfileImageUiMessage(),
                        )
                }
            }
        }

        /** 이미지 선택 또는 변환에 실패했을 때 프로필 영역에 표시할 오류 상태를 설정한다. */
        fun showProfileImageSelectionError() {
            mutableUiState.value =
                mutableUiState.value.copy(
                    profileImageErrorMessage = BookOnUiMessage.Resource(R.string.error_upload_profile_image),
                )
        }

        /** 알림 설정 응답이 늦은 프로필 조회 결과로 덮이지 않도록 갱신 시점을 구분한다. */
        fun updateNotifications(
            dueDateReminder: Boolean,
            newBookReminder: Boolean,
            noticeReminder: Boolean,
        ) = viewModelScope.launch {
            if (mutableUiState.value.isNotificationSettingsUpdating || !mutableUiState.value.hasProfile) {
                return@launch
            }
            notificationSettingsRevision++
            mutableUiState.value = mutableUiState.value.copy(isNotificationSettingsUpdating = true)
            try {
                when (val result = updateNotificationSettings(dueDateReminder, newBookReminder, noticeReminder)) {
                    is NetworkResult.Success -> {
                        mutableUiState.value = mutableUiState.value.copy(notificationSettings = result.data)
                    }

                    is NetworkResult.Failure -> {
                        mutableUiState.value =
                            mutableUiState.value.copy(
                                errorMessage = result.error.toUiMessage(),
                            )
                    }
                }
            } finally {
                notificationSettingsRevision++
                mutableUiState.value = mutableUiState.value.copy(isNotificationSettingsUpdating = false)
            }
        }

        /**
         * 회원 탈퇴를 서버에 요청하고, 접수에 성공하면 이 기기의 FCM 토큰을 해제한 뒤 onSuccess로 세션 종료를 위임한다.
         * onSuccess는 호출부(향후 UI)가 BookOnSessionViewModel.logout()과 동일한 세션 종료 콜백을 넘겨야 한다.
         * 서버 delete-request 엔드포인트가 아직 없어(백엔드 미구현) 현재는 항상 실패로 응답한다.
         */
        fun requestAccountDeletion(
            reason: String? = null,
            onSuccess: () -> Unit,
        ) = viewModelScope.launch {
            if (mutableUiState.value.isAccountDeletionInProgress) {
                return@launch
            }

            mutableUiState.value =
                mutableUiState.value.copy(
                    isAccountDeletionInProgress = true,
                    accountDeletionErrorMessage = null,
                )

            when (val result = requestAccountDeletionUseCase(reason)) {
                is NetworkResult.Success -> {
                    clearFcmTokenOnLogoutUseCase()
                    mutableUiState.value = mutableUiState.value.copy(isAccountDeletionInProgress = false)
                    onSuccess()
                }

                is NetworkResult.Failure -> {
                    mutableUiState.value =
                        mutableUiState.value.copy(
                            isAccountDeletionInProgress = false,
                            accountDeletionErrorMessage = result.error.toUiMessage(),
                        )
                }
            }
        }

        /** read365 세션 없음(4014)은 앱 로그아웃이 아닌 연동 필요 상태로 표시한다. */
        private fun refreshRead365Link() {
            if (read365RefreshJob?.isActive == true) {
                return
            }

            read365RefreshJob =
                viewModelScope.launch {
                    mutableUiState.value =
                        mutableUiState.value.copy(isReadingMarathonLoading = true)
                    when (val result = getRead365MyInfo()) {
                        is NetworkResult.Success -> {
                            mutableUiState.value =
                                mutableUiState.value.copy(
                                    isReadingMarathonLinked = true,
                                    isReadingMarathonStatusKnown = true,
                                    isReadingMarathonLoading = false,
                                )
                        }

                        is NetworkResult.Failure -> {
                            val isLinkRequired = (result.error as? NetworkError.Http)?.errorCode == 4014
                            mutableUiState.value =
                                mutableUiState.value.copy(
                                    isReadingMarathonLinked =
                                        if (isLinkRequired) false else mutableUiState.value.isReadingMarathonLinked,
                                    isReadingMarathonStatusKnown =
                                        isLinkRequired || mutableUiState.value.isReadingMarathonStatusKnown,
                                    isReadingMarathonLoading = false,
                                )
                        }
                    }
                }
        }
    }

private fun NetworkError.toUiMessage(): BookOnUiMessage =
    when (this) {
        is NetworkError.Http -> BookOnUiMessage.Dynamic(message)
        else -> BookOnUiMessage.Resource(R.string.error_load_my_page)
    }

private fun NetworkError.toProfileImageUiMessage(): BookOnUiMessage =
    when (this) {
        is NetworkError.Http -> BookOnUiMessage.Dynamic(message)
        else -> BookOnUiMessage.Resource(R.string.error_upload_profile_image)
    }
