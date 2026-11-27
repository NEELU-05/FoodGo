package com.foodgo.app.di

import com.foodgo.app.core.util.SystemTimeProvider
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.repository.AddressRepositoryImpl
import com.foodgo.app.data.repository.AuthRepositoryImpl
import com.foodgo.app.data.repository.CartRepositoryImpl
import com.foodgo.app.data.repository.ComplaintRepositoryImpl
import com.foodgo.app.data.repository.FavoriteRepositoryImpl
import com.foodgo.app.data.repository.NotificationRepositoryImpl
import com.foodgo.app.data.repository.OrderRepositoryImpl
import com.foodgo.app.data.repository.ReviewRepositoryImpl
import com.foodgo.app.domain.repository.AddressRepository
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.CartRepository
import com.foodgo.app.domain.repository.ComplaintRepository
import com.foodgo.app.domain.repository.CouponRepository
import com.foodgo.app.domain.repository.CouponRepositoryImpl
import com.foodgo.app.domain.repository.FavoriteRepository
import com.foodgo.app.domain.repository.NotificationRepository
import com.foodgo.app.domain.repository.OrderRepository
import com.foodgo.app.domain.repository.ReviewRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindAddressRepository(impl: AddressRepositoryImpl): AddressRepository

    @Binds
    @Singleton
    abstract fun bindFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository

    @Binds
    @Singleton
    abstract fun bindCartRepository(impl: CartRepositoryImpl): CartRepository

    @Binds
    @Singleton
    abstract fun bindCouponRepository(impl: CouponRepositoryImpl): CouponRepository

    @Binds
    @Singleton
    abstract fun bindOrderRepository(impl: OrderRepositoryImpl): OrderRepository

    @Binds
    @Singleton
    abstract fun bindReviewRepository(impl: ReviewRepositoryImpl): ReviewRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindComplaintRepository(impl: ComplaintRepositoryImpl): ComplaintRepository
}
