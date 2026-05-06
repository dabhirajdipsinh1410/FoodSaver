package com.example.foodsaver

import java.io.Serializable

data class OrderItem(
    val orderId: String? = null,
    val paymentId: String? = null,
    val userId: String? = null,
    val sellerId: String? = null,
    val foodName: String? = null,
    val bakeryName: String? = null,
    val quantity: Int = 1,
    val totalPrice: Double = 0.0,
    val imageUrl: String? = null,
    val pickupWindow: String? = null,
    val fulfillmentType: String? = null,
    val customerAddress: String? = null,
    val status: String = "Pending",
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
