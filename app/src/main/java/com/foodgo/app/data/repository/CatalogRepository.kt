package com.foodgo.app.data.repository

import androidx.room.withTransaction
import com.foodgo.app.data.local.FoodGoDatabase
import com.foodgo.app.data.local.dao.CouponDao
import com.foodgo.app.data.local.dao.FoodItemDao
import com.foodgo.app.data.local.dao.RestaurantDao
import com.foodgo.app.data.local.entity.CategoryEntity
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.data.seed.CatalogSeeder
import com.foodgo.app.data.seed.SeedResult
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogRepository @Inject constructor(
    private val database: FoodGoDatabase,
    private val restaurantDao: RestaurantDao,
    private val foodItemDao: FoodItemDao,
    private val couponDao: CouponDao,
    private val catalogSeeder: CatalogSeeder,
    private val firestore: FirebaseFirestore?
) {
    fun observeRestaurants(): Flow<List<RestaurantEntity>> = restaurantDao.observeAll()

    fun observeRestaurantById(restaurantId: String): Flow<RestaurantEntity?> =
        restaurantDao.observeById(restaurantId)

    suspend fun getRestaurantById(restaurantId: String): RestaurantEntity? =
        restaurantDao.getById(restaurantId)

    fun observeAllFoodItems(): Flow<List<FoodItemEntity>> = foodItemDao.observeAllFoodItems()

    fun observeAllCategories(): Flow<List<CategoryEntity>> = foodItemDao.observeAllCategories()

    fun observeCategories(restaurantId: String): Flow<List<CategoryEntity>> =
        foodItemDao.observeCategories(restaurantId)

    fun observeFoodItems(restaurantId: String): Flow<List<FoodItemEntity>> =
        foodItemDao.observeByRestaurant(restaurantId)

    fun observeFoodItemById(foodId: String): Flow<FoodItemEntity?> =
        foodItemDao.observeById(foodId)

    suspend fun getFoodItemById(foodId: String): FoodItemEntity? =
        foodItemDao.getById(foodId)

    fun observeActiveCoupons(): Flow<List<CouponEntity>> = couponDao.observeActiveCoupons()

    fun searchFoodItems(query: String): Flow<List<FoodItemEntity>> =
        foodItemDao.searchByQuery(query)

    suspend fun getFoodItemCount(): Int = foodItemDao.count()

    suspend fun initializeCatalog() {
        catalogSeeder.ensureLocalSeeded()
    }

    suspend fun seedFirestoreIfNeeded(): SeedResult = catalogSeeder.seedFirestoreIfNeeded()

    /**
     * Refreshes catalog entities from Firestore only when the 6-hour Spark TTL has expired
     * or [force] is explicitly requested by the user.
     */
    suspend fun syncFromFirestoreIfStale(force: Boolean = false): Boolean {
        catalogSeeder.ensureLocalSeeded()
        val db = firestore ?: return false

        val now = System.currentTimeMillis()
        val latestSyncedAt = restaurantDao.latestSyncedAtEpochMs() ?: 0L
        if (!force && latestSyncedAt > 0L && (now - latestSyncedAt) < SYNC_TTL_MS) {
            return false
        }

        return try {
            val restaurantSnap = db.collection(FirestoreCollections.RESTAURANTS)
                .limit(MAX_RESTAURANT_SYNC_LIMIT)
                .get()
                .await()

            if (restaurantSnap.isEmpty) {
                return false
            }

            val restaurants = restaurantSnap.documents.mapNotNull { it.toRestaurantEntity(now) }

            val couponSnap = db.collection(FirestoreCollections.COUPONS)
                .limit(MAX_COUPON_SYNC_LIMIT)
                .get()
                .await()
            val coupons = couponSnap.documents.mapNotNull { it.toCouponEntity() }

            val foodSnap = db.collection(FirestoreCollections.FOOD_ITEMS)
                .limit(MAX_FOOD_ITEM_SYNC_LIMIT)
                .get()
                .await()
            val foodItems = foodSnap.documents.mapNotNull { it.toFoodItemEntity() }

            database.withTransaction {
                if (restaurants.isNotEmpty()) restaurantDao.upsertAll(restaurants)
                if (coupons.isNotEmpty()) couponDao.upsertAll(coupons)
                if (foodItems.isNotEmpty()) foodItemDao.upsertFoodItems(foodItems)
            }
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            false
        }
    }

    private fun DocumentSnapshot.toRestaurantEntity(syncedAtEpochMs: Long): RestaurantEntity? {
        val rid = getString("restaurantId") ?: id
        val name = getString("name") ?: return null
        val pinCodes = (get("servicePinCodes") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val cuisines = (get("cuisines") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()

        return RestaurantEntity(
            restaurantId = rid,
            name = name,
            description = getString("description").orEmpty(),
            address = getString("address").orEmpty(),
            locality = getString("locality").orEmpty(),
            city = getString("city") ?: "Siliguri",
            servicePinCodesCsv = pinCodes.joinToString(","),
            cuisinesCsv = cuisines.joinToString(","),
            costForTwo = (getLong("costForTwo") ?: 0L).toInt(),
            ratingAvg = getDouble("ratingAvg") ?: 0.0,
            ratingCount = getString("ratingCount").orEmpty(),
            imageKey = getString("imageKey") ?: "food_placeholder",
            status = getString("status") ?: FirestoreCollections.STATUS_ACTIVE,
            vegOnly = getBoolean("vegOnly") ?: false,
            syncedAtEpochMs = syncedAtEpochMs
        )
    }

    private fun DocumentSnapshot.toFoodItemEntity(): FoodItemEntity? {
        val fid = getString("foodId") ?: id
        val rid = getString("restaurantId") ?: return null
        val cid = getString("categoryId") ?: return null
        val name = getString("name") ?: return null
        return FoodItemEntity(
            foodId = fid,
            restaurantId = rid,
            categoryId = cid,
            name = name,
            description = getString("description").orEmpty(),
            price = getDouble("price") ?: 0.0,
            imageKey = getString("imageKey") ?: "food_placeholder",
            isVeg = getBoolean("isVeg") ?: true,
            availability = getBoolean("availability") ?: true
        )
    }

    private fun DocumentSnapshot.toCouponEntity(): CouponEntity? {
        val cid = getString("couponId") ?: id
        val code = getString("code") ?: return null
        return CouponEntity(
            couponId = cid,
            code = code,
            description = getString("description").orEmpty(),
            discountType = getString("discountType") ?: return null,
            discountValue = getDouble("discountValue") ?: 0.0,
            minOrderAmount = getDouble("minOrderAmount") ?: 0.0,
            maxDiscount = getDouble("maxDiscount") ?: 0.0,
            expiryEpochMs = getLong("expiryEpochMs") ?: 0L,
            usageLimit = (getLong("usageLimit") ?: 0L).toInt(),
            usedCount = (getLong("usedCount") ?: 0L).toInt(),
            status = getString("status") ?: FirestoreCollections.STATUS_ACTIVE
        )
    }

    companion object {
        private const val SYNC_TTL_MS = 6L * 60L * 60L * 1000L
        private const val MAX_RESTAURANT_SYNC_LIMIT = 60L
        private const val MAX_COUPON_SYNC_LIMIT = 30L
        private const val MAX_FOOD_ITEM_SYNC_LIMIT = 500L
    }
}
