package com.foodgo.app.core.assets

import androidx.annotation.DrawableRes
import com.foodgo.app.R

/**
 * Static, reflection-free registry mapping Zomato cuisine names and normalized
 * seed imageKeys (`cat_*`) to bundled compressed WebP drawables in `res/drawable-nodpi/`.
 *
 * Unknown, blank, or null inputs always resolve to [R.drawable.food_placeholder].
 */
object FoodAssetRegistry {

    @DrawableRes
    val PLACEHOLDER_RES: Int = R.drawable.food_placeholder

    private val assetMap: Map<String, Int> = mapOf(
        // Canonical drawable keys
        "cat_biryani" to R.drawable.cat_biryani,
        "cat_bengali" to R.drawable.cat_bengali,
        "cat_pizza" to R.drawable.cat_pizza,
        "cat_chinese" to R.drawable.cat_chinese,
        "cat_momos" to R.drawable.cat_momos,
        "cat_north_indian" to R.drawable.cat_north_indian,
        "cat_tandoor" to R.drawable.cat_tandoor,
        "cat_mughlai" to R.drawable.cat_mughlai,
        "cat_south_indian" to R.drawable.cat_south_indian,
        "cat_burgers" to R.drawable.cat_burgers,
        "cat_fast_food" to R.drawable.cat_fast_food,
        "cat_bakery" to R.drawable.cat_bakery,
        "cat_desserts" to R.drawable.cat_desserts,
        "cat_ice_cream" to R.drawable.cat_ice_cream,
        "cat_waffle" to R.drawable.cat_waffle,
        "cat_beverages" to R.drawable.cat_beverages,
        "cat_thali" to R.drawable.cat_thali,
        "cat_seafood" to R.drawable.cat_seafood,
        "cat_chaat" to R.drawable.cat_chaat,
        "cat_snacks" to R.drawable.cat_snacks,
        "cat_continental" to R.drawable.cat_continental,
        "cat_italian" to R.drawable.cat_italian,
        "cat_mexican" to R.drawable.cat_mexican,
        "cat_asian" to R.drawable.cat_asian,
        "cat_combo" to R.drawable.cat_combo,
        "food_placeholder" to R.drawable.food_placeholder,

        // All 30 Siliguri Zomato cuisine aliases
        "biryani" to R.drawable.cat_biryani,
        "hyderabadi" to R.drawable.cat_biryani,
        "bengali" to R.drawable.cat_bengali,
        "pizzas" to R.drawable.cat_pizza,
        "pizza" to R.drawable.cat_pizza,
        "chinese" to R.drawable.cat_chinese,
        "tibetan" to R.drawable.cat_momos,
        "nepalese" to R.drawable.cat_momos,
        "momos" to R.drawable.cat_momos,
        "north indian" to R.drawable.cat_north_indian,
        "indian" to R.drawable.cat_north_indian,
        "tandoor" to R.drawable.cat_tandoor,
        "mughlai" to R.drawable.cat_mughlai,
        "south indian" to R.drawable.cat_south_indian,
        "burgers" to R.drawable.cat_burgers,
        "burger" to R.drawable.cat_burgers,
        "american" to R.drawable.cat_burgers,
        "fast food" to R.drawable.cat_fast_food,
        "bakery" to R.drawable.cat_bakery,
        "desserts" to R.drawable.cat_desserts,
        "ice cream" to R.drawable.cat_ice_cream,
        "waffle" to R.drawable.cat_waffle,
        "beverages" to R.drawable.cat_beverages,
        "thalis" to R.drawable.cat_thali,
        "thali" to R.drawable.cat_thali,
        "seafood" to R.drawable.cat_seafood,
        "chaat" to R.drawable.cat_chaat,
        "snacks" to R.drawable.cat_snacks,
        "continental" to R.drawable.cat_continental,
        "italian" to R.drawable.cat_italian,
        "mexican" to R.drawable.cat_mexican,
        "asian" to R.drawable.cat_asian,
        "malaysian" to R.drawable.cat_asian,
        "combo" to R.drawable.cat_combo,
    )

    @DrawableRes
    fun resolve(assetKeyOrCuisine: String?): Int {
        if (assetKeyOrCuisine.isNullOrBlank()) return R.drawable.food_placeholder
        val normalized = assetKeyOrCuisine.trim().lowercase()
        return assetMap[normalized] ?: R.drawable.food_placeholder
    }

    fun allKeys(): Set<String> = assetMap.keys
}
