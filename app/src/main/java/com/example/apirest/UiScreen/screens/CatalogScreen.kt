package com.example.apirest.UiScreen.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.apirest.model.Product
import com.example.apirest.ui.theme.*
import com.example.apirest.utils.NotificationAction
import com.example.apirest.utils.NotificationActionBus
import com.example.apirest.utils.NotificationHelper
import com.example.apirest.viewmodel.CatalogState
import com.example.apirest.viewmodel.CatalogViewModel

// ─────────────────────────────────────────────────
// PANTALLA RAÍZ — alterna entre Catálogo y Carrito
// ─────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(viewModel: CatalogViewModel = viewModel()) {
    var showCart by remember { mutableStateOf(false) }
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val message = viewModel.snackbarMessage
    val context = LocalContext.current

    // ── Escuchar acciones desde las notificaciones ──
    LaunchedEffect(Unit) {
        NotificationActionBus.actions.collect { action ->
            when (action) {
                is NotificationAction.ViewCart -> showCart = true
                is NotificationAction.BuyNow -> showCart = true
                is NotificationAction.UndoAddToCart -> {
                    viewModel.removeFromCartById(action.productId)
                }
                is NotificationAction.ClearCart -> {
                    viewModel.clearCart()
                }
                is NotificationAction.UndoDelete -> {
                    viewModel.loadProducts()
                }
            }
        }
    }

    LaunchedEffect(message) {
        message?.let { text ->
            val hasError = text.contains("Error") || text.contains("❌")
            val result = snackbarHostState.showSnackbar(
                message     = text,
                actionLabel = if (hasError) "REINTENTAR" else null,
                duration    = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && hasError) viewModel.retryLastAction()
            viewModel.resetSnackbarMessage()
        }
    }

    AnimatedContent(
        targetState = showCart,
        transitionSpec = {
            if (targetState) {
                slideInHorizontally { it } + fadeIn() togetherWith
                slideOutHorizontally { -it } + fadeOut()
            } else {
                slideInHorizontally { -it } + fadeIn() togetherWith
                slideOutHorizontally { it } + fadeOut()
            }
        },
        label = "cartTransition"
    ) { isCart ->
        if (isCart) {
            CartScreen(viewModel = viewModel, onBack = { showCart = false })
        } else {
            ShopCatalogContent(
                state       = state,
                viewModel   = viewModel,
                snackbarHostState = snackbarHostState,
                onCartClick = { showCart = true }
            )
        }
    }
}

// ─────────────────────────────────────────────────
// CONTENIDO DEL CATÁLOGO
// ─────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopCatalogContent(
    state: CatalogState,
    viewModel: CatalogViewModel,
    snackbarHostState: SnackbarHostState,
    onCartClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        containerColor = Background,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    modifier          = Modifier.padding(12.dp),
                    shape             = RoundedCornerShape(16.dp),
                    containerColor    = SurfaceElevated,
                    contentColor      = OnBackground,
                    actionColor       = AccentViolet,
                    snackbarData      = data
                )
            }
        },
        topBar = {
            ShopTopBar(
                cartCount    = viewModel.cartItems.size,
                onCartClick  = onCartClick,
                onReminderClick = {
                    // TIPO 3: Recordatorio del carrito
                    val items = viewModel.cartItems
                    if (items.isNotEmpty()) {
                        val total = items.sumOf { it.price }
                        NotificationHelper.showCartReminderNotification(
                            context   = context,
                            itemCount = items.size,
                            total     = total
                        )
                    } else {
                        viewModel.snackbarMessage = "🔔 Tu carrito está vacío, agrega productos primero"
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(Background)
        ) {
            when (state) {
                is CatalogState.Loading -> LoadingShimmer()
                is CatalogState.SuccessL -> {
                    val filtered = state.products.filter {
                        searchQuery.isBlank() ||
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.category.contains(searchQuery, ignoreCase = true)
                    }
                    ProductGrid(
                        products     = filtered,
                        searchQuery  = searchQuery,
                        onSearch     = { searchQuery = it },
                        viewModel    = viewModel
                    )
                }
                is CatalogState.Error -> ErrorState(
                    message  = state.message,
                    onRetry  = viewModel::loadProducts
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────
// TOP BAR PREMIUM
// ─────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopTopBar(cartCount: Int, onCartClick: () -> Unit, onReminderClick: () -> Unit) {
    // Gradiente superior decorativo
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SurfaceDark, Background),
                    startY = 0f,
                    endY   = 300f
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Branding
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = "SHOPX",
                    style = MaterialTheme.typography.displayLarge.copy(
                        brush = Brush.horizontalGradient(
                            colors = listOf(AccentViolet, AccentGlow)
                        )
                    ),
                    fontSize   = 26.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )
                Text(
                    text  = "Catálogo Premium",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    letterSpacing = 2.sp
                )
            }

            // Botón recordatorio (campana) — lanza notificación Tipo 3
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceCard)
                    .border(1.dp, Divider, RoundedCornerShape(14.dp))
                    .clickable(onClick = onReminderClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = Icons.Outlined.Notifications,
                    contentDescription = "Enviar recordatorio",
                    tint               = AccentGlow,
                    modifier           = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Botón carrito con badge
            BadgedBox(
                badge = {
                    if (cartCount > 0) {
                        Badge(
                            containerColor = BadgeRed,
                            contentColor   = Color.White
                        ) {
                            Text(
                                text  = cartCount.toString(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceCard)
                        .border(1.dp, Divider, RoundedCornerShape(14.dp))
                        .clickable(onClick = onCartClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector        = Icons.Outlined.ShoppingBag,
                        contentDescription = "Carrito",
                        tint               = OnBackground,
                        modifier           = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────
// GRID DE PRODUCTOS
// ─────────────────────────────────────────────────
@Composable
private fun ProductGrid(
    products    : List<Product>,
    searchQuery : String,
    onSearch    : (String) -> Unit,
    viewModel   : CatalogViewModel
) {
    LazyVerticalGrid(
        columns            = GridCells.Fixed(2),
        contentPadding     = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement   = Arrangement.spacedBy(16.dp),
        modifier           = Modifier.fillMaxSize()
    ) {
        // Barra de búsqueda (ocupa las 2 columnas)
        item(span = { GridItemSpan(2) }) {
            SearchBar(
                query    = searchQuery,
                onQuery  = onSearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }

        // Label de sección
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text  = "${products.size} PRODUCTOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector        = Icons.Default.GridView,
                    contentDescription = null,
                    tint               = AccentViolet,
                    modifier           = Modifier.size(18.dp)
                )
            }
        }

        // Tarjetas de productos
        items(products, key = { it.id }) { product ->
            val context = LocalContext.current
            ProductCard(
                product  = product,
                onAdd    = {
                    viewModel.addToCart(product)
                    // TIPO 1: Notificación de producto agregado al carrito
                    NotificationHelper.showAddedToCartNotification(
                        context      = context,
                        productId    = product.id,
                        productTitle = product.title
                    )
                },
                onDelete = {
                    viewModel.removeProduct(product.id)
                    // TIPO 2: Notificación de producto eliminado
                    NotificationHelper.showProductDeletedNotification(
                        context      = context,
                        productId    = product.id,
                        productTitle = product.title
                    )
                }
            )
        }
    }
}

// ─────────────────────────────────────────────────
// BARRA DE BÚSQUEDA
// ─────────────────────────────────────────────────
@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier          = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, Divider, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector        = Icons.Default.Search,
            contentDescription = null,
            tint               = OnSurfaceVariant,
            modifier           = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        BasicTextField(
            value       = query,
            onValueChange = onQuery,
            singleLine  = true,
            textStyle   = MaterialTheme.typography.bodyLarge.copy(color = OnBackground),
            modifier    = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(
                        "Buscar productos...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = OnSurfaceVariant
                    )
                }
                inner()
            }
        )
        if (query.isNotEmpty()) {
            Icon(
                imageVector        = Icons.Default.Clear,
                contentDescription = "Borrar búsqueda",
                tint               = OnSurfaceVariant,
                modifier           = Modifier.size(18.dp).clickable { onQuery("") }
            )
        }
    }
}

// ─────────────────────────────────────────────────
// TARJETA DE PRODUCTO — diseño premium oscuro
// ─────────────────────────────────────────────────
@Composable
private fun ProductCard(product: Product, onAdd: () -> Unit, onDelete: () -> Unit) {
    var added by remember { mutableStateOf(false) }

    val cardScale by animateFloatAsState(
        targetValue  = if (added) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label        = "cardScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape     = RoundedCornerShape(20.dp),
                ambientColor = AccentViolet.copy(alpha = 0.12f),
                spotColor    = AccentViolet.copy(alpha = 0.18f)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceCard)
    ) {
        // Imagen con overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .background(SurfaceElevated)
        ) {
            AsyncImage(
                model              = product.image,
                contentDescription = product.title,
                contentScale       = ContentScale.Fit,
                modifier           = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )

            // Overlay gradiente inferior
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, SurfaceCard)
                        )
                    )
            )

            // Chip de categoría
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                shape         = RoundedCornerShape(8.dp),
                color         = AccentViolet.copy(alpha = 0.18f),
                tonalElevation = 0.dp
            ) {
                Text(
                    text     = product.category.uppercase().take(10),
                    style    = MaterialTheme.typography.labelSmall,
                    color    = AccentGlow,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    letterSpacing = 0.8.sp
                )
            }

            // Botón eliminar
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = Icons.Default.Close,
                    contentDescription = "Eliminar",
                    tint               = Color.White.copy(alpha = 0.7f),
                    modifier           = Modifier.size(14.dp)
                )
            }
        }

        // Info del producto
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text     = product.title,
                style    = MaterialTheme.typography.titleMedium,
                color    = OnBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier              = Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text  = "$${"%.0f".format(product.price)}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        brush = Brush.horizontalGradient(
                            listOf(PriceGreen, AccentGlow)
                        )
                    ),
                    fontSize = 18.sp
                )

                // Botón añadir al carrito
                AddToCartButton(
                    added   = added,
                    onClick = {
                        added = true
                        onAdd()
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────
// BOTÓN AÑADIR AL CARRITO (animado)
// ─────────────────────────────────────────────────
@Composable
private fun AddToCartButton(added: Boolean, onClick: () -> Unit) {
    val bgColor by animateColorAsState(
        targetValue = if (added) AccentVioletDim else AccentViolet,
        animationSpec = tween(300),
        label = "btnColor"
    )

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState  = added,
            transitionSpec = {
                scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn() togetherWith
                    scaleOut() + fadeOut()
            },
            label = "addIcon"
        ) { isAdded ->
            Icon(
                imageVector        = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                contentDescription = if (isAdded) "Agregado" else "Agregar al carrito",
                tint               = Color.White,
                modifier           = Modifier.size(18.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────
// SHIMMER LOADING
// ─────────────────────────────────────────────────
@Composable
private fun LoadingShimmer() {
    val shimmerColors = listOf(
        SurfaceCard,
        SurfaceElevated,
        SurfaceCard
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateX by transition.animateFloat(
        initialValue  = -1000f,
        targetValue   = 1000f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label         = "shimmerX"
    )

    LazyVerticalGrid(
        columns        = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement   = Arrangement.spacedBy(16.dp),
        modifier       = Modifier.fillMaxSize(),
        userScrollEnabled = false
    ) {
        items(6) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = shimmerColors,
                            startX = translateX - 500f,
                            endX   = translateX + 500f
                        )
                    )
            )
        }
    }
}

// ─────────────────────────────────────────────────
// ERROR STATE
// ─────────────────────────────────────────────────
@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier              = Modifier.fillMaxSize(),
        horizontalAlignment   = Alignment.CenterHorizontally,
        verticalArrangement   = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Error.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector        = Icons.Default.WifiOff,
                contentDescription = null,
                tint               = Error,
                modifier           = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text  = "Sin conexión",
            style = MaterialTheme.typography.headlineMedium,
            color = OnBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text  = message,
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 40.dp)
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onRetry,
            shape   = RoundedCornerShape(14.dp),
            colors  = ButtonDefaults.buttonColors(
                containerColor = AccentViolet,
                contentColor   = Color.White
            ),
            modifier = Modifier.height(52.dp).padding(horizontal = 8.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reintentar", style = MaterialTheme.typography.labelLarge, letterSpacing = 1.sp)
        }
    }
}

// ─────────────────────────────────────────────────
// IMPORT necesario para BasicTextField
// ─────────────────────────────────────────────────
@Composable
private fun BasicTextField(
    value         : String,
    onValueChange : (String) -> Unit,
    singleLine    : Boolean = false,
    textStyle     : androidx.compose.ui.text.TextStyle = androidx.compose.ui.text.TextStyle.Default,
    modifier      : Modifier = Modifier,
    decorationBox : @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() }
) {
    androidx.compose.foundation.text.BasicTextField(
        value          = value,
        onValueChange  = onValueChange,
        singleLine     = singleLine,
        textStyle      = textStyle,
        modifier       = modifier,
        decorationBox  = decorationBox
    )
}
