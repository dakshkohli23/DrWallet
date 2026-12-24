package com.drwallet.app

/** Every icon the user can pick for categories, goals and the profile. Keys are stored in the saved data. */
val iconMap: Map<String, Int> = mapOf(
    "utensils" to R.drawable.lucide_utensils,
    "coffee" to R.drawable.lucide_coffee,
    "shopping_cart" to R.drawable.lucide_shopping_cart,
    "shopping_bag" to R.drawable.lucide_shopping_bag,
    "car" to R.drawable.lucide_car,
    "plane" to R.drawable.lucide_plane,
    "house" to R.drawable.lucide_house,
    "lightbulb" to R.drawable.lucide_lightbulb,
    "smartphone" to R.drawable.lucide_smartphone,
    "film" to R.drawable.lucide_film,
    "gamepad_2" to R.drawable.lucide_gamepad_2,
    "heart_pulse" to R.drawable.lucide_heart_pulse,
    "graduation_cap" to R.drawable.lucide_graduation_cap,
    "shirt" to R.drawable.lucide_shirt,
    "gift" to R.drawable.lucide_gift,
    "briefcase" to R.drawable.lucide_briefcase,
    "receipt" to R.drawable.lucide_receipt,
    "package" to R.drawable.lucide_package,
    "credit_card" to R.drawable.lucide_credit_card,
    "wrench" to R.drawable.lucide_wrench,
    "music" to R.drawable.lucide_music,
    "activity" to R.drawable.lucide_activity,
    "banknote" to R.drawable.lucide_banknote,
    "star" to R.drawable.lucide_star,
    "heart" to R.drawable.lucide_heart,
    "laptop" to R.drawable.lucide_laptop,
    "shield" to R.drawable.lucide_shield,
    "target" to R.drawable.lucide_target,
    "users" to R.drawable.lucide_users,
    "user" to R.drawable.lucide_user,
    "sun" to R.drawable.lucide_sun,
    "moon" to R.drawable.lucide_moon,
    "wallet" to R.drawable.lucide_wallet,
    "landmark" to R.drawable.lucide_landmark,
    "trending_up" to R.drawable.lucide_trending_up
)

fun iconFor(key: String): Int = iconMap[key] ?: R.drawable.lucide_package

val categoryIconKeys = listOf(
    "utensils", "coffee", "shopping_cart", "shopping_bag", "car", "plane", "house", "lightbulb",
    "smartphone", "film", "gamepad_2", "heart_pulse", "graduation_cap", "shirt", "gift", "briefcase",
    "receipt", "package", "credit_card", "wrench", "music", "activity"
)
val goalIconKeys = listOf("target", "plane", "house", "car", "laptop", "smartphone", "gift", "graduation_cap", "sun", "shield", "star", "heart")
val avatarIconKeys = listOf("av01", "av02", "av03", "av04", "av05", "av06", "av07", "av08", "av09", "av10", "av11", "av12")

fun defaultCategoryIcon(name: String): String = when (name) {
    "Food" -> "utensils"
    "Travel" -> "plane"
    "Bills" -> "lightbulb"
    "Shopping" -> "shopping_bag"
    "Health" -> "heart_pulse"
    "Rent" -> "house"
    "Split" -> "users"
    else -> "package"
}

fun normCategoryIcon(raw: String, name: String): String = if (iconMap.containsKey(raw)) raw else defaultCategoryIcon(name)
fun normGoalIcon(raw: String): String = if (iconMap.containsKey(raw)) raw else "target"
fun normAvatar(raw: String): String = if (raw in avatarIconKeys) raw else "av01"

val incomeIconKeys = listOf("banknote", "briefcase", "laptop", "trending_up", "gift", "credit_card", "wallet", "star", "shopping_bag", "heart", "house", "activity")
