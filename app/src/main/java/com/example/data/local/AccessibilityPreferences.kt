package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.accessibilityDataStore by preferencesDataStore(name = "accessibility_prefs")

class AccessibilityPreferences(private val context: Context) {

    private object Keys {
        val LARGE_TEXT_MODE = booleanPreferencesKey("large_text_mode")
    }

    val largeTextMode: Flow<Boolean> = context.applicationContext.accessibilityDataStore.data
        .map { prefs -> prefs[Keys.LARGE_TEXT_MODE] ?: false }

    suspend fun setLargeTextMode(enabled: Boolean) {
        context.applicationContext.accessibilityDataStore.edit { prefs ->
            prefs[Keys.LARGE_TEXT_MODE] = enabled
        }
    }
}
