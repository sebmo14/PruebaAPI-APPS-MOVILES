package com.example.apirest.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.apirest.MainActivity
import com.example.apirest.R
import com.example.apirest.service.CatalogSyncService

/**
 * Helper para crear y mostrar las 3 tipos de notificaciones del sistema.
 *
 * TIPO 1 — Producto agregado al carrito
 *   Botones: "Ver Carrito" | "Deshacer"
 *
 * TIPO 2 — Producto eliminado del catálogo
 *   Botón:  "Deshacer Eliminación"
 *
 * TIPO 3 — Recordatorio del carrito
 *   Botones: "Comprar Ahora" | "Vaciar Carrito"
 */
object NotificationHelper {

    // ── Constantes ──────────────────────────────────
    const val CHANNEL_ID = "shopx_notifications"
    private const val CHANNEL_NAME = "ShopX Notificaciones"
    private const val CHANNEL_DESC = "Notificaciones de acciones en el catálogo y el carrito"

    // IDs fijos por tipo (para poder cancelarlas si es necesario)
    private const val NOTIF_ID_CART_ADD = 1001
    private const val NOTIF_ID_PRODUCT_DELETE = 1002
    private const val NOTIF_ID_CART_REMINDER = 1003

    // ── Foreground Service ──────────────────────────
    const val FOREGROUND_CHANNEL_ID = "shopx_foreground_service"
    private const val FOREGROUND_CHANNEL_NAME = "Sincronización en segundo plano"
    private const val FOREGROUND_CHANNEL_DESC = "Notificación persistente mientras se sincroniza el catálogo"
    const val FOREGROUND_NOTIFICATION_ID = 2001
    const val ACTION_STOP_SYNC = "com.example.apirest.ACTION_STOP_SYNC"

    // Acciones personalizadas para el BroadcastReceiver
    const val ACTION_VIEW_CART = "com.example.apirest.ACTION_VIEW_CART"
    const val ACTION_UNDO_ADD_CART = "com.example.apirest.ACTION_UNDO_ADD_CART"
    const val ACTION_UNDO_DELETE = "com.example.apirest.ACTION_UNDO_DELETE"
    const val ACTION_BUY_NOW = "com.example.apirest.ACTION_BUY_NOW"
    const val ACTION_CLEAR_CART = "com.example.apirest.ACTION_CLEAR_CART"

    const val EXTRA_PRODUCT_ID = "extra_product_id"
    const val EXTRA_PRODUCT_TITLE = "extra_product_title"

    // ── Crear canal (llamar una sola vez al inicio) ─
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Crea el canal de notificación para el Foreground Service.
     * Usa IMPORTANCE_LOW para evitar sonido/vibración en cada actualización de progreso.
     */
    fun createForegroundChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                FOREGROUND_CHANNEL_ID,
                FOREGROUND_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = FOREGROUND_CHANNEL_DESC
                setShowBadge(false)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Construye la notificación persistente (ongoing) para el Foreground Service.
     *
     * - setOngoing(true): no puede descartarse deslizando.
     * - setAutoCancel(false): no se cierra al tocarla.
     * - setProgress(): barra de progreso dinámica.
     * - Acción "Detener": permite al usuario parar la sincronización desde la notificación.
     */
    fun buildSyncNotification(
        context: Context,
        progress: Int,
        statusText: String
    ): Notification {
        // Tap → abre la app
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context, 400, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Botón "Detener" → envía intent al servicio
        val stopIntent = Intent(context, CatalogSyncService::class.java).apply {
            action = CatalogSyncService.ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            context, 401, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isComplete = progress >= 100

        return NotificationCompat.Builder(context, FOREGROUND_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_sync_notification)
            .setContentTitle(if (isComplete) "✅ Sincronización completa" else "🔄 Sincronizando catálogo…")
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                if (isComplete) "El catálogo se ha sincronizado correctamente."
                else "$statusText ($progress%)"
            ))
            .setSubText(if (isComplete) null else "$progress%")
            .setProgress(100, progress, false)
            .setOngoing(!isComplete)          // Persistente mientras se ejecuta
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)            // No emitir sonido en cada actualización
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openAppPending)
            .apply {
                if (!isComplete) {
                    addAction(
                        R.drawable.ic_delete_notification,
                        "Detener",
                        stopPending
                    )
                }
            }
            .build()
    }

    // ─────────────────────────────────────────────────
    // TIPO 1 — Producto agregado al carrito
    // ─────────────────────────────────────────────────
    fun showAddedToCartNotification(context: Context, productId: Int, productTitle: String) {
        // Botón "Ver Carrito" → abre la app con acción especial
        val viewCartIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_VIEW_CART
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val viewCartPending = PendingIntent.getActivity(
            context, 100, viewCartIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Botón "Deshacer" → BroadcastReceiver
        val undoIntent = Intent(context, NotificationReceiver::class.java).apply {
            action = ACTION_UNDO_ADD_CART
            putExtra(EXTRA_PRODUCT_ID, productId)
            putExtra(EXTRA_PRODUCT_TITLE, productTitle)
        }
        val undoPending = PendingIntent.getBroadcast(
            context, 101, undoIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cart_notification)
            .setContentTitle("🛒 Agregado al carrito")
            .setContentText(productTitle)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("\"$productTitle\" se ha añadido a tu carrito de compras."))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(viewCartPending)
            .addAction(R.drawable.ic_cart_notification, "Ver Carrito", viewCartPending)
            .addAction(R.drawable.ic_undo_notification, "Deshacer", undoPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_CART_ADD, notification)
        } catch (_: SecurityException) {
            // Permiso no concedido — se ignora silenciosamente
        }
    }

    // ─────────────────────────────────────────────────
    // TIPO 2 — Producto eliminado del catálogo
    // ─────────────────────────────────────────────────
    fun showProductDeletedNotification(context: Context, productId: Int, productTitle: String) {
        // Botón "Deshacer Eliminación" → abre la app con acción
        val undoDeleteIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_UNDO_DELETE
            putExtra(EXTRA_PRODUCT_ID, productId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val undoDeletePending = PendingIntent.getActivity(
            context, 200, undoDeleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_delete_notification)
            .setContentTitle("🗑️ Producto eliminado")
            .setContentText("Se eliminó \"$productTitle\" del catálogo")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("El producto \"$productTitle\" (ID: $productId) fue eliminado del catálogo. Puedes deshacer esta acción."))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_undo_notification, "Deshacer Eliminación", undoDeletePending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_PRODUCT_DELETE, notification)
        } catch (_: SecurityException) {
            // Permiso no concedido
        }
    }

    // ─────────────────────────────────────────────────
    // TIPO 3 — Recordatorio del carrito
    // ─────────────────────────────────────────────────
    fun showCartReminderNotification(context: Context, itemCount: Int, total: Double) {
        // Botón "Comprar Ahora" → abre la app en el carrito
        val buyNowIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_BUY_NOW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val buyNowPending = PendingIntent.getActivity(
            context, 300, buyNowIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Botón "Vaciar Carrito" → BroadcastReceiver
        val clearCartIntent = Intent(context, NotificationReceiver::class.java).apply {
            action = ACTION_CLEAR_CART
        }
        val clearCartPending = PendingIntent.getBroadcast(
            context, 301, clearCartIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cart_notification)
            .setContentTitle("🔔 ¡No olvides tu carrito!")
            .setContentText("Tienes $itemCount artículo(s) esperando")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("Tienes $itemCount artículo(s) en tu carrito con un total de $${"%.2f".format(total)}. ¡Completa tu compra ahora!"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(buyNowPending)
            .addAction(R.drawable.ic_cart_notification, "Comprar Ahora", buyNowPending)
            .addAction(R.drawable.ic_delete_notification, "Vaciar Carrito", clearCartPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_CART_REMINDER, notification)
        } catch (_: SecurityException) {
            // Permiso no concedido
        }
    }

    // Cancelar una notificación específica
    fun cancelNotification(context: Context, notifId: Int) {
        NotificationManagerCompat.from(context).cancel(notifId)
    }
}
