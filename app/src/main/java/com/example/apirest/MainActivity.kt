package com.example.apirest

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.apirest.UiScreen.screens.CatalogScreen
import com.example.apirest.ui.theme.ApiRestTheme
import com.example.apirest.ui.theme.Background
import com.example.apirest.utils.NotificationAction
import com.example.apirest.utils.NotificationActionBus
import com.example.apirest.utils.NotificationHelper
import com.example.apirest.viewmodel.CatalogViewModel

class MainActivity : ComponentActivity() {

    private lateinit var catalogViewModel: CatalogViewModel

    // Lanzador para solicitar permiso de notificaciones (Android 13+)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* No necesitamos hacer nada especial si lo deniega; simplemente no se envían */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Crear el canal de notificaciones (seguro llamar múltiples veces)
        NotificationHelper.createNotificationChannel(this)

        // Solicitar permiso de notificaciones en Android 13+
        requestNotificationPermission()

        // Obtener el ViewModel para poder reaccionar a acciones de notificaciones
        catalogViewModel = ViewModelProvider(this)[CatalogViewModel::class.java]

        // Procesar intent inicial (por si la app se abrió desde una notificación)
        handleNotificationIntent(intent)

        // Hacem que status bar y nav bar sean transparentes sobre nuestro fondo oscuro
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Background.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Background.toArgb())
        )

        setContent {
            ApiRestTheme {
                CatalogScreen(viewModel = catalogViewModel)
            }
        }
    }

    // Se llama cuando la actividad ya existe y llega un nuevo Intent (launchMode=singleTop)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    /**
     * Procesa las acciones que llegan desde los botones de las notificaciones.
     */
    private fun handleNotificationIntent(intent: Intent?) {
        when (intent?.action) {
            NotificationHelper.ACTION_VIEW_CART -> {
                NotificationActionBus.postAction(NotificationAction.ViewCart)
            }
            NotificationHelper.ACTION_BUY_NOW -> {
                NotificationActionBus.postAction(NotificationAction.BuyNow)
            }
            NotificationHelper.ACTION_UNDO_DELETE -> {
                val productId = intent.getIntExtra(NotificationHelper.EXTRA_PRODUCT_ID, -1)
                if (productId != -1) {
                    NotificationActionBus.postAction(NotificationAction.UndoDelete(productId))
                    catalogViewModel.snackbarMessage = "↩️ Recargando catálogo..."
                    catalogViewModel.loadProducts()
                }
            }
        }
        // Limpiar la acción para que no se procese de nuevo al rotar la pantalla
        intent?.action = null
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}