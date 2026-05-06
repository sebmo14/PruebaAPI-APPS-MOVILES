package com.example.apirest.utils

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Acciones que puede emitir una notificación del sistema.
 * Sirve como puente entre el BroadcastReceiver y la capa de UI (ViewModel / Compose).
 */
sealed class NotificationAction {
    data class UndoAddToCart(val productId: Int, val productTitle: String) : NotificationAction()
    data class UndoDelete(val productId: Int) : NotificationAction()
    object ClearCart : NotificationAction()
    object ViewCart : NotificationAction()
    object BuyNow : NotificationAction()
}

/**
 * Bus de eventos singleton que permite al BroadcastReceiver publicar acciones
 * y que el ViewModel/Compose las consuma de forma reactiva.
 */
object NotificationActionBus {
    private val _actions = MutableSharedFlow<NotificationAction>(extraBufferCapacity = 10)
    val actions = _actions.asSharedFlow()

    fun postAction(action: NotificationAction) {
        _actions.tryEmit(action)
    }
}
