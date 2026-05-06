package com.example.foodsaver

data class Notification(
    val notificationId: String? = null,
    val userId: String? = null,
    val title: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val type: String = "general" // e.g., "deal", "order", "status"
)
