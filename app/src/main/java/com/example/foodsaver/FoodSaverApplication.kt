package com.example.foodsaver

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class FoodSaverApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
