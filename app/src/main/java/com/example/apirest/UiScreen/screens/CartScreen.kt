package com.example.apirest.UiScreen.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.apirest.model.Product
import com.example.apirest.ui.theme.*
import com.example.apirest.viewmodel.CatalogViewModel

// ─────────────────────────────────────────────────
// PANTALLA DE CARRITO — diseño premium
// ─────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(viewModel: CatalogViewModel, onBack: () -> Unit) {
    val cartItems = viewModel.cartItems
    val total     = cartItems.sumOf { it.price }

    Scaffold(
        containerColor = Background,
        topBar = {
            // AppBar de carrito
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SurfaceDark, Background)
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
                    // Botón volver
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceCard)
                            .border(1.dp, Divider, RoundedCornerShape(12.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector        = Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint               = OnBackground,
                            modifier           = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text  = "Mi Carrito",
                            style = MaterialTheme.typography.headlineMedium,
                            color = OnBackground
                        )
                        Text(
                            text  = "${cartItems.size} ${if (cartItems.size == 1) "artículo" else "artículos"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentGlow,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (cartItems.isEmpty()) {
            CartEmptyState(onBack = onBack, modifier = Modifier.padding(padding))
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // Lista de artículos
                LazyColumn(
                    modifier           = Modifier.weight(1f),
                    contentPadding     = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(cartItems, key = { _, p -> p.id.toString() + System.nanoTime() }) { index, product ->
                        AnimatedVisibility(
                            visible = true,
                            enter   = fadeIn() + slideInVertically { it / 2 }
                        ) {
                            CartItemCard(
                                product  = product,
                                index    = index + 1,
                                onRemove = { viewModel.removeFromCart(product) }
                            )
                        }
                    }
                }

                // Panel de pago
                CheckoutPanel(total = total)
            }
        }
    }
}

// ─────────────────────────────────────────────────
// TARJETA DE ARTÍCULO EN CARRITO
// ─────────────────────────────────────────────────
@Composable
private fun CartItemCard(product: Product, index: Int, onRemove: () -> Unit) {
    var dismissed by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible     = !dismissed,
        exit        = shrinkVertically(spring()) + fadeOut()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceCard)
                .border(1.dp, Divider, RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Index badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(AccentViolet.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text  = index.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentGlow
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Imagen
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceElevated)
            ) {
                AsyncImage(
                    model              = product.image,
                    contentDescription = product.title,
                    contentScale       = ContentScale.Fit,
                    modifier           = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = product.title,
                    style    = MaterialTheme.typography.titleMedium,
                    color    = OnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text  = product.category.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text  = "$${"%.2f".format(product.price)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        brush = Brush.horizontalGradient(listOf(PriceGreen, AccentGlow))
                    ),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Botón eliminar
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Error.copy(alpha = 0.12f))
                    .clickable {
                        dismissed = true
                        onRemove()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = Icons.Default.Delete,
                    contentDescription = "Eliminar del carrito",
                    tint               = Error,
                    modifier           = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────
// PANEL DE CHECKOUT
// ─────────────────────────────────────────────────
@Composable
private fun CheckoutPanel(total: Double) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Background, SurfaceDark)
                )
            )
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Column {
            // Línea divisoria decorativa
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, AccentViolet.copy(alpha = 0.5f), Color.Transparent)
                        )
                    )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Resumen de precio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text  = "TOTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text  = "$${"%.2f".format(total)}",
                        style = MaterialTheme.typography.displayLarge.copy(
                            brush = Brush.horizontalGradient(
                                listOf(PriceGreen, AccentGlow)
                            )
                        ),
                        fontSize = 28.sp
                    )
                }

                // Botón finalizar
                Button(
                    onClick = { /* TODO: pago */ },
                    shape   = RoundedCornerShape(18.dp),
                    colors  = ButtonDefaults.buttonColors(
                        containerColor = AccentViolet,
                        contentColor   = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                    modifier = Modifier
                        .shadow(
                            elevation    = 12.dp,
                            shape        = RoundedCornerShape(18.dp),
                            ambientColor = AccentViolet.copy(alpha = 0.5f),
                            spotColor    = AccentViolet.copy(alpha = 0.5f)
                        )
                ) {
                    Text(
                        text  = "PAGAR",
                        style = MaterialTheme.typography.labelLarge,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector        = Icons.Default.ArrowForward,
                        contentDescription = null,
                        modifier           = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────
// ESTADO VACÍO DEL CARRITO
// ─────────────────────────────────────────────────
@Composable
private fun CartEmptyState(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier              = modifier.fillMaxSize(),
        horizontalAlignment   = Alignment.CenterHorizontally,
        verticalArrangement   = Arrangement.Center
    ) {
        // Ícono animado
        val infiniteTransition = rememberInfiniteTransition(label = "emptyCart")
        val iconOffset by infiniteTransition.animateFloat(
            initialValue  = -6f,
            targetValue   = 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "iconFloat"
        )

        Box(
            modifier = Modifier
                .offset(y = iconOffset.dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(AccentViolet.copy(alpha = 0.2f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector        = Icons.Outlined.ShoppingCart,
                contentDescription = null,
                tint               = AccentViolet,
                modifier           = Modifier.size(54.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text  = "Carrito vacío",
            style = MaterialTheme.typography.headlineLarge,
            color = OnBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text  = "Explora el catálogo y añade\ntus productos favoritos",
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 48.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedButton(
            onClick = onBack,
            shape   = RoundedCornerShape(16.dp),
            border  = androidx.compose.foundation.BorderStroke(1.dp, AccentViolet),
            colors  = ButtonDefaults.outlinedButtonColors(contentColor = AccentViolet),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Ver catálogo", style = MaterialTheme.typography.labelLarge, letterSpacing = 1.sp)
        }
    }
}
