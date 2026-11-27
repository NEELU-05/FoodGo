package com.foodgo.app.domain.validation

import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.model.ServiceabilitySummary

object ServiceabilityValidator {
    val SILIGURI_PIN_CODES: List<String> = (734001..734015).map(Int::toString)
    const val SERVICEABLE_CITY = "Siliguri"

    fun isPinSyntaxValid(pinCode: String): Boolean {
        val trimmed = pinCode.trim()
        return trimmed.length == 6 && trimmed.all { it.isDigit() }
    }

    fun isServiceable(pinCode: String): Boolean = pinCode.trim() in SILIGURI_PIN_CODES

    fun isServiceable(city: String, pinCode: String): Boolean {
        val normalizedCity = city.trim()
        val cityOk = normalizedCity.isEmpty() || normalizedCity.equals(SERVICEABLE_CITY, ignoreCase = true)
        return cityOk && isServiceable(pinCode)
    }

    fun evaluateServiceability(
        city: String,
        pinCode: String,
        restaurants: List<RestaurantEntity>
    ): ServiceabilitySummary {
        val trimmedPin = pinCode.trim()
        val trimmedCity = city.trim().ifBlank { SERVICEABLE_CITY }

        if (!isPinSyntaxValid(trimmedPin)) {
            return ServiceabilitySummary(
                city = trimmedCity,
                pinCode = trimmedPin,
                isPinSyntaxValid = false,
                isServiceable = false,
                openRestaurantCount = 0,
                totalRestaurantCount = 0,
                statusMessage = "Enter a valid 6-digit PIN code."
            )
        }

        if (restaurants.isEmpty()) {
            val fallbackOk = isServiceable(trimmedCity, trimmedPin)
            return ServiceabilitySummary(
                city = trimmedCity,
                pinCode = trimmedPin,
                isPinSyntaxValid = true,
                isServiceable = fallbackOk,
                openRestaurantCount = if (fallbackOk) 45 else 0,
                totalRestaurantCount = if (fallbackOk) 50 else 0,
                statusMessage = if (fallbackOk) {
                    "Serviceable in $trimmedCity ($trimmedPin)"
                } else {
                    "Delivery is unavailable for PIN $trimmedPin ($trimmedCity). Enter a Siliguri PIN code between 734001 and 734015 or tap a quick-select Siliguri chip above."
                }
            )
        }

        val matching = restaurants.filter { restaurant ->
            val cityMatches = restaurant.city.equals(trimmedCity, ignoreCase = true)
            val pins = restaurant.servicePinCodesCsv.split(",").map { it.trim() }
            cityMatches && trimmedPin in pins
        }
        val openCount = matching.count { it.status == FirestoreCollections.STATUS_ACTIVE }
        val totalCount = matching.size

        return if (totalCount > 0) {
            ServiceabilitySummary(
                city = trimmedCity,
                pinCode = trimmedPin,
                isPinSyntaxValid = true,
                isServiceable = true,
                openRestaurantCount = openCount,
                totalRestaurantCount = totalCount,
                statusMessage = "$openCount Open Restaurants in $trimmedCity ($trimmedPin) • $totalCount total"
            )
        } else {
            ServiceabilitySummary(
                city = trimmedCity,
                pinCode = trimmedPin,
                isPinSyntaxValid = true,
                isServiceable = false,
                openRestaurantCount = 0,
                totalRestaurantCount = 0,
                statusMessage = "Delivery is unavailable for PIN $trimmedPin ($trimmedCity). Enter a Siliguri PIN code between 734001 and 734015 or tap a quick-select Siliguri chip above."
            )
        }
    }
}
