package com.example.apirest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.apirest.UiScreen.screens.CatalogScreen
import com.example.apirest.ui.theme.ApiRestTheme
import com.example.apirest.ui.theme.Background

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Hacem que status bar y nav bar sean transparentes sobre nuestro fondo oscuro
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Background.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Background.toArgb())
        )

        setContent {
            ApiRestTheme {
                CatalogScreen()
            }
        }
    }
}