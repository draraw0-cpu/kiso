package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class HomeLayoutMode(val displayName: String, val subtitle: String) {
    CLASSIC_GRID("Kira Air (Lưới chuẩn)", "Màn hình chính thoáng đãng 1 trang + Kệ tiện ích vuốt phải"),
    KIRA_FLOW("Kira Flow (1 tay)", "Danh sách ứng dụng yêu thích + cuộn sóng A-Z bằng 1 ngón cái")
}

private val Context.kiraLocalDataStore by preferencesDataStore(name = "kira_local_prefs")

class LocalLauncherPrefs(private val context: Context) {

    private val appContext = context.applicationContext

    private object Keys {
        val WIDGET_IDS = stringPreferencesKey("hosted_widget_ids")
        val LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
        val DYNAMIC_ISLAND = booleanPreferencesKey("show_dynamic_island")
    }

    val hostedWidgetIds: Flow<List<Int>> = appContext.kiraLocalDataStore.data.map { prefs ->
        val raw = prefs[Keys.WIDGET_IDS].orEmpty()
        if (raw.isBlank()) emptyList()
        else raw.split(",").mapNotNull { it.trim().toIntOrNull() }.distinct()
    }

    val homeLayoutMode: Flow<HomeLayoutMode> = appContext.kiraLocalDataStore.data.map { prefs ->
        val raw = prefs[Keys.LAYOUT_MODE]
        HomeLayoutMode.entries.firstOrNull { it.name == raw } ?: HomeLayoutMode.CLASSIC_GRID
    }

    val showDynamicIsland: Flow<Boolean> = appContext.kiraLocalDataStore.data.map { prefs ->
        prefs[Keys.DYNAMIC_ISLAND] ?: true
    }

    suspend fun addHostedWidgetId(widgetId: Int) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val current = prefs[Keys.WIDGET_IDS].orEmpty()
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableList()
            if (widgetId !in current) {
                current.add(widgetId)
                prefs[Keys.WIDGET_IDS] = current.joinToString(",")
            }
        }
    }

    suspend fun removeHostedWidgetId(widgetId: Int) {
        appContext.kiraLocalDataStore.edit { prefs ->
            val current = prefs[Keys.WIDGET_IDS].orEmpty()
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filterNot { it == widgetId }
            prefs[Keys.WIDGET_IDS] = current.joinToString(",")
        }
    }

    suspend fun setHomeLayoutMode(mode: HomeLayoutMode) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.LAYOUT_MODE] = mode.name
        }
    }

    suspend fun setShowDynamicIsland(enabled: Boolean) {
        appContext.kiraLocalDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_ISLAND] = enabled
        }
    }
}
