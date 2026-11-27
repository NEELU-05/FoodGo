package com.foodgo.app.core.util

import javax.inject.Inject
import javax.inject.Singleton

interface TimeProvider {
    fun nowEpochMs(): Long
}

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowEpochMs(): Long = System.currentTimeMillis()
}
