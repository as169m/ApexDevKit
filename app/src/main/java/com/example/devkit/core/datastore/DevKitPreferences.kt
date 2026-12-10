package com.example.devkit.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.devKitDataStore by preferencesDataStore(name = "apex_devkit_prefs")

data class DevKitUserSettings(
    val onboardingCompleted: Boolean = false,
    val developerProfile: String = "Full-Stack Developer",
    val themeId: String = "apex_cyber_blue",
    val editorFontSizeSp: Int = 13,
    val editorTabSize: Int = 2,
    val editorWordWrap: Boolean = true,
    val showQuickActions: Boolean = true,
    val showFavorites: Boolean = true,
    val showRecentHistory: Boolean = true,
    val showDeviceStatus: Boolean = true
)

class DevKitPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DEVELOPER_PROFILE = stringPreferencesKey("developer_profile")
        val THEME_ID = stringPreferencesKey("theme_id")
        val EDITOR_FONT_SIZE = intPreferencesKey("editor_font_size")
        val EDITOR_TAB_SIZE = intPreferencesKey("editor_tab_size")
        val EDITOR_WORD_WRAP = booleanPreferencesKey("editor_word_wrap")
        val SHOW_QUICK_ACTIONS = booleanPreferencesKey("show_quick_actions")
        val SHOW_FAVORITES = booleanPreferencesKey("show_favorites")
        val SHOW_RECENT_HISTORY = booleanPreferencesKey("show_recent_history")
        val SHOW_DEVICE_STATUS = booleanPreferencesKey("show_device_status")
    }

    val settingsFlow: Flow<DevKitUserSettings> = context.devKitDataStore.data.map { prefs ->
        DevKitUserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            developerProfile = prefs[Keys.DEVELOPER_PROFILE] ?: "Full-Stack Developer",
            themeId = prefs[Keys.THEME_ID] ?: "apex_cyber_blue",
            editorFontSizeSp = prefs[Keys.EDITOR_FONT_SIZE] ?: 13,
            editorTabSize = prefs[Keys.EDITOR_TAB_SIZE] ?: 2,
            editorWordWrap = prefs[Keys.EDITOR_WORD_WRAP] ?: true,
            showQuickActions = prefs[Keys.SHOW_QUICK_ACTIONS] ?: true,
            showFavorites = prefs[Keys.SHOW_FAVORITES] ?: true,
            showRecentHistory = prefs[Keys.SHOW_RECENT_HISTORY] ?: true,
            showDeviceStatus = prefs[Keys.SHOW_DEVICE_STATUS] ?: true
        )
    }

    suspend fun completeOnboarding(profile: String, themeId: String) {
        context.devKitDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.DEVELOPER_PROFILE] = profile
            prefs[Keys.THEME_ID] = themeId
        }
    }

    suspend fun setTheme(themeId: String) {
        context.devKitDataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun setDeveloperProfile(profile: String) {
        context.devKitDataStore.edit { it[Keys.DEVELOPER_PROFILE] = profile }
    }

    suspend fun updateEditorPrefs(fontSize: Int, tabSize: Int, wordWrap: Boolean) {
        context.devKitDataStore.edit {
            it[Keys.EDITOR_FONT_SIZE] = fontSize.coerceIn(10, 22)
            it[Keys.EDITOR_TAB_SIZE] = tabSize.coerceIn(2, 8)
            it[Keys.EDITOR_WORD_WRAP] = wordWrap
        }
    }

    suspend fun updateDashboardVisibility(
        quickActions: Boolean,
        favorites: Boolean,
        recentHistory: Boolean,
        deviceStatus: Boolean
    ) {
        context.devKitDataStore.edit {
            it[Keys.SHOW_QUICK_ACTIONS] = quickActions
            it[Keys.SHOW_FAVORITES] = favorites
            it[Keys.SHOW_RECENT_HISTORY] = recentHistory
            it[Keys.SHOW_DEVICE_STATUS] = deviceStatus
        }
    }

    suspend fun resetOnboarding() {
        context.devKitDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = false }
    }
}
