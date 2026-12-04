package com.example.poketrainer

import com.example.poketrainer.data.remote.PokeApiService
import com.example.poketrainer.data.remote.dto.AuthResponse
import com.example.poketrainer.data.remote.dto.DataResponse
import com.example.poketrainer.data.remote.dto.LoginRequest
import com.example.poketrainer.data.remote.dto.MessageResponse
import com.example.poketrainer.data.remote.dto.PageMeta
import com.example.poketrainer.data.remote.dto.PageResponse
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.data.remote.dto.RegisterRequest
import com.example.poketrainer.data.remote.dto.StorePokemonRequest
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.remote.dto.UpdatePokemonRequest
import com.example.poketrainer.data.remote.dto.UpdateTrainerRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

// api de mentira para probar los ViewModels con los repositorios de verdad.
// guarda en memoria lo que le mandan, y si pones algo en nextError la
// siguiente llamada truena con eso (para probar 401, 422, sin internet...)
class FakePokeApiService : PokeApiService {

    val pokemons = mutableListOf<PokemonDto>()
    val trainers = mutableListOf<TrainerDto>()
    var nextError: Throwable? = null
    var calls = 0

    // lo que el server pondria como tipo al capturar (pokeapi), null = deja el que mandaste
    var serverTipo: String? = null

    var lastLogin: LoginRequest? = null
    var lastStore: StorePokemonRequest? = null
    var lastUpdate: UpdatePokemonRequest? = null

    var authResponse = AuthResponse(trainer(1, "Ash Ketchum", "Kanto"), "token123", "Bearer")

    private fun call() {
        calls++
        nextError?.let {
            nextError = null
            throw it
        }
    }

    override suspend fun register(body: RegisterRequest): AuthResponse {
        call()
        return authResponse
    }

    override suspend fun login(body: LoginRequest): AuthResponse {
        call()
        lastLogin = body
        return authResponse
    }

    override suspend fun logout(): MessageResponse {
        call()
        return MessageResponse("ok")
    }

    override suspend fun getTrainers(page: Int): PageResponse<TrainerDto> {
        call()
        return PageResponse(trainers.toList(), null, PageMeta(page, 1, 15, trainers.size))
    }

    override suspend fun getTrainer(id: Int): DataResponse<TrainerDto> {
        call()
        return DataResponse(trainers.first { it.id == id })
    }

    override suspend fun updateTrainer(id: Int, body: UpdateTrainerRequest): DataResponse<TrainerDto> {
        call()
        val old = trainers.first { it.id == id }
        val new = old.copy(
            name = body.name ?: old.name,
            email = body.email ?: old.email,
            region = body.region ?: old.region,
        )
        trainers[trainers.indexOf(old)] = new
        return DataResponse(new)
    }

    override suspend fun deleteTrainer(id: Int): MessageResponse {
        call()
        trainers.removeAll { it.id == id }
        return MessageResponse("ok")
    }

    override suspend fun getMyPokemon(page: Int): PageResponse<PokemonDto> {
        call()
        return PageResponse(pokemons.toList(), null, PageMeta(page, 1, 15, pokemons.size))
    }

    override suspend fun createPokemon(body: StorePokemonRequest): DataResponse<PokemonDto> {
        call()
        lastStore = body
        val nuevo = PokemonDto(
            id = 100,
            userId = 1,
            nombre = body.nombre,
            tipo = serverTipo ?: body.tipo,
            nivel = body.nivel,
            spriteUrl = null,
        )
        pokemons += nuevo
        return DataResponse(nuevo)
    }

    override suspend fun getPokemon(id: Int): DataResponse<PokemonDto> {
        call()
        return DataResponse(pokemons.first { it.id == id })
    }

    override suspend fun updatePokemon(id: Int, body: UpdatePokemonRequest): DataResponse<PokemonDto> {
        call()
        lastUpdate = body
        val old = pokemons.first { it.id == id }
        val new = old.copy(
            nombre = body.nombre ?: old.nombre,
            tipo = body.tipo ?: old.tipo,
            nivel = body.nivel ?: old.nivel,
        )
        pokemons[pokemons.indexOf(old)] = new
        return DataResponse(new)
    }

    override suspend fun deletePokemon(id: Int): MessageResponse {
        call()
        pokemons.removeAll { it.id == id }
        return MessageResponse("ok")
    }
}

fun trainer(id: Int, name: String, region: String) =
    TrainerDto(id = id, name = name, email = "${name.lowercase().replace(" ", ".")}@example.com", region = region)

fun pokemon(id: Int, nombre: String, tipo: String, nivel: Int = 5, userId: Int = 1) =
    PokemonDto(id = id, userId = userId, nombre = nombre, tipo = tipo, nivel = nivel, spriteUrl = null)

// un error como los que manda laravel, ej. httpError(422, """{"message":"...","errors":{...}}""")
fun httpError(code: Int, json: String = """{"message":"error"}"""): HttpException =
    HttpException(Response.error<Any>(code, json.toResponseBody("application/json".toMediaType())))
