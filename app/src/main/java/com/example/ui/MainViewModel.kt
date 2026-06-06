package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityRecordEntity
import com.example.data.SyncLogEntity
import com.example.data.SyncRepository
import com.example.sync.NotificationHelper
import com.example.sync.SyncWorker
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SyncRepository(application)
    private val TAG = "MainViewModel"

    // Exposed Flows from Room
    val allRecords: StateFlow<List<ActivityRecordEntity>> = repository.allRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingRecords: StateFlow<List<ActivityRecordEntity>> = repository.pendingRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncLogs: StateFlow<List<SyncLogEntity>> = repository.syncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Loading states
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Oauth state details
    private val _isHuaweiConnected = MutableStateFlow(false)
    val isHuaweiConnected: StateFlow<Boolean> = _isHuaweiConnected.asStateFlow()

    private val _isStravaConnected = MutableStateFlow(false)
    val isStravaConnected: StateFlow<Boolean> = _isStravaConnected.asStateFlow()

    private val _stravaAthleteName = MutableStateFlow<String?>(null)
    val stravaAthleteName: StateFlow<String?> = _stravaAthleteName.asStateFlow()

    private val _isAutoSyncEnabled = MutableStateFlow(false)
    val isAutoSyncEnabled: StateFlow<Boolean> = _isAutoSyncEnabled.asStateFlow()

    // Client IDs & Secrets Config Flow
    private val _huaweiClientId = MutableStateFlow("")
    val huaweiClientId: StateFlow<String> = _huaweiClientId.asStateFlow()

    private val _huaweiClientSecret = MutableStateFlow("")
    val huaweiClientSecret: StateFlow<String> = _huaweiClientSecret.asStateFlow()

    private val _stravaClientId = MutableStateFlow("")
    val stravaClientId: StateFlow<String> = _stravaClientId.asStateFlow()

    private val _stravaClientSecret = MutableStateFlow("")
    val stravaClientSecret: StateFlow<String> = _stravaClientSecret.asStateFlow()

    // Interactive selections list
    val selectedRecordIds = mutableStateListOf<String>()

    // Notification Event flow to present Snackbars
    private val _uiEvents = MutableSharedFlow<String>()
    val uiEvents: SharedFlow<String> = _uiEvents.asSharedFlow()

    init {
        updateConnectionStates()
    }

    fun updateConnectionStates() {
        _isHuaweiConnected.value = repository.tokenManager.isHuaweiConnected
        _isStravaConnected.value = repository.tokenManager.isStravaConnected
        _stravaAthleteName.value = repository.tokenManager.stravaAthleteName
        _isAutoSyncEnabled.value = repository.tokenManager.isAutoSyncEnabled

        _huaweiClientId.value = repository.tokenManager.huaweiClientId
        _huaweiClientSecret.value = repository.tokenManager.huaweiClientSecret
        _stravaClientId.value = repository.tokenManager.stravaClientId
        _stravaClientSecret.value = repository.tokenManager.stravaClientSecret
    }

    // Toggle selected item
    fun toggleSelection(id: String) {
        if (selectedRecordIds.contains(id)) {
            selectedRecordIds.remove(id)
        } else {
            selectedRecordIds.add(id)
        }
    }

    // Toggle Select All
    fun toggleSelectAll(records: List<ActivityRecordEntity>) {
        if (selectedRecordIds.size == records.size) {
            selectedRecordIds.clear()
        } else {
            selectedRecordIds.clear()
            selectedRecordIds.addAll(records.map { it.id })
        }
    }

    // Save developer settings
    fun saveCredentials(hwId: String, hwSecret: String, strId: String, strSecret: String) {
        viewModelScope.launch {
            repository.tokenManager.huaweiClientId = hwId
            repository.tokenManager.huaweiClientSecret = hwSecret
            repository.tokenManager.stravaClientId = strId
            repository.tokenManager.stravaClientSecret = strSecret
            updateConnectionStates()
            _uiEvents.emit("Credenciales de API guardadas con éxito")
        }
    }

    // Toggle background sync WorkManager
    fun toggleAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            repository.tokenManager.isAutoSyncEnabled = enabled
            updateConnectionStates()
            if (enabled) {
                SyncWorker.startPeriodicSync(getApplication())
                _uiEvents.emit("Sincronización automática activada (cada 3 horas)")
            } else {
                SyncWorker.stopPeriodicSync(getApplication())
                _uiEvents.emit("Sincronización automática desactivada")
            }
        }
    }

    // Fetch and download workouts of last 14 days from Huawei
    fun fetchWorkoutsFromHuawei() {
        viewModelScope.launch {
            if (!repository.tokenManager.isHuaweiConnected) {
                _uiEvents.emit("Conecta primero tu cuenta de Huawei Health")
                return@launch
            }
            _isRefreshing.value = true
            val result = repository.fetchHuaweiWorkouts(14)
            _isRefreshing.value = false
            if (result.isSuccess) {
                val size = result.getOrDefault(0)
                _uiEvents.emit("Descargados $size entrenamientos recientes de Huawei")
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "Error desconocido"
                _uiEvents.emit("Error de descarga: $err")
            }
        }
    }

    // Generate trial mock records
    fun generateMockWorkouts() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.generateMockTrials()
            _isRefreshing.value = false
            selectedRecordIds.clear()
            _uiEvents.emit("3 entrenamientos de prueba generados en el historial")
        }
    }

    // Sync selected items with Strava
    fun syncSelectedWorkouts() {
        viewModelScope.launch {
            if (selectedRecordIds.isEmpty()) {
                _uiEvents.emit("Ningún entrenamiento seleccionado")
                return@launch
            }
            if (!repository.tokenManager.isStravaConnected) {
                _uiEvents.emit("Conecta primero tu cuenta de Strava")
                return@launch
            }

            _isSyncing.value = true
            val itemsToSync = selectedRecordIds.toList()
            selectedRecordIds.clear()

            var successCount = 0
            var failCount = 0
            var lastSuccessName = ""
            var lastFailName = ""
            var lastFailError = ""

            for (id in itemsToSync) {
                val record = allRecords.value.find { it.id == id }
                val workoutName = record?.name ?: "Entrenamiento"

                val result = repository.syncToStrava(id)
                if (result.isSuccess) {
                    successCount++
                    lastSuccessName = workoutName
                } else {
                    failCount++
                    lastFailName = workoutName
                    lastFailError = result.exceptionOrNull()?.localizedMessage ?: "Error de red o expiración"
                }
            }

            _isSyncing.value = false
            if (failCount == 0) {
                // Post success notifications
                if (successCount == 1) {
                    NotificationHelper.showSuccessNotification(getApplication(), lastSuccessName)
                } else {
                    NotificationHelper.showBatchSuccessNotification(getApplication(), successCount)
                }
                _uiEvents.emit("¡Sincronización exitosa! $successCount subidos a Strava")
            } else {
                // Post failures or partial success/failures notifications
                if (successCount == 0 && failCount == 1) {
                    NotificationHelper.showFailureNotification(getApplication(), lastFailName, lastFailError)
                } else {
                    NotificationHelper.showBatchFailureNotification(getApplication(), successCount, failCount)
                }
                _uiEvents.emit("Sincronización finalizada: $successCount éxitos, $failCount fallidos")
            }
        }
    }

    // Connect with mock user info to bypass sandboxed offline runs
    fun connectMockHuawei() {
        viewModelScope.launch {
            repository.tokenManager.huaweiAccessToken = "mock_access_token_hw_" + System.currentTimeMillis()
            repository.tokenManager.huaweiRefreshToken = "mock_refresh_token_hw"
            repository.tokenManager.huaweiExpiresAt = System.currentTimeMillis() + 3600 * 1000
            updateConnectionStates()
            _uiEvents.emit("Huawei Conectado (Entorno Sandbox/Desarrollo)")
        }
    }

    fun connectMockStrava() {
        viewModelScope.launch {
            repository.tokenManager.stravaAccessToken = "mock_access_token_str_" + System.currentTimeMillis()
            repository.tokenManager.stravaRefreshToken = "mock_refresh_token_str"
            repository.tokenManager.stravaExpiresAt = System.currentTimeMillis() + 3600 * 1000
            repository.tokenManager.stravaAthleteName = "Usuario de Pruebas"
            updateConnectionStates()
            _uiEvents.emit("Strava Conectado (Entorno Sandbox/Desarrollo)")
        }
    }

    // Logout controllers
    fun disconnectHuawei() {
        viewModelScope.launch {
            repository.tokenManager.clearHuaweiTokens()
            updateConnectionStates()
            _uiEvents.emit("Conexión con Huawei finalizada")
        }
    }

    fun disconnectStrava() {
        viewModelScope.launch {
            repository.tokenManager.clearStravaTokens()
            updateConnectionStates()
            _uiEvents.emit("Conexión con Strava finalizada")
        }
    }

    // Database cleaner
    fun clearCache() {
        viewModelScope.launch {
            repository.clearLocalCache()
            selectedRecordIds.clear()
            _uiEvents.emit("Datos locales limpiados correctamente")
        }
    }

    // OAuth Incoming URL Deep Link Handler
    fun handleDeepLink(uri: Uri) {
        viewModelScope.launch {
            val code = uri.getQueryParameter("code")
            val host = uri.host
            val path = uri.path ?: ""

            Log.d(TAG, "Parsing deep link URI: $uri | Host: $host | Path: $path")

            if (code.isNullOrEmpty()) {
                val error = uri.getQueryParameter("error") ?: "Error desconocido en inicio de sesión web"
                _uiEvents.emit("Error de Autorización: $error")
                return@launch
            }

            // Determine redirect target
            if (uri.toString().contains("huawei")) {
                _isRefreshing.value = true
                try {
                    val success = repository.exchangeHuaweiCode(code, "healthsync://oauth/huawei")
                    if (success) {
                        _uiEvents.emit("¡Éxito! Huawei Health conectado correctamente")
                    } else {
                        _uiEvents.emit("No se pudo completar el intercambio de claves con Huawei")
                    }
                } catch (e: Exception) {
                    _uiEvents.emit("Falla con Huawei OAuth: ${e.localizedMessage}")
                } finally {
                    _isRefreshing.value = false
                    updateConnectionStates()
                }
            } else if (uri.toString().contains("strava")) {
                _isRefreshing.value = true
                try {
                    val success = repository.exchangeStravaCode(code)
                    if (success) {
                        _uiEvents.emit("¡Éxito! Strava Sport conectado correctamente")
                    } else {
                        _uiEvents.emit("No se pudo completar el intercambio de claves con Strava")
                    }
                } catch (e: Exception) {
                    _uiEvents.emit("Falla con Strava OAuth: ${e.localizedMessage}")
                } finally {
                    _isRefreshing.value = false
                    updateConnectionStates()
                }
            } else {
                // Ambiguous path fallback
                _uiEvents.emit("Enlace de retorno no reconocido: $uri")
            }
        }
    }
}
