package com.example.poketrainer.data.repository

import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.remote.PokeApiService
import com.example.poketrainer.data.remote.dto.PageResponse
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.remote.dto.UpdateTrainerRequest
import com.example.poketrainer.data.safeApiCall

class TrainerRepository(private val api: PokeApiService) {

    suspend fun getTrainers(page: Int = 1): ApiResult<PageResponse<TrainerDto>> =
        safeApiCall { api.getTrainers(page) }

    // aqui la API regresa el entrenador con su lista de pokemon
    suspend fun getTrainer(id: Int): ApiResult<TrainerDto> =
        safeApiCall { api.getTrainer(id).data }

    suspend fun update(id: Int, body: UpdateTrainerRequest): ApiResult<TrainerDto> =
        safeApiCall { api.updateTrainer(id, body).data }
}
