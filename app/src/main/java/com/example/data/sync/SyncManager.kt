package com.example.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.data.repository.RentalRepository
import com.example.model.SyncState
import com.example.model.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SyncManager(
    private val context: Context,
    private val repository: RentalRepository,
    private val scope: CoroutineScope
) {
    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private var isOnline = false
    private var syncJob: Job? = null
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    init {
        checkInitialNetwork()
        registerNetworkCallback()
        startPeriodicSync()
    }

    private fun checkInitialNetwork() {
        val activeNetwork = connectivityManager?.activeNetwork
        val capabilities = connectivityManager?.getNetworkCapabilities(activeNetwork)
        isOnline = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    private fun registerNetworkCallback() {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager?.registerNetworkCallback(
            request,
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline = true
                    Log.d("SyncManager", "Network available - triggering immediate sync")
                    triggerSync()
                }

                override fun onLost(network: Network) {
                    isOnline = false
                    _syncState.value = _syncState.value.copy(
                        status = SyncStatus.OFFLINE,
                        message = "Device offline"
                    )
                }
            }
        )
    }

    private fun startPeriodicSync() {
        syncJob?.cancel()
        syncJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                val settings = repository.getSettings()
                if (!repository.isSupabaseConfigured(settings)) {
                    _syncState.value = _syncState.value.copy(
                        status = SyncStatus.NOT_CONFIGURED,
                        message = "Supabase not configured in .env or Settings"
                    )
                } else if (!isOnline) {
                    _syncState.value = _syncState.value.copy(
                        status = SyncStatus.OFFLINE,
                        message = "Offline"
                    )
                } else {
                    executeSync()
                }
                delay(12_000L) // Auto sync loop every 12 seconds
            }
        }
    }

    fun triggerSync() {
        scope.launch(Dispatchers.IO) {
            executeSync()
        }
    }

    private suspend fun executeSync() {
        val settings = repository.getSettings()
        if (!repository.isSupabaseConfigured(settings)) {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.NOT_CONFIGURED,
                message = "Configure Supabase in Settings"
            )
            return
        }

        if (!isOnline) {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.OFFLINE,
                message = "Device offline"
            )
            return
        }

        _syncState.value = _syncState.value.copy(
            status = SyncStatus.SYNCING,
            message = "Syncing with Supabase..."
        )

        val result = repository.syncWithRemote()
        if (result.isSuccess) {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.SYNCED,
                lastSyncedAt = System.currentTimeMillis(),
                message = "Synced in realtime",
                pendingCount = 0
            )
        } else {
            val err = result.exceptionOrNull()?.message ?: "Sync error"
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.ERROR,
                message = err
            )
        }
    }
}
