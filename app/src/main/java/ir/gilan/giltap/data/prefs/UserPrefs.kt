package ir.gilan.giltap.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "giltap_prefs")

class UserPrefs(private val context: Context) {

    private object Keys {
        val showQuickTip = booleanPreferencesKey("show_quick_tip")
    }

    val showQuickTip: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.showQuickTip] ?: true
    }

    suspend fun dismissQuickTip() {
        context.dataStore.edit { it[Keys.showQuickTip] = false }
    }

    suspend fun restoreQuickTip() {
        context.dataStore.edit { it[Keys.showQuickTip] = true }
    }
}
