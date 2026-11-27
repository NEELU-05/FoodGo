package com.foodgo.app.features.reviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.domain.model.ReviewItem
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.OrderRepository
import com.foodgo.app.domain.repository.ReviewRepository
import com.foodgo.app.domain.usecase.CheckReviewEligibilityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RestaurantReviewUiState(
    val orderId: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val isEligible: Boolean = true,
    val eligibilityReason: String? = null,
    val existingReviews: List<ReviewItem> = emptyList(),
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val submittedSuccess: Boolean = false
)

@HiltViewModel
class RestaurantReviewViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val orderRepository: OrderRepository,
    private val reviewRepository: ReviewRepository,
    private val checkReviewEligibility: CheckReviewEligibilityUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RestaurantReviewUiState())
    val uiState: StateFlow<RestaurantReviewUiState> = _uiState.asStateFlow()

    fun load(orderId: String, restaurantId: String, restaurantName: String) {
        viewModelScope.launch {
            val order = orderRepository.getOrder(orderId)
            val eligibility = checkReviewEligibility(order)
            _uiState.update {
                it.copy(
                    orderId = orderId,
                    restaurantId = restaurantId,
                    restaurantName = restaurantName,
                    isEligible = eligibility.isEligible,
                    eligibilityReason = eligibility.reason
                )
            }
            when (val res = reviewRepository.fetchRestaurantReviews(restaurantId)) {
                is AppResult.Success -> _uiState.update { it.copy(existingReviews = res.data) }
                else -> Unit
            }
        }
    }

    fun setRating(stars: Int) {
        _uiState.update { it.copy(rating = stars.coerceIn(1, 5), errorMessage = null) }
    }

    fun updateComment(value: String) {
        _uiState.update { it.copy(comment = value, errorMessage = null) }
    }

    fun submitReview() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val session = authRepository.observeSession()
        viewModelScope.launch {
            val currentSession = session.firstOrNull()
            val uid = currentSession?.user?.userId
            if (uid == null) {
                _uiState.update { it.copy(errorMessage = "Sign in to submit a restaurant review.") }
                return@launch
            }
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (
                val res = reviewRepository.submitReview(
                    orderId = state.orderId,
                    restaurantId = state.restaurantId,
                    userId = uid,
                    authorName = currentSession.user.name,
                    rating = state.rating,
                    comment = state.comment
                )
            ) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submittedSuccess = true,
                        isEligible = false,
                        existingReviews = listOf(res.data) + it.existingReviews
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.message)
                }
                AppResult.FirebaseNotConfigured -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = "Firebase is unavailable.")
                }
            }
        }
    }
}
