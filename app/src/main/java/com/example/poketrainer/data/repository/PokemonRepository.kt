package com.example.poketrainer.data.repository

import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.remote.PokeApiService
import com.example.poketrainer.data.remote.dto.MessageResponse
import com.example.poketrainer.data.remote.dto.PageResponse
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.data.remote.dto.StorePokemonRequest
import com.example.poketrainer.data.remote.dto.UpdatePokemonRequest
import com.example.poketrainer.data.safeApiCall
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// para avisar a las pantallas que siguen abiertas atras (ej. Mi equipo)
sealed interface PokemonChange {
    data class Saved(val id: Int) : PokemonChange // capturado o editado
    data class Released(val id: Int) : PokemonChange // liberado
}

class PokemonRepository(private val api: PokeApiService) {

    private val _changes = MutableSharedFlow<PokemonChange>(extraBufferCapacity = 1)
    val changes: SharedFlow<PokemonChange> = _changes.asSharedFlow()

    suspend fun getMyPokemon(page: Int = 1): ApiResult<PageResponse<PokemonDto>> =
        safeApiCall { api.getMyPokemon(page) }

    suspend fun getPokemon(id: Int): ApiResult<PokemonDto> =
        safeApiCall { api.getPokemon(id).data }

    suspend fun create(body: StorePokemonRequest): ApiResult<PokemonDto> {
        val result = safeApiCall { api.createPokemon(body).data }
        if (result is ApiResult.Success) _changes.tryEmit(PokemonChange.Saved(result.data.id))
        return result
    }

    suspend fun update(id: Int, body: UpdatePokemonRequest): ApiResult<PokemonDto> {
        val result = safeApiCall { api.updatePokemon(id, body).data }
        if (result is ApiResult.Success) _changes.tryEmit(PokemonChange.Saved(id))
        return result
    }

    suspend fun delete(id: Int): ApiResult<MessageResponse> {
        val result = safeApiCall { api.deletePokemon(id) }
        if (result is ApiResult.Success) _changes.tryEmit(PokemonChange.Released(id))
        return result
    }
}
