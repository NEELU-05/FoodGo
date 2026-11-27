package com.foodgo.app.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.dao.CustomerLocalDao
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.UserPrefsEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.data.seed.SeedResult
import com.foodgo.app.domain.model.ThemeModeOption
import com.foodgo.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isSignedIn: Boolean = false,
    val activeCity: String = "Siliguri",
    val activePinCode: String = "734001",
    val notificationsEnabled: Boolean = true,
    val themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    val isFirebaseConfigured: Boolean = false,
    val isSeeding: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userPrefsDao: UserPrefsDao,
    private val customerLocalDao: CustomerLocalDao,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _isSeeding = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        authRepository.observeSession(),
        userPrefsDao.observePrefs(),
        _isSeeding,
        _message
    ) { session, prefs, seeding, msg ->
        SettingsUiState(
            isSignedIn = session.isAuthenticated,
            activeCity = prefs?.activeCity ?: "Siliguri",
            activePinCode = prefs?.activePinCode ?: "734001",
            notificationsEnabled = prefs?.notificationsEnabled ?: true,
            themeMode = ThemeModeOption.fromWire(prefs?.themeMode),
            isFirebaseConfigured = session.isFirebaseConfigured,
            isSeeding = seeding,
            statusMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (userPrefsDao.getPrefs() == null) {
                userPrefsDao.upsert(UserPrefsEntity(notificationsEnabled = enabled))
            } else {
                userPrefsDao.updateNotificationsEnabled(enabled)
            }
        }
    }

    fun setThemeMode(option: ThemeModeOption) {
        viewModelScope.launch {
            if (userPrefsDao.getPrefs() == null) {
                userPrefsDao.upsert(UserPrefsEntity(themeMode = option.wireValue))
            } else {
                userPrefsDao.updateThemeMode(option.wireValue)
            }
        }
    }

    fun clearRecentlyViewed() {
        viewModelScope.launch {
            customerLocalDao.clearRecentlyViewed()
            _message.value = "Recently viewed history cleared."
        }
    }

    fun seedFirestoreCatalog() {
        if (_isSeeding.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            _message.value = when (val res = catalogRepository.seedFirestoreIfNeeded()) {
                SeedResult.AlreadySeeded -> "Firestore catalog is already seeded."
                is SeedResult.Seeded -> "Seeded Firestore catalog (${res.totalOperations} writes)."
                SeedResult.FirebaseNotConfigured -> "Add app/google-services.json first to enable Firestore sync."
                SeedResult.AuthRequired -> "Sign in with Firebase Auth before seeding Firestore."
                is SeedResult.Error -> "Seed failed: ${res.message}"
            }
            _isSeeding.value = false
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onDone()
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
