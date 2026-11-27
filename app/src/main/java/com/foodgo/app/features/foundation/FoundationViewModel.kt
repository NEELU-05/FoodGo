package com.foodgo.app.features.foundation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.UserPrefsEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
    val isFirebaseConfigured: Boolean = false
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

@HiltViewModel
class FoundationViewModel @Inject constructor(
    private val userPrefsDao: UserPrefsDao,
    @param:Named("firebaseConfigured") private val isFirebaseConfigured: Boolean
) : ViewModel() {

    val uiState: StateFlow<FoundationUiState> = userPrefsDao.observePrefs()
        .map { prefs ->
            if (prefs == null) {
                FoundationUiState(
                    isPersisted = false,
                    isFirebaseConfigured = isFirebaseConfigured
                )
            } else {
                FoundationUiState(
                    activeCity = prefs.activeCity,
                    activePinCode = prefs.activePinCode,
                    vegOnlyFilter = prefs.vegOnlyFilter,
                    notificationsEnabled = prefs.notificationsEnabled,
                    isPersisted = true,
                    isFirebaseConfigured = isFirebaseConfigured
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FoundationUiState(isFirebaseConfigured = isFirebaseConfigured)
        )

    init {
        ensureDefaultPrefs()
    }

    fun ensureDefaultPrefs() {
        viewModelScope.launch {
            if (userPrefsDao.getPrefs() == null) {
                userPrefsDao.upsert(UserPrefsEntity())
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
