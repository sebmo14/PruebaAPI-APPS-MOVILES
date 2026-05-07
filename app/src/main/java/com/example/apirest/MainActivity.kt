package com.example.apirest

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.apirest.UiScreen.screens.CatalogScreen
import com.example.apirest.ui.theme.ApiRestTheme
import com.example.apirest.utils.NotificationAction
import com.example.apirest.utils.NotificationActionBus
import com.example.apirest.utils.NotificationHelper
import com.example.apirest.viewmodel.CatalogViewModel

class MainActivity : ComponentActivity() {

    private lateinit var catalogViewModel: CatalogViewModel

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        NotificationHelper.createNotificationChannel(this)
        NotificationHelper.createForegroundChannel(this)
        requestNotificationPermission()

        catalogViewModel = ViewModelProvider(this)[CatalogViewModel::class.java]
        handleNotificationIntent(intent)

        setContent {
            ApiRestTheme {
                CatalogScreen(viewModel = catalogViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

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
