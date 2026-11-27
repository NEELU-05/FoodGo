package com.foodgo.app.features.foundation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.local.entity.UserPrefsEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.data.seed.SeedResult
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Named

data class FoundationUiState(
    val activeCity: String = "Siliguri",
    val activePinCode: String = "734001",
    val vegOnlyFilter: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val availablePinCodes: List<String> = SILIGURI_PIN_CODES,
    val isPersisted: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val restaurantCount: Int = 0,
    val openRestaurantCount: Int = 0,
    val closedRestaurantCount: Int = 0,
    val dishCount: Int = 0,
    val sampleRestaurant: RestaurantEntity? = null,
    val isSeedingFirestore: Boolean = false,
    val seedStatusMessage: String? = null
) {
    val firebaseStatusLabel: String
        get() = if (isFirebaseConfigured) {
            "Firebase: Ready (Spark)"
        } else {
            "Firebase: Pending google-services.json"
        }

    companion object {
        val SILIGURI_PIN_CODES: List<String> = (734001..734015).map { it.toString() }
    }
}

private data class SeedControlState(
    val dishCount: Int = 0,
    val isSeeding: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class FoundationViewModel @Inject constructor(
    private val userPrefsDao: UserPrefsDao,
    private val catalogRepository: CatalogRepository,
    private val firebaseAuth: FirebaseAuth?,
    @param:Named("firebaseConfigured") private val isFirebaseConfigured: Boolean
) : ViewModel() {

    private val seedControlState = MutableStateFlow(SeedControlState())

    val uiState: StateFlow<FoundationUiState> = combine(
        userPrefsDao.observePrefs(),
        catalogRepository.observeRestaurants(),
        seedControlState
    ) { prefs, restaurants, seedState ->
        val openCount = restaurants.count { it.status == FirestoreCollections.STATUS_ACTIVE }
        val closedCount = restaurants.count { it.status != FirestoreCollections.STATUS_ACTIVE }
        FoundationUiState(
            activeCity = prefs?.activeCity ?: "Siliguri",
            activePinCode = prefs?.activePinCode ?: "734001",
            vegOnlyFilter = prefs?.vegOnlyFilter ?: false,
            notificationsEnabled = prefs?.notificationsEnabled ?: true,
            isPersisted = prefs != null,
            isFirebaseConfigured = isFirebaseConfigured,
            isSignedIn = firebaseAuth?.currentUser != null,
            restaurantCount = restaurants.size,
            openRestaurantCount = openCount,
            closedRestaurantCount = closedCount,
            dishCount = seedState.dishCount,
            sampleRestaurant = restaurants.firstOrNull(),
            isSeedingFirestore = seedState.isSeeding,
            seedStatusMessage = seedState.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoundationUiState(
            isFirebaseConfigured = isFirebaseConfigured,
            isSignedIn = firebaseAuth?.currentUser != null
        )
    )

    init {
        ensureDefaultPrefs()
        initializeLocalCatalog()
    }

    fun ensureDefaultPrefs() {
        viewModelScope.launch {
            if (userPrefsDao.getPrefs() == null) {
                userPrefsDao.upsert(UserPrefsEntity())
            }
        }
    }

    private fun initializeLocalCatalog() {
        viewModelScope.launch {
            catalogRepository.initializeCatalog()
            val count = catalogRepository.getFoodItemCount()
            seedControlState.update { it.copy(dishCount = count) }
        }
    }

    fun seedFirestoreCatalog() {
        if (seedControlState.value.isSeeding) return
        viewModelScope.launch {
            seedControlState.update {
                it.copy(isSeeding = true, statusMessage = "Checking AppMeta/catalog_seeded...")
            }
            val result = catalogRepository.seedFirestoreIfNeeded()
            val message = when (result) {
                SeedResult.AlreadySeeded ->
                    "Firestore catalog already seeded (1 read check)."
                is SeedResult.Seeded ->
                    "Seeded Firestore cleanly (${result.totalOperations} writes in <= 450-op batches)."
                SeedResult.FirebaseNotConfigured ->
                    "Add app/google-services.json first to enable Firestore sync."
                SeedResult.AuthRequired ->
                    "Sign in with Firebase Auth before seeding Firestore catalog."
                is SeedResult.Error ->
                    "Firestore seed error: ${result.message}"
            }
            seedControlState.update {
                it.copy(isSeeding = false, statusMessage = message)
            }
        }
    }

    fun setActivePinCode(pin: String) {
        if (pin !in FoundationUiState.SILIGURI_PIN_CODES) return
        viewModelScope.launch {
            val current = userPrefsDao.getPrefs() ?: UserPrefsEntity()
            userPrefsDao.upsert(
                current.copy(
                    activeCity = "Siliguri",
                    activePinCode = pin
                )
            )
        }
    }

    fun cyclePinCode() {
        val pins = FoundationUiState.SILIGURI_PIN_CODES
        val currentPin = uiState.value.activePinCode
        val nextIndex = (pins.indexOf(currentPin) + 1) % pins.size
        setActivePinCode(pins[nextIndex])
    }
}
