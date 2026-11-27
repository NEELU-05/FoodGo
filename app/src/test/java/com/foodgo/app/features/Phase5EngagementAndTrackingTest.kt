package com.foodgo.app.features

import com.foodgo.app.core.domain.OrderStateMachine
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.remote.firestore.FirestoreComplaintDataSource
import com.foodgo.app.data.repository.ComplaintRepositoryImpl
import com.foodgo.app.domain.model.ComplaintCategory
import com.foodgo.app.domain.model.ThemeModeOption
import com.foodgo.app.domain.usecase.CheckReviewEligibilityUseCase
import com.foodgo.app.features.tracking.OrderTrackingViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5EngagementAndTrackingTest {

    private val eligibilityUseCase = CheckReviewEligibilityUseCase()
    private val fixedTime = object : TimeProvider {
        override fun nowEpochMs(): Long = 1_750_000_000_000L
    }

    private fun sampleOrder(
        status: String = OrderStatus.DELIVERED.wireValue,
        hasReview: Boolean = false
    ) = OrderEntity(
        orderId = "FG_TEST_1",
        customerId = "uid_1",
        restaurantId = "res_1",
        restaurantName = "Darjeeling Momos",
        status = status,
        paymentMethod = "COD",
        paymentStatus = "COD_COLLECTED",
        subtotalPaise = 25000L,
        discountPaise = 0L,
        deliveryFeePaise = 2000L,
        taxPaise = 1250L,
        totalPaise = 28250L,
        couponCode = null,
        recipientName = "Aarav",
        deliveryAddressSummary = "Home: Hill Cart Road, Siliguri - 734001",
        deliveryPinCode = "734001",
        createdAtEpochMs = 1_700_000_000_000L,
        updatedAtEpochMs = 1_700_000_100_000L,
        nextTransitionAtEpochMs = null,
        cancellationReason = null,
        demoFlag = false,
        hasReview = hasReview,
        syncState = "LOCAL_ONLY"
    )

    @Test
    fun `review eligibility is granted only for delivered and unreviewed orders`() {
        assertTrue(eligibilityUseCase(sampleOrder(OrderStatus.DELIVERED.wireValue, false)).isEligible)
        assertFalse(eligibilityUseCase(sampleOrder(OrderStatus.DELIVERED.wireValue, true)).isEligible)
        assertFalse(eligibilityUseCase(sampleOrder(OrderStatus.ORDER_PLACED.wireValue, false)).isEligible)
        assertFalse(eligibilityUseCase(sampleOrder(OrderStatus.CANCELLED.wireValue, false)).isEligible)
        assertFalse(eligibilityUseCase(sampleOrder(OrderStatus.PAYMENT_FAILED.wireValue, false)).isEligible)
        assertFalse(eligibilityUseCase(null).isEligible)
    }

    @Test
    fun `tracking timeline maps all 7 active progression steps accurately`() {
        val preparingTimeline = OrderTrackingViewModel.buildTimeline(OrderStatus.PREPARING)
        assertEquals(7, preparingTimeline.size)
        assertEquals(OrderStateMachine.ACTIVE_PROGRESSION, preparingTimeline.map { it.status })
        assertTrue(preparingTimeline[0].isCompleted)
        assertTrue(preparingTimeline[1].isCompleted)
        assertTrue(preparingTimeline[2].isCompleted)
        assertTrue(preparingTimeline[2].isCurrent)
        assertFalse(preparingTimeline[3].isCompleted)

        val cancelledTimeline = OrderTrackingViewModel.buildTimeline(OrderStatus.CANCELLED)
        assertTrue(cancelledTimeline.none { it.isCompleted })
        assertTrue(cancelledTimeline.none { it.isCurrent })
    }

    @Test
    fun `complaint repository enforces minimum description length and creates submitted ticket offline`() = runTest {
        val repo = ComplaintRepositoryImpl(
            remoteDataSource = FirestoreComplaintDataSource(firestore = null),
            timeProvider = fixedTime
        )

        val shortErr = repo.submitComplaint(
            userId = "uid_1",
            orderId = "FG_TEST_1",
            category = ComplaintCategory.LATE_DELIVERY,
            description = "too short"
        )
        assertTrue(shortErr is AppResult.Error)

        val ok = repo.submitComplaint(
            userId = "uid_1",
            orderId = "FG_TEST_1",
            category = ComplaintCategory.MISSING_ITEM,
            description = "One plate of Veg Momos was missing from the parcel."
        )
        assertTrue(ok is AppResult.Success)
        val item = (ok as AppResult.Success).data
        assertEquals("Missing item", item.category)
        assertEquals("Submitted", item.status)
        assertEquals("FG_TEST_1", item.orderId)
    }

    @Test
    fun `theme mode wire mapping handles valid and unknown inputs safely`() {
        assertEquals(ThemeModeOption.DARK, ThemeModeOption.fromWire("DARK"))
        assertEquals(ThemeModeOption.LIGHT, ThemeModeOption.fromWire("LIGHT"))
        assertEquals(ThemeModeOption.SYSTEM, ThemeModeOption.fromWire("UNKNOWN"))
        assertEquals(ThemeModeOption.SYSTEM, ThemeModeOption.fromWire(null))
    }
}
