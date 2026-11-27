package com.foodgo.app.data.remote.firestore

import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.domain.PaymentMethod
import com.foodgo.app.core.domain.PaymentStatus
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.local.entity.OrderItemSnapshotEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreOrderDataSource @Inject constructor(
    private val firestore: FirebaseFirestore?
) {
    val isAvailable: Boolean get() = firestore != null

    suspend fun writeOrderBatch(
        order: OrderEntity,
        items: List<OrderItemSnapshotEntity>,
        paymentId: String
    ) {
        val db = requireNotNull(firestore) { "Firestore is not configured" }
        val batch = db.batch()

        val orderRef = db.collection(FirestoreCollections.ORDERS).document(order.orderId)
        val orderPayload = hashMapOf<String, Any>(
            "orderId" to order.orderId,
            "customerId" to order.customerId,
            "restaurantId" to order.restaurantId,
            "restaurantName" to order.restaurantName,
            "status" to order.status,
            "paymentMethod" to order.paymentMethod,
            "paymentStatus" to order.paymentStatus,
            "subtotal" to paiseToRupees(order.subtotalPaise),
            "discount" to paiseToRupees(order.discountPaise),
            "deliveryFee" to paiseToRupees(order.deliveryFeePaise),
            "tax" to paiseToRupees(order.taxPaise),
            "total" to paiseToRupees(order.totalPaise),
            "recipientName" to order.recipientName,
            "deliveryAddressSummary" to order.deliveryAddressSummary,
            "deliveryPinCode" to order.deliveryPinCode,
            "demoFlag" to order.demoFlag,
            "createdAtEpochMs" to order.createdAtEpochMs,
            "updatedAtEpochMs" to order.updatedAtEpochMs
        )
        order.couponCode?.let { orderPayload["couponCode"] = it }
        order.nextTransitionAtEpochMs?.let { orderPayload["nextTransitionAtEpochMs"] = it }
        batch.set(orderRef, orderPayload)

        items.forEach { snap ->
            val itemRef = db.collection(FirestoreCollections.ORDER_ITEMS).document(snap.itemSnapshotId)
            batch.set(
                itemRef,
                mapOf(
                    "orderItemId" to snap.itemSnapshotId,
                    "orderId" to snap.orderId,
                    "customerId" to order.customerId,
                    "foodId" to snap.foodItemId,
                    "foodName" to snap.foodNameSnapshot,
                    "imageKey" to snap.imageAssetKey,
                    "priceSnapshot" to paiseToRupees(snap.unitPricePaise),
                    "quantity" to snap.quantity,
                    "lineTotal" to paiseToRupees(snap.lineTotalPaise),
                    "isVeg" to snap.isVeg
                )
            )
        }

        val paymentRef = db.collection(FirestoreCollections.PAYMENTS).document(paymentId)
        batch.set(
            paymentRef,
            mapOf(
                "paymentId" to paymentId,
                "orderId" to order.orderId,
                "customerId" to order.customerId,
                "method" to order.paymentMethod,
                "status" to order.paymentStatus,
                "amount" to paiseToRupees(order.totalPaise),
                "demoFlag" to order.demoFlag,
                "createdAtEpochMs" to order.createdAtEpochMs
            )
        )

        batch.commit().await()
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        newPaymentStatus: PaymentStatus,
        paymentMethod: String,
        updatedAtEpochMs: Long,
        nextTransitionAtEpochMs: Long?,
        cancellationReason: String?
    ) {
        val db = requireNotNull(firestore) { "Firestore is not configured" }
        val orderRef = db.collection(FirestoreCollections.ORDERS).document(orderId)
        val updates = hashMapOf<String, Any>(
            "status" to newStatus.wireValue,
            "paymentStatus" to newPaymentStatus.name,
            "updatedAtEpochMs" to updatedAtEpochMs
        )
        if (nextTransitionAtEpochMs != null) {
            updates["nextTransitionAtEpochMs"] = nextTransitionAtEpochMs
        }
        if (!cancellationReason.isNullOrBlank()) {
            updates["cancellationReason"] = cancellationReason
        }
        orderRef.update(updates).await()

        // If COD just delivered, update Payments doc matching firestore.rules:135-140
        if (newStatus == OrderStatus.DELIVERED &&
            paymentMethod == PaymentMethod.COD.name &&
            newPaymentStatus == PaymentStatus.COD_COLLECTED
        ) {
            val paySnap = db.collection(FirestoreCollections.PAYMENTS)
                .whereEqualTo("orderId", orderId)
                .limit(1L)
                .get()
                .await()
            paySnap.documents.firstOrNull()?.reference?.update(
                mapOf("status" to PaymentStatus.COD_COLLECTED.name)
            )?.await()
        }
    }

    suspend fun fetchCustomerOrders(customerId: String): List<OrderEntity> {
        val db = firestore ?: return emptyList()
        val snap = db.collection(FirestoreCollections.ORDERS)
            .whereEqualTo("customerId", customerId)
            .orderBy("createdAtEpochMs", Query.Direction.DESCENDING)
            .limit(40L)
            .get()
            .await()

        return snap.documents.mapNotNull { doc ->
            val orderId = doc.getString("orderId") ?: doc.id
            val restaurantId = doc.getString("restaurantId") ?: return@mapNotNull null
            val restaurantName = doc.getString("restaurantName") ?: return@mapNotNull null
            val status = doc.getString("status") ?: return@mapNotNull null
            OrderEntity(
                orderId = orderId,
                customerId = doc.getString("customerId") ?: customerId,
                restaurantId = restaurantId,
                restaurantName = restaurantName,
                status = status,
                paymentMethod = doc.getString("paymentMethod") ?: PaymentMethod.COD.name,
                paymentStatus = doc.getString("paymentStatus") ?: PaymentStatus.PENDING.name,
                subtotalPaise = rupeesToPaise(doc.getDouble("subtotal") ?: 0.0),
                discountPaise = rupeesToPaise(doc.getDouble("discount") ?: 0.0),
                deliveryFeePaise = rupeesToPaise(doc.getDouble("deliveryFee") ?: 0.0),
                taxPaise = rupeesToPaise(doc.getDouble("tax") ?: 0.0),
                totalPaise = rupeesToPaise(doc.getDouble("total") ?: 0.0),
                couponCode = doc.getString("couponCode"),
                recipientName = doc.getString("recipientName").orEmpty(),
                deliveryAddressSummary = doc.getString("deliveryAddressSummary").orEmpty(),
                deliveryPinCode = doc.getString("deliveryPinCode").orEmpty(),
                createdAtEpochMs = doc.getLong("createdAtEpochMs") ?: 0L,
                updatedAtEpochMs = doc.getLong("updatedAtEpochMs") ?: 0L,
                nextTransitionAtEpochMs = doc.getLong("nextTransitionAtEpochMs"),
                cancellationReason = doc.getString("cancellationReason"),
                demoFlag = doc.getBoolean("demoFlag") ?: false,
                hasReview = doc.getBoolean("hasReview") ?: false,
                syncState = "SYNCED"
            )
        }
    }

    private fun paiseToRupees(paise: Long): Double =
        BigDecimal.valueOf(paise).divide(BigDecimal(100), 2, RoundingMode.HALF_UP).toDouble()

    private fun rupeesToPaise(rupees: Double): Long =
        BigDecimal.valueOf(rupees).multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
}
