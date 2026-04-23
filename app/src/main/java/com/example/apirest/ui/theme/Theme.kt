package com.example.apirest.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ShopDarkScheme = darkColorScheme(
    primary           = AccentViolet,
    onPrimary         = Color.White,
    primaryContainer  = AccentVioletDim,
    onPrimaryContainer= AccentGlow,

    secondary         = AccentPink,
    onSecondary       = Color.White,

    background        = Background,
    onBackground      = OnBackground,

    surface           = SurfaceDark,
    onSurface         = OnSurface,
    surfaceVariant    = SurfaceCard,
    onSurfaceVariant  = OnSurfaceVariant,

    error             = Error,
    outline           = Divider,
)

@Composable
fun ApiRestTheme(content: @Composable () -> Unit) {
    // Siempre oscuro — ignoramos dynamic color y preferencia del sistema
    MaterialTheme(
        colorScheme = ShopDarkScheme,
        typography  = ShopTypography,
        content     = content
    )
}