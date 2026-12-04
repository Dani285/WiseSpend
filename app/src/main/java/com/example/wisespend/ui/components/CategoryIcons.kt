package com.example.wisespend.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIcon(iconName: String?): ImageVector = when (iconName) {
    "restaurant" -> Icons.Outlined.Restaurant
    "directions_car" -> Icons.Outlined.DirectionsCar
    "shopping_bag" -> Icons.Outlined.ShoppingBag
    "movie" -> Icons.Outlined.Movie
    "home" -> Icons.Outlined.Home
    "health_and_safety" -> Icons.Outlined.HealthAndSafety
    "school" -> Icons.Outlined.School
    "payments" -> Icons.Outlined.Payments
    "work" -> Icons.Outlined.Work
    "account_balance_wallet" -> Icons.Outlined.AccountBalanceWallet
    else -> Icons.Outlined.Category
}

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF607D8B)): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        if (cleaned.length == 6) {
            Color(0xFF000000 or value)
        } else {
            Color(value)
        }
    } catch (_: Exception) {
        fallback
    }
}
