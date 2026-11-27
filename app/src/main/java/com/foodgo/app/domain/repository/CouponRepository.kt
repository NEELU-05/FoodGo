package com.foodgo.app.domain.repository

import com.foodgo.app.core.domain.CouponDiscountType
import com.foodgo.app.core.domain.CouponSpec
import com.foodgo.app.core.domain.CouponValidationResult
import com.foodgo.app.core.domain.CouponValidator
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.dao.CouponDao
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

interface CouponRepository {
    val appliedCouponCode: StateFlow<String?>
    fun observeActiveCoupons(): Flow<List<CouponEntity>>
    suspend fun getCouponByCode(code: String): CouponEntity?
    suspend fun syncRemoteCouponsIfSignedIn()
    suspend fun validateAndApplyCoupon(code: String, subtotal: Double): CouponValidationResult
    fun clearAppliedCoupon()
}

fun CouponEntity.toCouponSpec(): CouponSpec? {
    val type = CouponDiscountType.fromString(discountType) ?: return null
    return CouponSpec(
        code = code,
        discountType = type,
        discountValue = discountValue,
        minOrderAmount = minOrderAmount,
        maxDiscount = maxDiscount,
        expiryEpochMs = expiryEpochMs,
        usageLimit = usageLimit,
        usedCount = usedCount,
        isActive = status == FirestoreCollections.STATUS_ACTIVE
    )
}

@Singleton
class CouponRepositoryImpl @Inject constructor(
    private val couponDao: CouponDao,
    private val authRepository: AuthRepository,
    private val firestore: FirebaseFirestore?,
    private val timeProvider: TimeProvider
) : CouponRepository {

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    override val appliedCouponCode: StateFlow<String?> = _appliedCouponCode.asStateFlow()

    override fun observeActiveCoupons(): Flow<List<CouponEntity>> = couponDao.observeActiveCoupons()

    override suspend fun getCouponByCode(code: String): CouponEntity? =
        couponDao.getByCode(code.trim().uppercase())

    override suspend fun syncRemoteCouponsIfSignedIn() {
        if (authRepository.currentUserId() == null) return
        val db = firestore ?: return
        try {
            val snap = db.collection(FirestoreCollections.COUPONS).limit(30L).get().await()
            if (snap.isEmpty) return
            val remote = snap.documents.mapNotNull { doc ->
                val code = doc.getString("code") ?: return@mapNotNull null
                val type = doc.getString("discountType") ?: return@mapNotNull null
                CouponEntity(
                    couponId = doc.getString("couponId") ?: doc.id,
                    code = code,
                    description = doc.getString("description").orEmpty(),
                    discountType = type,
                    discountValue = doc.getDouble("discountValue") ?: 0.0,
                    minOrderAmount = doc.getDouble("minOrderAmount") ?: 0.0,
                    maxDiscount = doc.getDouble("maxDiscount") ?: 0.0,
                    expiryEpochMs = doc.getLong("expiryEpochMs") ?: 0L,
                    usageLimit = (doc.getLong("usageLimit") ?: 0L).toInt(),
                    usedCount = (doc.getLong("usedCount") ?: 0L).toInt(),
                    status = doc.getString("status") ?: FirestoreCollections.STATUS_ACTIVE
                )
            }
            if (remote.isNotEmpty()) couponDao.upsertAll(remote)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            // Retain local Room seed coupons cleanly
        }
    }

    override suspend fun validateAndApplyCoupon(code: String, subtotal: Double): CouponValidationResult {
        val normalized = code.trim().uppercase()
        val entity = couponDao.getByCode(normalized)
            ?: return CouponValidationResult.Invalid(
                reason = com.foodgo.app.core.domain.CouponInvalidReason.INACTIVE,
                message = "Coupon code '$normalized' was not found."
            )
        val spec = entity.toCouponSpec()
            ?: return CouponValidationResult.Invalid(
                reason = com.foodgo.app.core.domain.CouponInvalidReason.INVALID_DISCOUNT_CONFIG,
                message = "Coupon configuration is invalid."
            )

        val result = CouponValidator.validate(spec, subtotal, timeProvider.nowEpochMs())
        if (result is CouponValidationResult.Valid) {
            _appliedCouponCode.value = result.couponCode
        }
        return result
    }

    override fun clearAppliedCoupon() {
        _appliedCouponCode.value = null
    }
}
