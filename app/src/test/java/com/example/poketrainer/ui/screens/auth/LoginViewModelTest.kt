package com.example.poketrainer.ui.screens.auth

import android.app.Application
import com.example.poketrainer.FakePokeApiService
import com.example.poketrainer.MainDispatcherRule
import com.example.poketrainer.R
import com.example.poketrainer.data.local.TokenManager
import com.example.poketrainer.data.repository.AuthRepository
import com.example.poketrainer.httpError
import com.example.poketrainer.ui.UiText
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException


@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LoginViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = FakePokeApiService()
    private val tokenManager = mockk<TokenManager>(relaxed = true) {
        every { token } returns flowOf(null)
        every { trainerId } returns flowOf(null)
    }
    private val vm = LoginViewModel(AuthRepository(api, tokenManager))

    private fun escribir(email: String, password: String) {
        vm.onEmailChange(email)
        vm.onPasswordChange(password)
    }

    @Test
    fun `correo invalido marca error y no llama a la api`() {
        escribir("ash", "password")

        vm.login()

        assertEquals(UiText.Res(R.string.error_email_invalido), vm.uiState.value.fieldErrors["email"])
        assertEquals(0, api.calls)
    }

    @Test
    fun `contrasena vacia marca error`() {
        escribir("ash@example.com", "")

        vm.login()

        assertEquals(UiText.Res(R.string.error_password_vacia), vm.uiState.value.fieldErrors["password"])
        assertEquals(0, api.calls)
    }

    @Test
    fun `login correcto guarda la sesion y avisa a la pantalla`() {
        escribir(" ash@example.com ", "password")

        vm.login()

        assertTrue(vm.uiState.value.isLoggedIn)
        assertEquals("ash@example.com", api.lastLogin?.email)
        coVerify { tokenManager.save("token123", 1) }
    }

    @Test
    fun `un 401 en el login es credenciales incorrectas, no sesion vencida`() {
        api.nextError = httpError(401, """{"message":"Las credenciales proporcionadas son incorrectas."}""")
        escribir("ash@example.com", "mala")

        vm.login()

        val state = vm.uiState.value
        assertEquals(UiText.Plain("Las credenciales proporcionadas son incorrectas."), state.errorMessage)
        assertTrue(!state.isLoggedIn)
    }

    @Test
    fun `un 429 dice que esperes un minuto`() {
        api.nextError = httpError(429)
        escribir("ash@example.com", "password")

        vm.login()

        assertEquals(UiText.Res(R.string.error_demasiados_intentos), vm.uiState.value.errorMessage)
    }

    @Test
    fun `sin internet sale el error de conexion y se puede volver a intentar`() {
        api.nextError = IOException()
        escribir("ash@example.com", "password")

        vm.login()

        val state = vm.uiState.value
        assertEquals(UiText.Res(R.string.error_sin_conexion), state.errorMessage)
        assertTrue(!state.isLoading)
        assertNull(state.fieldErrors["email"])
    }
}
