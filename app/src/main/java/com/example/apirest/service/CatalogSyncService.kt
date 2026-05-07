package com.example.apirest.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.example.apirest.utils.NotificationHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Estado de sincronización observable por el ViewModel/UI.
 */
sealed class SyncState {
    object Idle : SyncState()
    data class Syncing(val progress: Int, val statusText: String) : SyncState()
    object Completed : SyncState()
}

/**
 * Foreground Service que simula una sincronización del catálogo de productos.
 *
 * Características:
 * - Notificación persistente (ongoing) que NO puede descartarse manualmente.
 * - Actualización dinámica del progreso y texto de estado.
 * - Comunicación con la UI vía [syncState] StateFlow en companion object.
 * - Limpieza de recursos en onDestroy para evitar memory leaks.
 * - Compatible con Android 8+ (Notification Channels) y Android 14+ (foregroundServiceType).
 */
class CatalogSyncService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var syncJob: Job? = null

    companion object {
        /** Estado compartido que el ViewModel puede observar sin acoplarse al Service. */
        private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
        val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

        /** Acciones de Intent para controlar el servicio. */
        const val ACTION_START = "com.example.apirest.ACTION_START_SYNC"
        const val ACTION_STOP = "com.example.apirest.ACTION_STOP_SYNC"

        /**
         * Inicia el servicio de sincronización.
         */
        fun start(context: Context) {
            val intent = Intent(context, CatalogSyncService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        /**
         * Detiene el servicio de sincronización.
         */
        fun stop(context: Context) {
            val intent = Intent(context, CatalogSyncService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSync()
                return START_NOT_STICKY
            }
            else -> {
                startSync()
            }
        }
        return START_NOT_STICKY
    }

    /**
     * Inicia la simulación de sincronización con notificación foreground.
     */
    private fun startSync() {
        // Evitar iniciar si ya está corriendo
        if (syncJob?.isActive == true) return

        // Construir la notificación inicial y arrancar como foreground INMEDIATAMENTE
        val initialNotification = NotificationHelper.buildSyncNotification(
            context    = this,
            progress   = 0,
            statusText = "Preparando sincronización…"
        )
        startForeground(NotificationHelper.FOREGROUND_NOTIFICATION_ID, initialNotification)

        _syncState.value = SyncState.Syncing(0, "Preparando sincronización…")

        syncJob = serviceScope.launch {
            try {
                val steps = listOf(
                    "Conectando con el servidor…",
                    "Descargando catálogo…",
                    "Procesando productos…",
                    "Actualizando imágenes…",
                    "Sincronizando precios…",
                    "Verificando inventario…",
                    "Aplicando cambios…",
                    "Finalizando…"
                )

                for ((index, step) in steps.withIndex()) {
                    val baseProgress = (index * 100) / steps.size
                    val nextProgress = ((index + 1) * 100) / steps.size

                    // Progreso granular dentro de cada paso
                    for (p in baseProgress until nextProgress) {
                        if (!isActive) return@launch

                        _syncState.value = SyncState.Syncing(p, step)
                        updateNotification(p, step)
                        delay(150L) // Simular trabajo
                    }
                }

                // Completado
                _syncState.value = SyncState.Syncing(100, "¡Sincronización completa!")
                updateNotification(100, "¡Sincronización completa!")
                delay(1500L) // Mostrar el 100% brevemente

                _syncState.value = SyncState.Completed
                delay(500L)
                _syncState.value = SyncState.Idle

            } catch (e: CancellationException) {
                // Cancelación limpia — no hacer nada
            } finally {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    /**
     * Detiene la sincronización y limpia la notificación.
     */
    private fun stopSync() {
        syncJob?.cancel()
        syncJob = null
        _syncState.value = SyncState.Idle
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /**
     * Actualiza la notificación con el progreso actual.
     * Usa startForeground() en lugar de NotificationManagerCompat.notify()
     * para garantizar que la notificación permanezca vinculada al servicio
     * y NO pueda ser descartada por el usuario.
     */
    private fun updateNotification(progress: Int, statusText: String) {
        val notification = NotificationHelper.buildSyncNotification(
            context    = this,
            progress   = progress,
            statusText = statusText
        )
        startForeground(NotificationHelper.FOREGROUND_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        syncJob?.cancel()
        serviceScope.cancel()
        // Asegurar que el estado vuelva a Idle si el sistema destruye el servicio
        _syncState.value = SyncState.Idle
    }
}
