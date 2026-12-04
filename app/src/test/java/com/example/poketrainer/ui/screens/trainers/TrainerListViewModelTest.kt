package com.example.poketrainer.ui.screens.trainers

import com.example.poketrainer.FakePokeApiService
import com.example.poketrainer.MainDispatcherRule
import com.example.poketrainer.data.local.TokenManager
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.data.repository.TrainerRepository
import com.example.poketrainer.httpError
import com.example.poketrainer.trainer
import com.example.poketrainer.ui.UiState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TrainerListViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = FakePokeApiService().apply {
        trainers += trainer(1, "Ash Ketchum", "Kanto")
        trainers += trainer(2, "Misty", "Kanto")
        trainers += trainer(3, "Ethan", "Johto")
    }

    // TokenManager usa DataStore y necesita un Context, aqui solo importa el id
    private val tokenManager = mockk<TokenManager> {
        every { trainerId } returns flowOf(2)
    }

    private fun crear() = TrainerListViewModel(TrainerRepository(api), tokenManager, PokemonRepository(api))

    private fun nombres(vm: TrainerListViewModel) =
        (vm.uiState.value as UiState.Success).data.map { it.name }

    @Test
    fun `al abrir carga a todos los entrenadores`() {
        val vm = crear()

        assertEquals(listOf("Ash Ketchum", "Misty", "Ethan"), nombres(vm))
    }

    @Test
    fun `sabe cual soy yo para la etiqueta Tu`() {
        val vm = crear()

        assertEquals(2, vm.myId.value)
    }

    @Test
    fun `la busqueda filtra por nombre o por region`() {
        val vm = crear()

        vm.onQueryChange("misty")
        assertEquals(listOf("Misty"), nombres(vm))

        vm.onQueryChange("johto")
        assertEquals(listOf("Ethan"), nombres(vm))

        vm.onQueryChange("")
        assertEquals(3, nombres(vm).size)
    }

    @Test
    fun `si falla al recargar no se borra la lista`() {
        val vm = crear()
        api.nextError = httpError(500)

        vm.refresh()

        assertTrue(vm.uiState.value is UiState.Success)
        assertEquals(3, nombres(vm).size)
    }
}
