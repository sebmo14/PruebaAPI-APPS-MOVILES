package com.example.apirest.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat

/**
 * BroadcastReceiver que maneja las acciones de los botones de las notificaciones.
 *
 * Acciones soportadas:
 * - ACTION_UNDO_ADD_CART  → Muestra un Toast indicando que se deshizo la acción
 * - ACTION_CLEAR_CART     → Muestra un Toast indicando que se vació el carrito
 *
 * Nota: Como los ViewModels viven en la UI y este Receiver opera en segundo plano,
 * se utiliza un patrón de evento compartido (NotificationActionBus) para que la
 * Activity/Compose pueda reaccionar a las acciones.
 */
class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            NotificationHelper.ACTION_UNDO_ADD_CART -> {
                val productId = intent.getIntExtra(NotificationHelper.EXTRA_PRODUCT_ID, -1)
                val productTitle = intent.getStringExtra(NotificationHelper.EXTRA_PRODUCT_TITLE) ?: ""

                // Publicar evento para que la UI reaccione
                NotificationActionBus.postAction(
                    NotificationAction.UndoAddToCart(productId, productTitle)
                )

                Toast.makeText(
                    context,
                    "↩️ \"$productTitle\" removido del carrito",
                    Toast.LENGTH_SHORT
                ).show()

                // Cerrar la notificación
                NotificationManagerCompat.from(context).cancel(1001)
            }

            NotificationHelper.ACTION_CLEAR_CART -> {
                // Publicar evento para que la UI reaccione
                NotificationActionBus.postAction(NotificationAction.ClearCart)

                Toast.makeText(
                    context,
                    "🧹 Carrito vaciado",
                    Toast.LENGTH_SHORT
                ).show()

                // Cerrar la notificación
                NotificationManagerCompat.from(context).cancel(1003)
            }
        }
    }
}
