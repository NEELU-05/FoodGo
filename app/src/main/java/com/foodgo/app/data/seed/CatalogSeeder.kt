package com.foodgo.app.data.seed

import android.content.Context
import androidx.room.withTransaction
import com.foodgo.app.data.local.FoodGoDatabase
import com.foodgo.app.data.local.entity.CategoryEntity
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.data.remote.dto.SeedCatalogPayload
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SeedResult {
    data object AlreadySeeded : SeedResult
    data class Seeded(val totalOperations: Int) : SeedResult
    data object FirebaseNotConfigured : SeedResult
    data object AuthRequired : SeedResult
    data class Error(val message: String) : SeedResult
}

@Singleton
class CatalogSeeder @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: FoodGoDatabase,
    private val auth: FirebaseAuth?,
    private val firestore: FirebaseFirestore?
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val localSeedMutex = Mutex()

    suspend fun ensureLocalSeeded() {
        localSeedMutex.withLock {
            withContext(Dispatchers.IO) {
                if (database.restaurantDao().count() > 0) return@withContext

                val payload = loadSeedPayload()
                val now = System.currentTimeMillis()

                val restaurants = payload.restaurants.map { dto ->
                    RestaurantEntity(
                        restaurantId = dto.restaurantId,
                        name = dto.name,
                        description = dto.description,
                        address = dto.address,
                        locality = dto.locality,
                        city = dto.city,
                        servicePinCodesCsv = dto.servicePinCodes.joinToString(","),
                        cuisinesCsv = dto.cuisines.joinToString(","),
                        costForTwo = dto.costForTwo,
                        ratingAvg = dto.ratingAvg,
                        ratingCount = dto.ratingCount,
                        imageKey = dto.imageKey,
                        status = dto.status,
                        vegOnly = dto.vegOnly,
                        syncedAtEpochMs = now
                    )
                }

                val categories = payload.categories.map { dto ->
                    CategoryEntity(
                        categoryId = dto.categoryId,
                        restaurantId = dto.restaurantId,
                        categoryName = dto.categoryName,
                        sortOrder = dto.sortOrder
                    )
                }

                val foodItems = payload.foodItems.map { dto ->
                    FoodItemEntity(
                        foodId = dto.foodId,
                        restaurantId = dto.restaurantId,
                        categoryId = dto.categoryId,
                        name = dto.name,
                        description = dto.description,
                        price = dto.price,
                        imageKey = dto.imageKey,
                        isVeg = dto.isVeg,
                        availability = dto.availability
                    )
                }

                val coupons = payload.coupons.map { dto ->
                    CouponEntity(
                        couponId = dto.couponId,
                        code = dto.code,
                        description = dto.description,
                        discountType = dto.discountType,
                        discountValue = dto.discountValue,
                        minOrderAmount = dto.minOrderAmount,
                        maxDiscount = dto.maxDiscount,
                        expiryEpochMs = dto.expiryEpochMs,
                        usageLimit = dto.usageLimit,
                        usedCount = dto.usedCount,
                        status = dto.status
                    )
                }

                database.withTransaction {
                    database.restaurantDao().upsertAll(restaurants)
                    database.foodItemDao().upsertCategories(categories)
                    database.foodItemDao().upsertFoodItems(foodItems)
                    database.couponDao().upsertAll(coupons)
                }
            }
        }
    }

    suspend fun seedFirestoreIfNeeded(): SeedResult {
        ensureLocalSeeded()

        val db = firestore ?: return SeedResult.FirebaseNotConfigured
        val currentUser = auth?.currentUser ?: return SeedResult.AuthRequired

        return try {
            val metaRef = db.collection(FirestoreCollections.APP_META)
                .document(FirestoreCollections.DOC_CATALOG_SEEDED)
            val metaSnap = metaRef.get().await()
            if (metaSnap.exists()) {
                return SeedResult.AlreadySeeded
            }

            val payload = withContext(Dispatchers.IO) { loadSeedPayload() }
            val writes = buildList<Pair<DocumentReference, Map<String, Any>>> {
                payload.restaurants.forEach { restaurant ->
                    val ref = db.collection(FirestoreCollections.RESTAURANTS)
                        .document(restaurant.restaurantId)
                    add(
                        ref to mapOf(
                            "restaurantId" to restaurant.restaurantId,
                            "name" to restaurant.name,
                            "description" to restaurant.description,
                            "address" to restaurant.address,
                            "locality" to restaurant.locality,
                            "city" to restaurant.city,
                            "servicePinCodes" to restaurant.servicePinCodes,
                            "cuisines" to restaurant.cuisines,
                            "costForTwo" to restaurant.costForTwo,
                            "ratingAvg" to restaurant.ratingAvg,
                            "ratingCount" to restaurant.ratingCount,
                            "imageKey" to restaurant.imageKey,
                            "status" to restaurant.status,
                            "vegOnly" to restaurant.vegOnly
                        )
                    )
                }

                payload.categories.forEach { category ->
                    val ref = db.collection(FirestoreCollections.CATEGORIES)
                        .document(category.categoryId)
                    add(
                        ref to mapOf(
                            "categoryId" to category.categoryId,
                            "restaurantId" to category.restaurantId,
                            "categoryName" to category.categoryName,
                            "sortOrder" to category.sortOrder
                        )
                    )
                }

                payload.foodItems.forEach { item ->
                    val ref = db.collection(FirestoreCollections.FOOD_ITEMS)
                        .document(item.foodId)
                    add(
                        ref to mapOf(
                            "foodId" to item.foodId,
                            "restaurantId" to item.restaurantId,
                            "categoryId" to item.categoryId,
                            "name" to item.name,
                            "description" to item.description,
                            "price" to item.price,
                            "imageKey" to item.imageKey,
                            "isVeg" to item.isVeg,
                            "availability" to item.availability
                        )
                    )
                }

                payload.coupons.forEach { coupon ->
                    val ref = db.collection(FirestoreCollections.COUPONS)
                        .document(coupon.couponId)
                    add(
                        ref to mapOf(
                            "couponId" to coupon.couponId,
                            "code" to coupon.code,
                            "description" to coupon.description,
                            "discountType" to coupon.discountType,
                            "discountValue" to coupon.discountValue,
                            "minOrderAmount" to coupon.minOrderAmount,
                            "maxDiscount" to coupon.maxDiscount,
                            "expiryEpochMs" to coupon.expiryEpochMs,
                            "usageLimit" to coupon.usageLimit,
                            "usedCount" to coupon.usedCount,
                            "status" to coupon.status
                        )
                    )
                }

                // Write AppMeta/catalog_seeded in the final batch so earlier batches pass !exists() rule
                add(
                    metaRef to mapOf(
                        "seeded" to true,
                        "version" to payload.version,
                        "city" to payload.city,
                        "restaurantCount" to payload.restaurants.size,
                        "categoryCount" to payload.categories.size,
                        "foodItemCount" to payload.foodItems.size,
                        "couponCount" to payload.coupons.size,
                        "seededByUid" to currentUser.uid,
                        "seededAtEpochMs" to System.currentTimeMillis()
                    )
                )
            }

            writes.chunked(MAX_BATCH_OPS).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, data) ->
                    batch.set(ref, data)
                }
                batch.commit().await()
            }

            SeedResult.Seeded(totalOperations = writes.size)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            SeedResult.Error(e.message ?: "Firestore seeding failed")
        }
    }

    private fun loadSeedPayload(): SeedCatalogPayload {
        val rawJson = context.assets.open(SEED_ASSET_NAME)
            .bufferedReader()
            .use { it.readText() }
        return json.decodeFromString(SeedCatalogPayload.serializer(), rawJson)
    }

    companion object {
        const val SEED_ASSET_NAME = "zomato_siliguri_seed.json"
        const val MAX_BATCH_OPS = 450
    }
}
