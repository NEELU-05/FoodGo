package com.foodgo.app.features.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.entity.NotificationEntity
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val notifications: List<NotificationEntity> = emptyList(),
    val unreadCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    val uiState: StateFlow<NotificationsUiState> = authRepository.observeSession()
        .flatMapLatest { session ->
            val uid = session.user?.userId ?: return@flatMapLatest flowOf(emptyList())
            notificationRepository.observeNotifications(uid)
        }
        .map { list ->
            NotificationsUiState(
                notifications = list,
                unreadCount = list.count { !it.isRead }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState())

    init {
        val uid = authRepository.currentUserId()
        if (uid != null) {
            viewModelScope.launch {
                notificationRepository.syncFromRemote(uid)
            }
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
        }
    }

    fun markAllAsRead() {
        val uid = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            notificationRepository.markAllAsRead(uid)
        }
    }
}
