package com.example.apirest.ui.theme

import androidx.compose.ui.graphics.Color

// ═══════════════════════════════════════════════════
// PALETA ELEGANTE — Tonos cálidos neutros + sage
// Inspirada en diseño minimalista escandinavo
// ═══════════════════════════════════════════════════

// ── Dark Theme ──────────────────────────────────
val BackgroundDark       = Color(0xFF111215)
val SurfaceDark          = Color(0xFF1A1B20)
val SurfaceCardDark      = Color(0xFF22232A)
val SurfaceElevatedDark  = Color(0xFF2A2B33)

val PrimaryDark          = Color(0xFF8FB5A3)   // Sage suave
val OnPrimaryDark        = Color(0xFF0F1E17)
val PrimaryContainerDark = Color(0xFF2A3D33)
val OnPrimaryContainerDark = Color(0xFFC4DDD2)

val SecondaryDark        = Color(0xFFC4A882)   // Arena cálida
val OnSecondaryDark      = Color(0xFF1E1508)
val SecondaryContainerDark = Color(0xFF3D3526)
val OnSecondaryContainerDark = Color(0xFFE8D5B8)

val OnSurfaceDark        = Color(0xFFE8E6E1)
val OnSurfaceVariantDark = Color(0xFF8A877F)

// ── Light Theme ─────────────────────────────────
val BackgroundLight      = Color(0xFFF8F7F4)
val SurfaceLight         = Color(0xFFFFFFFF)
val SurfaceCardLight     = Color(0xFFF2F1ED)
val SurfaceElevatedLight = Color(0xFFECEBE6)

val PrimaryLight         = Color(0xFF5E8A74)   // Sage medio
val OnPrimaryLight       = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFD4EDE0)
val OnPrimaryContainerLight = Color(0xFF1B3A2A)

val SecondaryLight       = Color(0xFF9C7E54)   // Caramelo suave
val OnSecondaryLight     = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFF0E0C8)
val OnSecondaryContainerLight = Color(0xFF3A2E1C)

val OnSurfaceLight       = Color(0xFF1C1B18)
val OnSurfaceVariantLight = Color(0xFF6D6B65)

// ── Compartidos ─────────────────────────────────
val Success              = Color(0xFF6BAF7E)
val Error                = Color(0xFFD4564E)
val PriceTag             = Color(0xFF5E8A74)   // Mismo sage del primary
val DividerColor         = Color(0xFF2E2F36)

// ── Aliases de compatibilidad Material3 ─────────
val Purple80             = PrimaryDark
val PurpleGrey80         = Color(0xFF9E9BB5)
val Pink80               = SecondaryDark
val Purple40             = PrimaryLight
val PurpleGrey40         = Color(0xFF625b71)
val Pink40               = SecondaryLight

// ── Legacy aliases (para que el código existente compile) ──
val Background           = BackgroundDark
val SurfaceCard          = SurfaceCardDark
val SurfaceElevated      = SurfaceElevatedDark
val AccentViolet         = PrimaryDark
val AccentVioletDim      = PrimaryContainerDark
val AccentGlow           = Color(0xFFB8D4C6)
val AccentPink           = SecondaryDark
val OnBackground         = OnSurfaceDark
val OnSurface            = OnSurfaceDark
val OnSurfaceVariant     = OnSurfaceVariantDark
val Divider              = DividerColor
val PriceGreen           = PriceTag
val BadgeRed             = Error
