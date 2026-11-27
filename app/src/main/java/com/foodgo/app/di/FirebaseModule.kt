package com.foodgo.app.di

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    private const val SPARK_CACHE_SIZE_BYTES = 100L * 1024L * 1024L // 100 MB

    fun isFirebaseConfigured(context: Context): Boolean {
        return FirebaseApp.getApps(context).isNotEmpty()
    }

    @Provides
    @Named("firebaseConfigured")
    fun provideIsFirebaseConfigured(@ApplicationContext context: Context): Boolean {
        return isFirebaseConfigured(context)
    }

    @Provides
    @Singleton
    fun provideFirebaseAuth(@ApplicationContext context: Context): FirebaseAuth? {
        if (!isFirebaseConfigured(context)) return null
        return Firebase.auth
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(@ApplicationContext context: Context): FirebaseFirestore? {
        if (!isFirebaseConfigured(context)) return null
        val db = Firebase.firestore
        try {
            db.firestoreSettings = firestoreSettings {
                setLocalCacheSettings(
                    persistentCacheSettings {
                        setSizeBytes(SPARK_CACHE_SIZE_BYTES)
                    }
                )
            }
        } catch (_: IllegalStateException) {
            // Firestore settings already finalized by an earlier instance access
        }
        return db
    }
}
