package com.example.foodsaver

import android.content.Context

object AppPreferences {
    private const val PREFS_NAME = "foodsaver_prefs"
    private const val KEY_ECO_MODE = "eco_mode"

    fun isEcoMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ECO_MODE, false)
    }

    fun setEcoMode(context: Context, isEnabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ECO_MODE, isEnabled).apply()
    }
}
