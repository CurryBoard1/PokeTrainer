package com.example.poketrainer

import android.app.Application
import com.example.poketrainer.di.AppContainer

// se crea antes que cualquier pantalla y vive lo mismo que la app
class PokeTrainerApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
