package com.abdul.mystrip.extension

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class PrefsManager(context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("MyStripPrefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_AUTO_SAVE = "auto_save_to_gallery"
        private const val KEY_RENDER_QUALITY = "quality_print_enabled"
    }

    // Function for set status quality
    fun setSavedQuality(quality: String) {
        sharedPreferences.edit { putString(KEY_RENDER_QUALITY, quality) }
    }

    // Function for take status print quality
    fun getSavedQuality(): String {
        return sharedPreferences.getString(KEY_RENDER_QUALITY, "Normal") ?: "Normal"
    }

    // Function for save option status
    fun setAutoSave (isEnabled: Boolean) {
        sharedPreferences.edit { putBoolean(KEY_AUTO_SAVE, isEnabled) }
    }

    // Function for checking option status
    fun isAutoSaveEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_AUTO_SAVE, true)
    }
}