package com.example.poketrainer.data

import com.example.poketrainer.data.remote.NetworkModule
import com.example.poketrainer.data.remote.dto.ApiErrorResponse
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

// lo que regresan los repositorios: o salio bien o salio mal, pero nunca truena
sealed interface ApiResult<out T> {

    data class Success<T>(val data: T) : ApiResult<T>

    data class Error(
        val code: Int?, // null = no hay internet o el servidor no contesto
        val message: String? = null, // el "message" que manda la API
        val fieldErrors: Map<String, List<String>> = emptyMap(), // errores por campo del 422
    ) : ApiResult<Nothing> {
        // el primer error de cada campo, ej. "email" -> "The email has already been taken."
        fun fieldError(field: String): String? = fieldErrors[field]?.firstOrNull()
    }
}

// cuando la respuesta llega pero no se puede leer
const val UNEXPECTED_ERROR = -1

suspend fun <T> safeApiCall(call: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(call())
    } catch (e: CancellationException) {
        // si se cancela la corrutina (sales de la pantalla) se deja pasar
        throw e
    } catch (e: HttpException) {
        // el servidor contesto con 4xx o 5xx, se lee el json de error
        val body = e.response()?.errorBody()?.string()
        val error = try {
            NetworkModule.gson.fromJson(body, ApiErrorResponse::class.java)
        } catch (_: Exception) {
            null
        }
        ApiResult.Error(
            code = e.code(),
            message = error?.message,
            fieldErrors = error?.errors.orEmpty(),
        )
    } catch (e: IOException) {
        // sin internet, timeout o servidor caido
        ApiResult.Error(code = null)
    } catch (e: RuntimeException) {
        // json con otra forma o algo raro, igual no se cierra la app
        ApiResult.Error(code = UNEXPECTED_ERROR, message = e.message)
    }
}
