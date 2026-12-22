package com.nexora.tv

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Owns app-catalog state and cancels stale refreshes. Activity retains platform permissions/intents. */
class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TvAppRepository(application)
    private var appScan: Job? = null
    var apps by mutableStateOf<List<TvApp>>(emptyList())
        private set
    fun refreshApps() {
        appScan?.cancel()
        appScan = viewModelScope.launch {
            apps = withContext(Dispatchers.IO) { repository.installedApps() }
        }
    }
}
