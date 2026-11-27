package com.foodgo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.local.entity.OrderItemSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY createdAtEpochMs DESC")
    fun observeOrdersForCustomer(customerId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    fun observeOrderById(orderId: String): Flow<OrderEntity?>

    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: String): OrderEntity?

    @Query("SELECT * FROM order_item_snapshots WHERE orderId = :orderId ORDER BY foodNameSnapshot ASC")
    fun observeOrderItems(orderId: String): Flow<List<OrderItemSnapshotEntity>>

    @Query("SELECT * FROM order_item_snapshots WHERE orderId = :orderId ORDER BY foodNameSnapshot ASC")
    suspend fun getOrderItems(orderId: String): List<OrderItemSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrders(orders: List<OrderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrderItems(items: List<OrderItemSnapshotEntity>)

    @Transaction
    suspend fun insertOrderWithSnapshots(order: OrderEntity, items: List<OrderItemSnapshotEntity>) {
        upsertOrder(order)
        upsertOrderItems(items)
    }

    @Query(
        "UPDATE orders SET status = :status, paymentStatus = :paymentStatus, " +
            "updatedAtEpochMs = :updatedAt, nextTransitionAtEpochMs = :nextTransitionAt, " +
            "cancellationReason = :cancellationReason WHERE orderId = :orderId"
    )
    suspend fun updateOrderProgress(
        orderId: String,
        status: String,
        paymentStatus: String,
        updatedAt: Long,
        nextTransitionAt: Long?,
        cancellationReason: String?
    )

    @Query("UPDATE orders SET hasReview = 1 WHERE orderId = :orderId")
    suspend fun markOrderReviewed(orderId: String)

    @Query("DELETE FROM orders WHERE customerId = :customerId")
    suspend fun clearLocalOrdersForCustomer(customerId: String)
}
