package com.foodgo.app.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.SavedAddressEntity
import com.foodgo.app.domain.model.CustomerUser
import com.foodgo.app.domain.repository.AddressRepository
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.validation.PasswordValidator
import com.foodgo.app.domain.validation.RegistrationValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: CustomerUser? = null,
    val activeAddress: SavedAddressEntity? = null,
    val activePinCode: String = "734001",
    val editName: String = "",
    val editPhone: String = "",
    val editNameError: String? = null,
    val editPhoneError: String? = null,
    val deletePassword: String = "",
    val deletePasswordError: String? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

sealed interface ProfileNavEvent {
    data object LoggedOutOrDeleted : ProfileNavEvent
    data object ProfileUpdated : ProfileNavEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository
) : ViewModel() {

    private val editNameInput = MutableStateFlow("")
    private val editPhoneInput = MutableStateFlow("")
    private val deletePasswordInput = MutableStateFlow("")
    private val formErrors = MutableStateFlow(FormTransientState())
    private var syncedEditFieldsForUid: String? = null

    private val _events = Channel<ProfileNavEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.observeSession(),
        addressRepository.observePrefs(),
        authRepository.observeSession().flatMapLatest { session ->
            val uid = session.user?.userId
            if (uid != null) addressRepository.observeAddresses(uid) else flowOf(emptyList())
        },
        combine(editNameInput, editPhoneInput, deletePasswordInput, formErrors) { n, p, d, err ->
            ProfileInputs(n, p, d, err)
        }
    ) { session, prefs, addresses, inputs ->
        val customer = session.user
        if (customer != null && syncedEditFieldsForUid != customer.userId) {
            syncedEditFieldsForUid = customer.userId
            editNameInput.value = customer.name
            editPhoneInput.value = customer.phone
        }
        val activeAddr = addresses.firstOrNull { it.addressId == prefs?.activeAddressId }
            ?: addresses.firstOrNull { it.isDefault }

        ProfileUiState(
            user = customer,
            activeAddress = activeAddr,
            activePinCode = prefs?.activePinCode ?: "734001",
            editName = inputs.editName,
            editPhone = inputs.editPhone,
            editNameError = inputs.transient.editNameError,
            editPhoneError = inputs.transient.editPhoneError,
            deletePassword = inputs.deletePassword,
            deletePasswordError = inputs.transient.deletePasswordError,
            isLoading = inputs.transient.isLoading,
            statusMessage = inputs.transient.statusMessage,
            errorMessage = inputs.transient.errorMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun onEditNameChanged(value: String) {
        editNameInput.value = value
        formErrors.update { it.copy(editNameError = null, errorMessage = null) }
    }

    fun onEditPhoneChanged(value: String) {
        editPhoneInput.value = value
        formErrors.update { it.copy(editPhoneError = null, errorMessage = null) }
    }

    fun onDeletePasswordChanged(value: String) {
        deletePasswordInput.value = value
        formErrors.update { it.copy(deletePasswordError = null, errorMessage = null) }
    }

    fun saveProfileChanges() {
        val current = formErrors.value
        if (current.isLoading) return
        val name = editNameInput.value
        val phone = editPhoneInput.value
        val (nameErr, phoneErr) = RegistrationValidator.validateProfileUpdate(name, phone)
        if (nameErr != null || phoneErr != null) {
            formErrors.update { it.copy(editNameError = nameErr, editPhoneError = phoneErr) }
            return
        }

        viewModelScope.launch {
            formErrors.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            when (val res = authRepository.updateProfile(name, phone)) {
                is AppResult.Success -> {
                    formErrors.update { it.copy(isLoading = false, statusMessage = "Profile changes saved.") }
                    _events.send(ProfileNavEvent.ProfileUpdated)
                }
                AppResult.FirebaseNotConfigured -> {
                    formErrors.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Profile updates require Firebase configuration."
                        )
                    }
                }
                is AppResult.Error -> {
                    formErrors.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            formErrors.update { it.copy(isLoading = true) }
            authRepository.logout()
            syncedEditFieldsForUid = null
            formErrors.value = FormTransientState()
            _events.send(ProfileNavEvent.LoggedOutOrDeleted)
        }
    }

    fun confirmAccountDeletion() {
        val current = formErrors.value
        if (current.isLoading) return
        val password = deletePasswordInput.value
        val passErr = PasswordValidator.validate(password).errorMessage
        if (passErr != null) {
            formErrors.update { it.copy(deletePasswordError = passErr) }
            return
        }

        viewModelScope.launch {
            formErrors.update { it.copy(isLoading = true, errorMessage = null, deletePasswordError = null) }
            when (val res = authRepository.reauthenticateAndDeleteAccount(password)) {
                is AppResult.Success -> {
                    syncedEditFieldsForUid = null
                    deletePasswordInput.value = ""
                    formErrors.value = FormTransientState()
                    _events.send(ProfileNavEvent.LoggedOutOrDeleted)
                }
                AppResult.FirebaseNotConfigured -> {
                    formErrors.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Account deletion requires Firebase configuration."
                        )
                    }
                }
                is AppResult.Error -> {
                    formErrors.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    private data class FormTransientState(
        val editNameError: String? = null,
        val editPhoneError: String? = null,
        val deletePasswordError: String? = null,
        val isLoading: Boolean = false,
        val statusMessage: String? = null,
        val errorMessage: String? = null
    )

    private data class ProfileInputs(
        val editName: String,
        val editPhone: String,
        val deletePassword: String,
        val transient: FormTransientState
    )
}
