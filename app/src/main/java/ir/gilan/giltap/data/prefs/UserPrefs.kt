package ir.gilan.giltap.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "giltap_prefs")

class UserPrefs(private val context: Context) {

    private object Keys {
        val showQuickTip = booleanPreferencesKey("show_quick_tip")
        val geminiKey = stringPreferencesKey("gemini_key_enc")
        val geminiModel = stringPreferencesKey("gemini_model")
    }

    val showQuickTip: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.showQuickTip] ?: true
    }

    val geminiModel: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.geminiModel]?.takeIf { it.isNotBlank() } ?: DEFAULT_MODEL
    }

    /** True when an encrypted key is stored. Never exposes the key itself. */
    val hasGeminiKey: Flow<Boolean> = context.dataStore.data.map { prefs ->
        !prefs[Keys.geminiKey].isNullOrBlank()
    }

    /** Decrypts only at the moment of an API call. */
    suspend fun geminiKey(): String? {
        val stored = context.dataStore.data.map { it[Keys.geminiKey] }.first()
        return stored?.let { SecretCodec.decrypt(it) }
    }

    suspend fun saveGeminiKey(plain: String): Boolean {
        val clean = plain.trim()
        if (clean.isEmpty()) return clearGeminiKey()
        val encrypted = SecretCodec.encrypt(clean) ?: return false
        context.dataStore.edit { it[Keys.geminiKey] = encrypted }
        return true
    }

    suspend fun clearGeminiKey(): Boolean {
        context.dataStore.edit { it.remove(Keys.geminiKey) }
        SecretCodec.forget()
        return true
    }

    suspend fun saveGeminiModel(model: String) {
        val clean = model.trim().ifEmpty { DEFAULT_MODEL }
        context.dataStore.edit { it[Keys.geminiModel] = clean }
    }

    suspend fun dismissQuickTip() {
        context.dataStore.edit { it[Keys.showQuickTip] = false }
    }

    suspend fun restoreQuickTip() {
        context.dataStore.edit { it[Keys.showQuickTip] = true }
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
    }
}
