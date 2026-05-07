package com.example.apirest.UiScreen.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.apirest.model.Product
import com.example.apirest.service.SyncState
import com.example.apirest.ui.theme.*
import com.example.apirest.utils.NotificationAction
import com.example.apirest.utils.NotificationActionBus
import com.example.apirest.utils.NotificationHelper
import com.example.apirest.viewmodel.CatalogState
import com.example.apirest.viewmodel.CatalogViewModel

@Composable
fun CatalogScreen(viewModel: CatalogViewModel = viewModel()) {
    var showCart by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val message = viewModel.snackbarMessage

    LaunchedEffect(Unit) {
        NotificationActionBus.actions.collect { action ->
            when (action) {
                is NotificationAction.ViewCart -> showCart = true
                is NotificationAction.BuyNow -> showCart = true
                is NotificationAction.UndoAddToCart -> viewModel.removeFromCartById(action.productId)
                is NotificationAction.ClearCart -> viewModel.clearCart()
                is NotificationAction.UndoDelete -> viewModel.loadProducts()
            }
        }
    }

    LaunchedEffect(message) {
        message?.let {
            val hasError = it.contains("Error") || it.contains("❌")
            val r = snackbarHostState.showSnackbar(it, if (hasError) "REINTENTAR" else null, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed && hasError) viewModel.retryLastAction()
            viewModel.resetSnackbarMessage()
        }
    }

    AnimatedContent(targetState = showCart, transitionSpec = {
        if (targetState) slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
        else slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
    }, label = "nav") { isCart ->
        if (isCart) CartScreen(viewModel, onBack = { showCart = false })
        else CatalogBody(viewModel, snackbarHostState, onCartClick = { showCart = true })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogBody(vm: CatalogViewModel, snackbar: SnackbarHostState, onCartClick: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val sync by vm.syncState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { 
            SnackbarHost(snackbar) { 
                Snackbar(
                    modifier = Modifier.padding(16.dp), 
                    shape = RoundedCornerShape(14.dp), 
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    snackbarData = it
                ) 
            } 
        },
        topBar = {
            Column {
                TopBar(vm.cartItems.size, onCartClick, sync,
                    onSync = { if (sync is SyncState.Syncing) vm.stopSync(ctx) else vm.startSync(ctx) },
                    onBell = {
                        val items = vm.cartItems
                        if (items.isNotEmpty()) NotificationHelper.showCartReminderNotification(ctx, items.size, items.sumOf { it.price })
                        else vm.snackbarMessage = "Tu carrito está vacío"
                    })
                SyncBar(sync)
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = vm.state) {
                is CatalogState.Loading -> LoadingShimmer()
                is CatalogState.SuccessL -> Grid(s.products.filter { query.isBlank() || it.title.contains(query, true) || it.category.contains(query, true) }, query, { query = it }, vm)
                is CatalogState.Error -> ErrState(s.message, vm::loadProducts)
            }
        }
    }
}

@Composable
private fun TopBar(cartCount: Int, onCart: () -> Unit, sync: SyncState, onSync: () -> Unit, onBell: () -> Unit) {
    val isSyncing = sync is SyncState.Syncing
    val rot by rememberInfiniteTransition(label = "sync").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "rot"
    )

    Surface(color = MaterialTheme.colorScheme.background) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Vitrine", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-0.5).sp)
                Text("Descubre lo mejor", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onSync) { Icon(Icons.Outlined.Sync, null, tint = if (isSyncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = if (isSyncing) Modifier.rotate(rot) else Modifier) }
            IconButton(onClick = onBell) { Icon(Icons.Outlined.Notifications, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            BadgedBox(badge = { if (cartCount > 0) Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) { Text("$cartCount", fontSize = 10.sp) } }) {
                IconButton(onClick = onCart) { Icon(Icons.Outlined.ShoppingBag, null, tint = MaterialTheme.colorScheme.onBackground) }
            }
        }
    }
}

@Composable
private fun SyncBar(sync: SyncState) {
    AnimatedVisibility(sync is SyncState.Syncing, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val s = sync as? SyncState.Syncing
        val p = s?.progress ?: 0
        val ap by animateFloatAsState(targetValue = p / 100f, animationSpec = tween(300), label = "sync_progress")
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(s?.statusText ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("$p%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { ap }, modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.primaryContainer)
        }
    }
}

@Composable
private fun Grid(products: List<Product>, query: String, onSearch: (String) -> Unit, vm: CatalogViewModel) {
    val ctx = LocalContext.current
    LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        item(span = { GridItemSpan(2) }) {
            OutlinedTextField(
                value = query, onValueChange = onSearch, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                placeholder = { Text("Buscar productos…") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton({ onSearch("") }) { Icon(Icons.Default.Clear, null) } },
                shape = RoundedCornerShape(16.dp), singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                )
            )
        }
        item(span = { GridItemSpan(2) }) { Text("${products.size} productos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp)) }
        items(products, key = { it.id }) { p ->
            ProdCard(p, onAdd = { vm.addToCart(p); NotificationHelper.showAddedToCartNotification(ctx, p.id, p.title) }, onDel = { vm.removeProduct(p.id); NotificationHelper.showProductDeletedNotification(ctx, p.id, p.title) })
        }
    }
}

@Composable
private fun ProdCard(product: Product, onAdd: () -> Unit, onDel: () -> Unit) {
    var added by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp)) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(0.9f).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                AsyncImage(product.image, product.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(20.dp))
                Surface(Modifier.align(Alignment.TopStart).padding(10.dp), shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)) {
                    Text(product.category.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), maxLines = 1)
                }
                IconButton(onDel, Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape)) {
                    Icon(Icons.Default.Close, "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }
            Column(Modifier.padding(14.dp)) {
                Text(product.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$${product.price}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    FilledIconButton({ added = true; onAdd() }, Modifier.size(36.dp), shape = RoundedCornerShape(11.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (added) Success else MaterialTheme.colorScheme.primary, contentColor = Color.White)) {
                        AnimatedContent(added, transitionSpec = { scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn() togetherWith scaleOut() + fadeOut() }, label = "add") { Icon(if (it) Icons.Default.Check else Icons.Default.Add, null, Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingShimmer() {
    val shimmerColors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), MaterialTheme.colorScheme.surface)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(-1000f, 1000f, infiniteRepeatable(tween(1200, easing = LinearEasing)), "shimmer")
    val brush = Brush.linearGradient(shimmerColors, start = Offset(x, x), end = Offset(x + 500f, x + 500f))
    LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(6) { Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(20.dp)).background(brush)) }
    }
}

@Composable
private fun ErrState(msg: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Surface(Modifier.size(72.dp), shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.WifiOff, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp)) }
        }
        Spacer(Modifier.height(20.dp))
        Text("Sin conexión", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        FilledTonalButton(onRetry, shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Reintentar") }
    }
}
