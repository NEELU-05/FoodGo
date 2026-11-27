package com.foodgo.app.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.UserPrefsEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.repository.AddressRepository
import com.foodgo.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SplashDestination {
    data object Loading : SplashDestination
    data object GoToLocationOnboarding : SplashDestination
    data object GoToMainShell : SplashDestination
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val userPrefsDao: UserPrefsDao,
    private val catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination>(SplashDestination.Loading)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    init {
        resolveStartup()
    }

    private fun resolveStartup() {
        viewModelScope.launch {
            catalogRepository.initializeCatalog()
            val prefs = userPrefsDao.getPrefs() ?: UserPrefsEntity().also {
                userPrefsDao.upsert(it)
            }
            val session = authRepository.observeSession().first { it.isInitialized }
            session.user?.let { user ->
                addressRepository.syncFromRemote(user.userId)
            }
            val updatedPrefs = userPrefsDao.getPrefs() ?: prefs
            _destination.value = if (!updatedPrefs.hasConfirmedLocation) {
                SplashDestination.GoToLocationOnboarding
            } else {
                SplashDestination.GoToMainShell
            }
        }
    }
}
