package com.foodgo.app.domain.validation

data class ValidationOutcome(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object EmailValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validate(email: String): ValidationOutcome {
        val trimmed = email.trim()
        return if (trimmed.isNotEmpty() && EMAIL_REGEX.matches(trimmed)) {
            ValidationOutcome(isValid = true)
        } else {
            ValidationOutcome(isValid = false, errorMessage = "Enter a valid email address.")
        }
    }
}

object PasswordValidator {
    const val MIN_PASSWORD_LENGTH = 6

    fun validate(password: String): ValidationOutcome {
        return if (password.length >= MIN_PASSWORD_LENGTH) {
            ValidationOutcome(isValid = true)
        } else {
            ValidationOutcome(
                isValid = false,
                errorMessage = "Enter at least $MIN_PASSWORD_LENGTH characters for your password."
            )
        }
    }

    fun validateMatch(password: String, confirmPassword: String): ValidationOutcome {
        return if (password == confirmPassword && confirmPassword.isNotEmpty()) {
            ValidationOutcome(isValid = true)
        } else {
            ValidationOutcome(isValid = false, errorMessage = "Passwords do not match.")
        }
    }
}

object PhoneValidator {
    private val INDIAN_PHONE_REGEX = Regex("^[6-9][0-9]{9}$")

    fun normalize(phone: String): String =
        phone.trim().removePrefix("+91").filter { it.isDigit() }

    fun validate(phone: String): ValidationOutcome {
        val digits = normalize(phone)
        return if (INDIAN_PHONE_REGEX.matches(digits)) {
            ValidationOutcome(isValid = true)
        } else {
            ValidationOutcome(
                isValid = false,
                errorMessage = "Enter a valid 10-digit Indian mobile number."
            )
        }
    }
}

data class RegistrationValidationErrors(
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null
) {
    val isValid: Boolean
        get() = nameError == null &&
            emailError == null &&
            phoneError == null &&
            passwordError == null &&
            confirmPasswordError == null
}

object RegistrationValidator {
    fun validate(
        name: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String
    ): RegistrationValidationErrors {
        val nameErr = if (name.trim().length < 2) "Enter your full name (at least 2 characters)." else null
        val emailErr = EmailValidator.validate(email).errorMessage
        val phoneErr = PhoneValidator.validate(phone).errorMessage
        val passErr = PasswordValidator.validate(password).errorMessage
        val confirmErr = PasswordValidator.validateMatch(password, confirmPassword).errorMessage
        return RegistrationValidationErrors(
            nameError = nameErr,
            emailError = emailErr,
            phoneError = phoneErr,
            passwordError = passErr,
            confirmPasswordError = confirmErr
        )
    }

    fun validateProfileUpdate(name: String, phone: String): Pair<String?, String?> {
        val nameErr = if (name.trim().length < 2) "Enter your full name (at least 2 characters)." else null
        val phoneErr = PhoneValidator.validate(phone).errorMessage
        return nameErr to phoneErr
    }
}
