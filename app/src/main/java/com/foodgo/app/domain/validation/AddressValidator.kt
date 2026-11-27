package com.foodgo.app.domain.validation

data class AddressValidationErrors(
    val recipientNameError: String? = null,
    val phoneError: String? = null,
    val addressLine1Error: String? = null,
    val cityError: String? = null,
    val pinCodeError: String? = null
) {
    val isValid: Boolean
        get() = recipientNameError == null &&
            phoneError == null &&
            addressLine1Error == null &&
            cityError == null &&
            pinCodeError == null
}

object AddressValidator {
    val LABELS = listOf("Home", "Work", "Other")

    fun validate(
        recipientName: String,
        phone: String,
        addressLine1: String,
        city: String,
        pinCode: String
    ): AddressValidationErrors {
        val recipientErr = if (recipientName.trim().length < 2) {
            "Enter recipient full name."
        } else {
            null
        }
        val phoneErr = PhoneValidator.validate(phone).errorMessage
        val line1Err = if (addressLine1.trim().length < 5) {
            "Enter house/flat number and street details."
        } else {
            null
        }
        val cityErr = if (city.trim().length < 2) {
            "Enter delivery city."
        } else {
            null
        }
        val pinErr = if (!ServiceabilityValidator.isPinSyntaxValid(pinCode)) {
            "Enter a valid 6-digit PIN code."
        } else {
            null
        }

        return AddressValidationErrors(
            recipientNameError = recipientErr,
            phoneError = phoneErr,
            addressLine1Error = line1Err,
            cityError = cityErr,
            pinCodeError = pinErr
        )
    }
}
