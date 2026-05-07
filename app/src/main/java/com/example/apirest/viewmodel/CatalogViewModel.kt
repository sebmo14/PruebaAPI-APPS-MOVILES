package com.example.apirest.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apirest.data.network.RetrofitClient
import com.example.apirest.data.repository.ProductRepository
import com.example.apirest.model.Product
import com.example.apirest.service.CatalogSyncService
import com.example.apirest.service.SyncState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface CatalogState {
    object Loading : CatalogState
    data class SuccessL(val products: List<Product>) : CatalogState
    data class Error(val message: String) : CatalogState
}

class CatalogViewModel : ViewModel() {
    var state: CatalogState by mutableStateOf(CatalogState.Loading)
        private set

    // Guardamos la última función que falló para poder reintentarla
    private var lastAction: (() -> Unit)? = null

    fun retryLastAction() {
        lastAction?.invoke() // Ejecuta la función guardada
    }

    private val repository = ProductRepository(RetrofitClient.apiService)

    // Carrito de compras
    private val _cartItems = mutableStateListOf<Product>()
    val cartItems: List<Product> get() = _cartItems

    // ── Estado de sincronización (Foreground Service) ──
    val syncState: StateFlow<SyncState> = CatalogSyncService.syncState

    /** Inicia la sincronización del catálogo en segundo plano. */
    fun startSync(context: Context) {
        CatalogSyncService.start(context)
        snackbarMessage = "🔄 Sincronización iniciada…"
    }

    /** Detiene la sincronización del catálogo. */
    fun stopSync(context: Context) {
        CatalogSyncService.stop(context)
        snackbarMessage = "⏹️ Sincronización detenida"
    }

    init {
        loadProducts()
    }

    fun loadProducts() {
        viewModelScope.launch {
            state = CatalogState.Loading
            try {
                val list = repository.fetchAllProducts()
                state = CatalogState.SuccessL(list)
                lastAction = null
            } catch (e: Exception) {
                state = CatalogState.Error("Error de conexión: ${e.message}")
                lastAction = { loadProducts() }
            }
        }
    }

    fun addToCart(product: Product) {
        _cartItems.add(product)
        snackbarMessage = "Agregado al carrito: ${product.title}"
    }

    fun removeFromCart(product: Product) {
        _cartItems.remove(product)
    }

    var snackbarMessage by mutableStateOf<String?>(null)
        internal set

    fun resetSnackbarMessage() {
        snackbarMessage = null
    }

    fun removeProduct(id: Int) {
        viewModelScope.launch {
            try {
                repository.deleteProduct(id)
                snackbarMessage = "🗑️ Producto eliminado (Simulado)"
                lastAction = null
            } catch (e: Exception) {
                snackbarMessage = "❌ Error al eliminar el producto"
                lastAction = { removeProduct(id) }
            }
        }
    }

    fun clearCart() {
        _cartItems.clear()
        snackbarMessage = "🧹 Carrito vaciado"
    }

    fun removeFromCartById(productId: Int) {
        val index = _cartItems.indexOfFirst { it.id == productId }
        if (index >= 0) {
            _cartItems.removeAt(index)
            snackbarMessage = "↩️ Producto removido del carrito"
        }
    }
}
