package com.example.model

data class SnackItem(
    val id: String,
    val name: String,
    val priceBirr: Double,
    val category: String = "Snacks", // "Drinks", "Snacks", "Treats", "Other"
    val isAvailable: Boolean = true
)

data class CartItem(
    val snackItem: SnackItem,
    val quantity: Int
) {
    val subtotalBirr: Double
        get() = snackItem.priceBirr * quantity
}
