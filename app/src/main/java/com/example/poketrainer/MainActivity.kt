package com.example.poketrainer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.poketrainer.ui.navigation.PokeTrainerNavigation
import com.example.poketrainer.ui.theme.PokeTrainerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // va antes de super.onCreate para cambiar del tema del splash al normal
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PokeTrainerTheme {
                PokeTrainerNavigation()
            }
        }
    }
}
