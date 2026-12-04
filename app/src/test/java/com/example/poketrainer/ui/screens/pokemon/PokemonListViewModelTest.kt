package com.example.poketrainer.ui.screens.pokemon

import com.example.poketrainer.FakePokeApiService
import com.example.poketrainer.MainDispatcherRule
import com.example.poketrainer.R
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.pokemon
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.UiText
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class PokemonListViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = FakePokeApiService().apply {
        pokemons += pokemon(1, "Bulbasaur", "grass,poison")
        pokemons += pokemon(2, "Charmander", "fire")
        pokemons += pokemon(3, "Vulpix", "fire")
    }
    private val repository = PokemonRepository(api)

    private fun lista(vm: PokemonListViewModel) = (vm.uiState.value as UiState.Success).data

    @Test
    fun `al abrir carga mi equipo y el total`() {
        val vm = PokemonListViewModel(repository)

        assertEquals(listOf("Bulbasaur", "Charmander", "Vulpix"), lista(vm).map { it.nombre })
        assertEquals(3, vm.total.value)
    }

    @Test
    fun `sin internet sale el error de conexion`() {
        api.nextError = IOException()

        val vm = PokemonListViewModel(repository)

        assertEquals(UiState.Error(UiText.Res(R.string.error_sin_conexion), null), vm.uiState.value)
    }

    @Test
    fun `liberar lo quita de la lista sin recargar y avisa`() = runTest {
        val vm = PokemonListViewModel(repository)
        val mensajes = mutableListOf<UiText>()
        backgroundScope.launch(mainRule.dispatcher) { vm.messages.collect { mensajes += it } }
        val llamadasAntes = api.calls

        vm.release(lista(vm)[1])

        assertEquals(listOf("Bulbasaur", "Vulpix"), lista(vm).map { it.nombre })
        assertEquals(2, vm.total.value)
        assertEquals(UiText.Res(R.string.team_released, listOf("Charmander")), mensajes.single())
        // solo el DELETE, no se vuelve a pedir la lista
        assertEquals(llamadasAntes + 1, api.calls)
    }

    @Test
    fun `al capturar en otra pantalla la lista se recarga sola`() = runTest {
        val vm = PokemonListViewModel(repository)

        PokemonFormViewModel(repository, editId = null).apply {
            onNombreChange("Pikachu")
            onTipoChange("electric")
            save()
        }

        assertTrue(lista(vm).any { it.nombre == "Pikachu" })
        assertEquals(4, vm.total.value)
    }

    @Test
    fun `el filtro por tipo deja solo los de ese tipo`() {
        val vm = PokemonListViewModel(repository)
        assertEquals(listOf("fire", "grass", "poison"), vm.types.value)

        vm.onTypeSelected("fire")
        assertEquals(listOf("Charmander", "Vulpix"), lista(vm).map { it.nombre })

        // tocar el mismo chip otra vez quita el filtro
        vm.onTypeSelected("fire")
        assertEquals(3, lista(vm).size)
    }
}
