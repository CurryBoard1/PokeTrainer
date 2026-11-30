package com.example.poketrainer.data.repository

import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.local.TokenManager
import com.example.poketrainer.data.remote.PokeApiService
import com.example.poketrainer.data.remote.dto.AuthResponse
import com.example.poketrainer.data.remote.dto.LoginRequest
import com.example.poketrainer.data.remote.dto.RegisterRequest
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.safeApiCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AuthRepository(
    private val api: PokeApiService,
    private val tokenManager: TokenManager,
) {
    // true mientras haya token guardado. la navegacion lo observa para mandar al login
    val isLoggedIn: Flow<Boolean> = tokenManager.token
        .map { it != null }
        .distinctUntilChanged()

    val trainerId: Flow<Int?> = tokenManager.trainerId

    suspend fun login(email: String, password: String): ApiResult<TrainerDto> {
        val result = safeApiCall { api.login(LoginRequest(email, password)) }
        return saveSession(result)
    }

    // al registrarse la API tambien regresa el token, asi que queda con sesion
    suspend fun register(request: RegisterRequest): ApiResult<TrainerDto> {
        val result = safeApiCall { api.register(request) }
        return saveSession(result)
    }

    suspend fun logout() {
        // aunque falle (sin internet) se borra la sesion del celular
        safeApiCall { api.logout() }
        tokenManager.clear()
    }

    // eliminar cuenta: solo se borra la sesion si el servidor dijo que si
    suspend fun deleteAccount(trainerId: Int): ApiResult<Unit> {
        return when (val result = safeApiCall { api.deleteTrainer(trainerId) }) {
            is ApiResult.Success -> {
                tokenManager.clear()
                ApiResult.Success(Unit)
            }
            is ApiResult.Error -> result
        }
    }

    private suspend fun saveSession(result: ApiResult<AuthResponse>): ApiResult<TrainerDto> {
        return when (result) {
            is ApiResult.Success -> {
                tokenManager.save(result.data.accessToken, result.data.trainer.id)
                ApiResult.Success(result.data.trainer)
            }
            is ApiResult.Error -> result
        }
    }
}
