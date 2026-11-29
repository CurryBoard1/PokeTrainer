package com.example.poketrainer.data.remote.dto

// errors solo viene en el 422
data class ApiErrorResponse(
    val message: String,
    val errors: Map<String, List<String>>? = null,
)
