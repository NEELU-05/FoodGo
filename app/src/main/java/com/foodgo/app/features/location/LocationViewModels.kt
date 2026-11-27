package com.foodgo.app.features.location

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.SavedAddressEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.model.ServiceabilitySummary
import com.foodgo.app.domain.repository.AddressRepository
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.SaveAddressRequest
import com.foodgo.app.domain.validation.AddressValidator
import com.foodgo.app.domain.validation.ServiceabilityValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LocationSelectionUiState(
    val selectedCity: String = ServiceabilityValidator.SERVICEABLE_CITY,
    val selectedPinCode: String = "734001",
    val activeAddressId: String? = null,
    val savedAddresses: List<SavedAddressEntity> = emptyList(),
    val serviceability: ServiceabilitySummary = ServiceabilitySummary(
        city = "Siliguri",
        pinCode = "734001",
        isPinSyntaxValid = true,
        isServiceable = true,
        openRestaurantCount = 45,
        totalRestaurantCount = 50,
        statusMessage = "45 Open Restaurants in Siliguri (734001) • 50 total"
    ),
    val availablePinCodes: List<String> = ServiceabilityValidator.SILIGURI_PIN_CODES,
    val isSignedIn: Boolean = false,
    val isConfirming: Boolean = false
)

sealed interface LocationNavEvent {
    data object Confirmed : LocationNavEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LocationSelectionViewModel @Inject constructor(
    private val addressRepository: AddressRepository,
    private val catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val cityInput = MutableStateFlow(ServiceabilityValidator.SERVICEABLE_CITY)
    private val pinInput = MutableStateFlow("734001")
    private val activeAddressIdInput = MutableStateFlow<String?>(null)
    private val isConfirming = MutableStateFlow(false)
    private var initializedFromPrefs = false

    private val _events = Channel<LocationNavEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<LocationSelectionUiState> = combine(
        addressRepository.observePrefs(),
        catalogRepository.observeRestaurants(),
        authRepository.observeSession(),
        authRepository.observeSession().flatMapLatest { session ->
            val uid = session.user?.userId
            if (uid != null) addressRepository.observeAddresses(uid) else flowOf(emptyList())
        },
        combine(cityInput, pinInput, activeAddressIdInput, isConfirming) { c, p, a, busy ->
            listOf(c, p, a, busy)
        }
    ) { prefs, restaurants, session, addresses, inputs ->
        if (!initializedFromPrefs && prefs != null) {
            initializedFromPrefs = true
            cityInput.value = prefs.activeCity
            pinInput.value = prefs.activePinCode
            activeAddressIdInput.value = prefs.activeAddressId
        }
        val city = inputs[0] as String
        val pin = inputs[1] as String
        val selectedAddrId = inputs[2] as String?
        val busy = inputs[3] as Boolean

        LocationSelectionUiState(
            selectedCity = city,
            selectedPinCode = pin,
            activeAddressId = selectedAddrId,
            savedAddresses = addresses,
            serviceability = ServiceabilityValidator.evaluateServiceability(city, pin, restaurants),
            isSignedIn = session.isAuthenticated,
            isConfirming = busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocationSelectionUiState()
    )

    fun selectSiliguriPin(pinCode: String) {
        cityInput.value = ServiceabilityValidator.SERVICEABLE_CITY
        pinInput.value = pinCode
        activeAddressIdInput.value = null
    }

    fun onCityChanged(city: String) {
        cityInput.value = city
        activeAddressIdInput.value = null
    }

    fun onPinCodeChanged(pin: String) {
        val cleaned = pin.filter { it.isDigit() }.take(6)
        pinInput.value = cleaned
        activeAddressIdInput.value = null
    }

    fun selectSavedAddress(address: SavedAddressEntity) {
        cityInput.value = address.city
        pinInput.value = address.pinCode
        activeAddressIdInput.value = address.addressId
    }

    fun confirmLocation() {
        val snapshot = uiState.value
        if (snapshot.isConfirming || !snapshot.serviceability.isPinSyntaxValid) return

        viewModelScope.launch {
            isConfirming.value = true
            val uid = authRepository.currentUserId()
            val addrId = snapshot.activeAddressId
            if (uid != null && addrId != null) {
                addressRepository.setDefaultAddress(uid, addrId)
            } else {
                addressRepository.confirmOnboardingLocation(
                    city = snapshot.selectedCity,
                    pinCode = snapshot.selectedPinCode,
                    selectedAddressId = null
                )
            }
            isConfirming.value = false
            _events.send(LocationNavEvent.Confirmed)
        }
    }
}

data class AddressFormUiState(
    val addressId: String? = null,
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val addressLine1: String = "",
    val addressLine2: String = "",
    val landmark: String = "",
    val city: String = ServiceabilityValidator.SERVICEABLE_CITY,
    val state: String = "West Bengal",
    val pinCode: String = "734001",
    val makeDefault: Boolean = true,
    val recipientNameError: String? = null,
    val phoneError: String? = null,
    val addressLine1Error: String? = null,
    val cityError: String? = null,
    val pinCodeError: String? = null,
    val generalError: String? = null,
    val serviceability: ServiceabilitySummary = ServiceabilitySummary(
        city = "Siliguri",
        pinCode = "734001",
        isPinSyntaxValid = true,
        isServiceable = true,
        openRestaurantCount = 45,
        totalRestaurantCount = 50,
        statusMessage = "45 Open Restaurants in Siliguri (734001) • 50 total"
    ),
    val isSaving: Boolean = false
)

sealed interface AddressNavEvent {
    data object Saved : AddressNavEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AddressViewModel @Inject constructor(
    private val addressRepository: AddressRepository,
    private val catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _formState = MutableStateFlow(AddressFormUiState())
    val formState: StateFlow<AddressFormUiState> = _formState.asStateFlow()

    private val _events = Channel<AddressNavEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val addresses: StateFlow<List<SavedAddressEntity>> = authRepository.observeSession()
        .flatMapLatest { session ->
            val uid = session.user?.userId
            if (uid != null) addressRepository.observeAddresses(uid) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val restaurants = catalogRepository.observeRestaurants()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            authRepository.currentUserId()?.let { uid ->
                addressRepository.syncFromRemote(uid)
            }
        }
    }

    fun loadForEdit(addressId: String?) {
        viewModelScope.launch {
            val restaurantList = catalogRepository.observeRestaurants().firstOrNull().orEmpty()
            val sessionUser = authRepository.observeSession().firstOrNull()?.user
            if (addressId == null) {
                val pin = "734001"
                _formState.value = AddressFormUiState(
                    recipientName = sessionUser?.name.orEmpty(),
                    phone = sessionUser?.phone.orEmpty(),
                    city = ServiceabilityValidator.SERVICEABLE_CITY,
                    pinCode = pin,
                    serviceability = ServiceabilityValidator.evaluateServiceability(
                        ServiceabilityValidator.SERVICEABLE_CITY,
                        pin,
                        restaurantList
                    )
                )
            } else {
                val existing = addressRepository.getAddressById(addressId) ?: return@launch
                _formState.value = AddressFormUiState(
                    addressId = existing.addressId,
                    label = existing.label,
                    recipientName = existing.recipientName,
                    phone = existing.phone,
                    addressLine1 = existing.addressLine1,
                    addressLine2 = existing.addressLine2.orEmpty(),
                    landmark = existing.landmark.orEmpty(),
                    city = existing.city,
                    state = existing.state,
                    pinCode = existing.pinCode,
                    makeDefault = existing.isDefault,
                    serviceability = ServiceabilityValidator.evaluateServiceability(
                        existing.city,
                        existing.pinCode,
                        restaurantList
                    )
                )
            }
        }
    }

    fun onLabelSelected(label: String) = _formState.update { it.copy(label = label) }
    fun onRecipientNameChanged(v: String) = _formState.update { it.copy(recipientName = v, recipientNameError = null) }
    fun onPhoneChanged(v: String) = _formState.update { it.copy(phone = v, phoneError = null) }
    fun onAddressLine1Changed(v: String) = _formState.update { it.copy(addressLine1 = v, addressLine1Error = null) }
    fun onAddressLine2Changed(v: String) = _formState.update { it.copy(addressLine2 = v) }
    fun onLandmarkChanged(v: String) = _formState.update { it.copy(landmark = v) }
    fun onMakeDefaultChanged(checked: Boolean) = _formState.update { it.copy(makeDefault = checked) }

    fun onCityChanged(v: String) {
        _formState.update { state ->
            state.copy(
                city = v,
                cityError = null,
                serviceability = ServiceabilityValidator.evaluateServiceability(
                    v,
                    state.pinCode,
                    restaurants.value
                )
            )
        }
    }

    fun onPinCodeChanged(v: String) {
        val digits = v.filter { it.isDigit() }.take(6)
        _formState.update { state ->
            state.copy(
                pinCode = digits,
                pinCodeError = null,
                serviceability = ServiceabilityValidator.evaluateServiceability(
                    state.city,
                    digits,
                    restaurants.value
                )
            )
        }
    }

    fun selectQuickSiliguriPin(pin: String) {
        _formState.update { state ->
            state.copy(
                city = ServiceabilityValidator.SERVICEABLE_CITY,
                pinCode = pin,
                cityError = null,
                pinCodeError = null,
                serviceability = ServiceabilityValidator.evaluateServiceability(
                    ServiceabilityValidator.SERVICEABLE_CITY,
                    pin,
                    restaurants.value
                )
            )
        }
    }

    fun saveAddress() {
        val state = _formState.value
        if (state.isSaving) return
        val uid = authRepository.currentUserId()
        if (uid == null) {
            _formState.update { it.copy(generalError = "Sign in to save delivery addresses.") }
            return
        }

        val errs = AddressValidator.validate(
            recipientName = state.recipientName,
            phone = state.phone,
            addressLine1 = state.addressLine1,
            city = state.city,
            pinCode = state.pinCode
        )
        if (!errs.isValid) {
            _formState.update {
                it.copy(
                    recipientNameError = errs.recipientNameError,
                    phoneError = errs.phoneError,
                    addressLine1Error = errs.addressLine1Error,
                    cityError = errs.cityError,
                    pinCodeError = errs.pinCodeError
                )
            }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, generalError = null) }
            val result = addressRepository.saveAddress(
                userId = uid,
                request = SaveAddressRequest(
                    addressId = state.addressId,
                    label = state.label,
                    recipientName = state.recipientName,
                    phone = state.phone,
                    addressLine1 = state.addressLine1,
                    addressLine2 = state.addressLine2,
                    landmark = state.landmark,
                    city = state.city,
                    state = state.state,
                    pinCode = state.pinCode,
                    makeDefault = state.makeDefault
                )
            )
            when (result) {
                is AppResult.Success -> {
                    _formState.update { it.copy(isSaving = false) }
                    _events.send(AddressNavEvent.Saved)
                }
                AppResult.FirebaseNotConfigured -> {
                    _formState.update { it.copy(isSaving = false) }
                    _events.send(AddressNavEvent.Saved)
                }
                is AppResult.Error -> {
                    _formState.update { it.copy(isSaving = false, generalError = result.message) }
                }
            }
        }
    }

    fun selectActiveAddress(addressId: String) {
        val uid = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            addressRepository.setDefaultAddress(uid, addressId)
        }
    }

    fun deleteAddress(addressId: String) {
        val uid = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            addressRepository.deleteAddress(uid, addressId)
        }
    }
}
