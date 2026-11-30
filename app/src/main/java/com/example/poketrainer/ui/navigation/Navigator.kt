package com.example.poketrainer.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

// unico lugar donde se mueve el back stack
class Navigator(private val backStack: NavBackStack<NavKey>) {

    val current: NavKey? get() = backStack.lastOrNull()

    fun navigate(key: NavKey) {
        backStack.add(key)
    }

    // regresa false si ya estamos en la raiz, ahi se cierra la app
    fun goBack(): Boolean =
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
            true
        } else {
            false
        }

    // cambia la pantalla de arriba, por ejemplo Capturar -> Detalle
    fun replaceTop(key: NavKey) {
        backStack.removeLastOrNull()
        backStack.add(key)
    }

    // borra todo el historial
    fun replaceAll(key: NavKey) {
        backStack.clear()
        backStack.add(key)
    }

    // la raiz siempre es Mi equipo para que atras regrese ahi
    fun switchTab(tab: TopLevelDestination) {
        backStack.clear()
        backStack.add(MyPokemon)
        if (tab.key != MyPokemon) backStack.add(tab.key)
    }
}
