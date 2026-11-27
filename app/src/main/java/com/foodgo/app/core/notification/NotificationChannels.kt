package com.foodgo.app.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val ORDER_UPDATES_ID = "foodgo_order_updates"
    const val GENERAL_UPDATES_ID = "foodgo_general_updates"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val orderChannel = NotificationChannel(
            ORDER_UPDATES_ID,
            "Order Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for order confirmation, preparation, pickup, and delivery updates."
        }

        val generalChannel = NotificationChannel(
            GENERAL_UPDATES_ID,
            "FoodGo Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Account and service alerts from FoodGo."
        }

        manager.createNotificationChannels(listOf(orderChannel, generalChannel))
    }
}
