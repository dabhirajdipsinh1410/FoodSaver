package com.example.foodsaver

import java.io.Serializable

data class User(
    val userId: String? = null,
    val fullName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val dob: String? = null,
    val role: String? = null,
    val zipCode: String? = null,
    val address: String? = null,
    val profileImageUrl: String? = null
) : Serializable
