package com.example.foodsaver

import java.io.Serializable

data class Deal(
    val dealId: String? = null,
    val foodName: String? = null,
    val description: String? = null,
    val originalPrice: String? = null,
    val discountedPrice: String? = null,
    val imageUrl: String? = null,
    val pickupWindow: String? = null,
    val quantity: Int? = null,
    val sellerId: String? = null,
    val sellerAddress: String? = null,
    val zipCode: String? = null,
    val timestamp: Long? = null
) : Serializable
