package com.foodgo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.navigation.FoodGoNavHost
import com.foodgo.app.core.notification.LocalNotificationManager
import com.foodgo.app.core.ui.theme.FoodGoTheme
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.domain.model.ThemeModeOption
import com.foodgo.app.domain.repository.AuthRepository
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MainAppChromeState(
    val isAuthenticated: Boolean = false,
    val themeMode: ThemeModeOption = ThemeModeOption.SYSTEM
)

@HiltViewModel
class MainAppViewModel @Inject constructor(
    authRepository: AuthRepository,
    userPrefsDao: UserPrefsDao
) : ViewModel() {
    val chromeState: StateFlow<MainAppChromeState> = combine(
        authRepository.observeSession(),
        userPrefsDao.observePrefs()
    ) { session, prefs ->
        MainAppChromeState(
            isAuthenticated = session.isAuthenticated,
            themeMode = ThemeModeOption.fromWire(prefs?.themeMode)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainAppChromeState()
    )
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialOrderId = intent?.getStringExtra(LocalNotificationManager.EXTRA_ORDER_ID)
        setContent {
            val appViewModel: MainAppViewModel = hiltViewModel()
            val chrome by appViewModel.chromeState.collectAsState()
            val useDarkTheme = when (chrome.themeMode) {
                ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
                ThemeModeOption.LIGHT -> false
                ThemeModeOption.DARK -> true
            }
            FoodGoTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FoodGoNavHost(
                        isAuthenticated = chrome.isAuthenticated,
                        initialOrderId = initialOrderId
                    )
                }
            }
        }
    }
}
