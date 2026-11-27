package com.foodgo.app.domain.validation

import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.model.AccountDeletionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2ValidatorsTest {

    @Test
    fun `email validator accepts standard emails and rejects invalid inputs`() {
        assertTrue(EmailValidator.validate("customer@foodgo.in").isValid)
        assertTrue(EmailValidator.validate("  user.name+1@gmail.com  ").isValid)
        assertFalse(EmailValidator.validate("").isValid)
        assertFalse(EmailValidator.validate("missing-at.com").isValid)
        assertFalse(EmailValidator.validate("bad@domain").isValid)
    }

    @Test
    fun `password validator enforces minimum 6 chars and confirm match`() {
        assertFalse(PasswordValidator.validate("12345").isValid)
        assertTrue(PasswordValidator.validate("123456").isValid)
        assertTrue(PasswordValidator.validateMatch("secret99", "secret99").isValid)
        assertFalse(PasswordValidator.validateMatch("secret99", "secret98").isValid)
    }

    @Test
    fun `phone validator normalizes +91 and validates 10-digit Indian mobile numbers`() {
        assertTrue(PhoneValidator.validate("+919832012345").isValid)
        assertTrue(PhoneValidator.validate("98320 12345").isValid)
        assertFalse(PhoneValidator.validate("1234567890").isValid)
        assertFalse(PhoneValidator.validate("98320").isValid)
    }

    @Test
    fun `registration validator validates all customer signup fields`() {
        val valid = RegistrationValidator.validate(
            name = "Aarav Roy",
            email = "aarav@example.com",
            phone = "9832011223",
            password = "password1",
            confirmPassword = "password1"
        )
        assertTrue(valid.isValid)

        val invalid = RegistrationValidator.validate("A", "bad", "123", "123", "456")
        assertFalse(invalid.isValid)
        assertNotNull(invalid.nameError)
        assertNotNull(invalid.emailError)
        assertNotNull(invalid.phoneError)
        assertNotNull(invalid.passwordError)
        assertNotNull(invalid.confirmPasswordError)
    }

    @Test
    fun `serviceability validator matches Siliguri 734001 through 734015 and rejects other cities or PINs`() {
        ServiceabilityValidator.SILIGURI_PIN_CODES.forEach { pin ->
            assertTrue("PIN $pin must be serviceable", ServiceabilityValidator.isServiceable(pin))
        }
        assertFalse(ServiceabilityValidator.isServiceable("734016"))
        assertFalse(ServiceabilityValidator.isServiceable("700001"))

        val sampleRestaurants = listOf(
            RestaurantEntity(
                restaurantId = "r1",
                name = "Test Active",
                description = "",
                address = "Hill Cart Rd",
                locality = "Pradhan Nagar",
                city = "Siliguri",
                servicePinCodesCsv = "734001,734003",
                cuisinesCsv = "Biryani",
                costForTwo = 400,
                ratingAvg = 4.5,
                ratingCount = "1K+",
                imageKey = "cat_biryani",
                status = FirestoreCollections.STATUS_ACTIVE,
                vegOnly = false,
                syncedAtEpochMs = 0L
            ),
            RestaurantEntity(
                restaurantId = "r2",
                name = "Test Closed",
                description = "",
                address = "Sevoke Rd",
                locality = "Sevoke",
                city = "Siliguri",
                servicePinCodesCsv = "734001",
                cuisinesCsv = "Chinese",
                costForTwo = 350,
                ratingAvg = 4.2,
                ratingCount = "500+",
                imageKey = "cat_chinese",
                status = FirestoreCollections.STATUS_INACTIVE,
                vegOnly = false,
                syncedAtEpochMs = 0L
            )
        )

        val okSummary = ServiceabilityValidator.evaluateServiceability("Siliguri", "734001", sampleRestaurants)
        assertTrue(okSummary.isServiceable)
        assertEquals(1, okSummary.openRestaurantCount)
        assertEquals(2, okSummary.totalRestaurantCount)

        val outsideSummary = ServiceabilityValidator.evaluateServiceability("Kolkata", "700001", sampleRestaurants)
        assertFalse(outsideSummary.isServiceable)
        assertEquals(0, outsideSummary.totalRestaurantCount)
    }

    @Test
    fun `address validator and retention notice satisfy policy checks`() {
        val ok = AddressValidator.validate("Riya Sen", "9832012345", "Flat 3B, Hakimpara", "Siliguri", "734001")
        assertTrue(ok.isValid)

        val bad = AddressValidator.validate("", "123", "Abc", "", "7340")
        assertFalse(bad.isValid)
        assertTrue(AccountDeletionPolicy.RETENTION_NOTICE.contains("Order"))
        assertTrue(AccountDeletionPolicy.RETENTION_NOTICE.contains("Payment"))
    }
}
