package com.example.poketrainer.ui.screens.pokemon

import com.example.poketrainer.FakePokeApiService
import com.example.poketrainer.MainDispatcherRule
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.StorePokemonRequest
import com.example.poketrainer.data.remote.dto.UpdatePokemonRequest
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.httpError
import com.example.poketrainer.pokemon
import com.example.poketrainer.ui.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PokemonFormViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = FakePokeApiService()
    private val repository = PokemonRepository(api)

    @Before
    fun limpiarMensajes() = PokemonMessages.clear()

    private fun capturar() = PokemonFormViewModel(repository, editId = null)

    @Test
    fun `nombre vacio marca error y no llama a la api`() {
        val vm = capturar()
        vm.onTipoChange("fire")

        vm.save()

        assertEquals(UiText.Res(R.string.error_pokemon_nombre_vacio), vm.uiState.value.fieldErrors["nombre"])
        assertEquals(0, api.calls)
    }

    @Test
    fun `tipo vacio tambien marca error`() {
        val vm = capturar()
        vm.onNombreChange("Pikachu")

        vm.save()

        assertEquals(UiText.Res(R.string.error_tipo_vacio), vm.uiState.value.fieldErrors["tipo"])
        assertEquals(0, api.calls)
    }

    @Test
    fun `el nivel no se sale de 1 a 100`() {
        val vm = capturar()

        vm.onNivelChange(150)
        assertEquals(100, vm.uiState.value.nivel)
        vm.onNivelChange(0)
        assertEquals(1, vm.uiState.value.nivel)
    }

    @Test
    fun `capturar manda los datos y regresa el id para abrir el detalle`() {
        val vm = capturar()
        vm.onNombreChange("  Pikachu ")
        vm.onTipoChange("electric")
        vm.onNivelChange(12)

        vm.save()

        assertEquals(StorePokemonRequest("Pikachu", "electric", 12), api.lastStore)
        assertEquals(100, vm.uiState.value.savedPokemonId)
        assertEquals(
            UiText.Res(R.string.msg_captured, listOf("Pikachu")),
            PokemonMessages.messages.replayCache.last(),
        )
    }

    @Test
    fun `si pokeapi cambia el tipo se avisa en el mensaje`() {
        api.serverTipo = "grass,poison"
        val vm = capturar()
        vm.onNombreChange("Bulbasaur")
        vm.onTipoChange("grass")

        vm.save()

        assertEquals(
            UiText.Res(R.string.msg_captured_type_updated, listOf("Bulbasaur")),
            PokemonMessages.messages.replayCache.last(),
        )
    }

    @Test
    fun `un 422 pone el mensaje debajo de su campo`() {
        api.nextError = httpError(
            422,
            """{"message":"x","errors":{"nivel":["The nivel field must not be greater than 100."]}}""",
        )
        val vm = capturar()
        vm.onNombreChange("Pikachu")
        vm.onTipoChange("electric")

        vm.save()

        val state = vm.uiState.value
        assertEquals(UiText.Plain("The nivel field must not be greater than 100."), state.fieldErrors["nivel"])
        assertNull(state.savedPokemonId)
    }

    @Test
    fun `editar carga el pokemon y solo manda lo que cambio`() {
        api.pokemons += pokemon(1, "Bulbasaur", "grass,poison", nivel = 5)
        val vm = PokemonFormViewModel(repository, editId = 1)
        assertEquals("Bulbasaur", vm.uiState.value.nombre)

        vm.onNivelChange(16)
        assertEquals(1, vm.uiState.value.changesCount)
        vm.save()

        assertEquals(UpdatePokemonRequest(nombre = null, tipo = null, nivel = 16), api.lastUpdate)
        assertEquals(1, vm.uiState.value.savedPokemonId)
    }

    @Test
    fun `editar sin cambios no manda nada`() {
        api.pokemons += pokemon(1, "Bulbasaur", "grass,poison")
        val vm = PokemonFormViewModel(repository, editId = 1)
        val llamadasAlCargar = api.calls

        vm.save()

        assertEquals(llamadasAlCargar, api.calls)
        assertTrue(!vm.uiState.value.hasChanges)
    }

    @Test
    fun `un 403 al editar cierra la pantalla con su mensaje`() {
        api.pokemons += pokemon(1, "Bulbasaur", "grass,poison", userId = 2)
        val vm = PokemonFormViewModel(repository, editId = 1)
        vm.onNivelChange(20)
        api.nextError = httpError(403)

        vm.save()

        assertTrue(vm.uiState.value.mustClose)
        assertEquals(UiText.Res(R.string.error_editar_ajeno), PokemonMessages.messages.replayCache.last())
    }
}
