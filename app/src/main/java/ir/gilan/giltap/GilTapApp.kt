package ir.gilan.giltap

import android.app.Application
import ir.gilan.giltap.data.DictionaryRepository
import ir.gilan.giltap.data.local.AppDatabase
import ir.gilan.giltap.data.prefs.UserPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class GilTapApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.get(this) }
    val repository: DictionaryRepository by lazy {
        DictionaryRepository(this, database.dictionaryDao())
    }
    val prefs: UserPrefs by lazy { UserPrefs(this) }

    private val _seedReady = MutableStateFlow(false)
    val seedReady: StateFlow<Boolean> = _seedReady

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.ensureSeed()
            _seedReady.value = true
        }
    }
}
