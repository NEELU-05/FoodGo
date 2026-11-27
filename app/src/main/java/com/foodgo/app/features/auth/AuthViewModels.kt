package com.foodgo.app.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.domain.repository.AddressRepository
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.validation.EmailValidator
import com.foodgo.app.domain.validation.PasswordValidator
import com.foodgo.app.domain.validation.RegistrationValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val isFirebaseConfigured: Boolean = true
)

sealed interface AuthNavEvent {
    data class AuthSuccess(val hasConfirmedLocation: Boolean) : AuthNavEvent
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository,
    private val userPrefsDao: UserPrefsDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(isFirebaseConfigured = authRepository.isFirebaseConfigured())
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthNavEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, generalError = null) }
    }

    fun submitLogin() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailErr = EmailValidator.validate(state.email).errorMessage
        val passErr = PasswordValidator.validate(state.password).errorMessage
        if (emailErr != null || passErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            when (val result = authRepository.login(state.email, state.password)) {
                is AppResult.Success -> {
                    addressRepository.syncFromRemote(result.data.userId)
                    val confirmed = userPrefsDao.getPrefs()?.hasConfirmedLocation ?: false
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(AuthNavEvent.AuthSuccess(hasConfirmedLocation = confirmed))
                }
                AppResult.FirebaseNotConfigured -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = "Cloud authentication is unavailable because Firebase is not configured or the device is offline. Tap 'Continue as Guest' to browse the offline Siliguri restaurant catalog."
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, generalError = result.message) }
                }
            }
        }
    }
}

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val isFirebaseConfigured: Boolean = true
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userPrefsDao: UserPrefsDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RegisterUiState(isFirebaseConfigured = authRepository.isFirebaseConfigured())
    )
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _events = Channel<AuthNavEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onFullNameChanged(v: String) = _uiState.update { it.copy(fullName = v, nameError = null, generalError = null) }
    fun onEmailChanged(v: String) = _uiState.update { it.copy(email = v, emailError = null, generalError = null) }
    fun onPhoneChanged(v: String) = _uiState.update { it.copy(phone = v, phoneError = null, generalError = null) }
    fun onPasswordChanged(v: String) = _uiState.update { it.copy(password = v, passwordError = null, generalError = null) }
    fun onConfirmPasswordChanged(v: String) = _uiState.update { it.copy(confirmPassword = v, confirmPasswordError = null, generalError = null) }

    fun submitRegister() {
        val state = _uiState.value
        if (state.isLoading) return

        val errs = RegistrationValidator.validate(
            name = state.fullName,
            email = state.email,
            phone = state.phone,
            password = state.password,
            confirmPassword = state.confirmPassword
        )
        if (!errs.isValid) {
            _uiState.update {
                it.copy(
                    nameError = errs.nameError,
                    emailError = errs.emailError,
                    phoneError = errs.phoneError,
                    passwordError = errs.passwordError,
                    confirmPasswordError = errs.confirmPasswordError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            when (val result = authRepository.register(state.fullName, state.email, state.phone, state.password)) {
                is AppResult.Success -> {
                    val confirmed = userPrefsDao.getPrefs()?.hasConfirmedLocation ?: false
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(AuthNavEvent.AuthSuccess(hasConfirmedLocation = confirmed))
                }
                AppResult.FirebaseNotConfigured -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = "Cloud registration requires app/google-services.json setup. Tap 'Continue as Guest' from Login to explore the catalog offline."
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, generalError = result.message) }
                }
            }
        }
    }
}

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val sentSuccessMessage: String? = null
)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun setInitialEmail(email: String?) {
        if (!email.isNullOrBlank() && _uiState.value.email.isBlank()) {
            _uiState.update { it.copy(email = email) }
        }
    }

    fun onEmailChanged(value: String) {
        _uiState.update {
            it.copy(email = value, emailError = null, generalError = null, sentSuccessMessage = null)
        }
    }

    fun submitReset() {
        val state = _uiState.value
        if (state.isLoading) return
        val emailErr = EmailValidator.validate(state.email).errorMessage
        if (emailErr != null) {
            _uiState.update { it.copy(emailError = emailErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            when (val result = authRepository.resetPassword(state.email)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            sentSuccessMessage = "Password reset link sent to ${state.email.trim()}. Check your inbox and return to Sign In."
                        )
                    }
                }
                AppResult.FirebaseNotConfigured -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = "Cloud password reset requires Firebase configuration (app/google-services.json)."
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, generalError = result.message) }
                }
            }
        }
    }
}
