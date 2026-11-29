package com.example.poketrainer.data.remote.dto

data class TrainerDto(
    val id: Int,
    val name: String,
    val email: String,
    val region: String,
    val pokemonCount: Int? = null,
    val pokemon: List<PokemonDto>? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

data class UpdateTrainerRequest(
    val name: String? = null,
    val email: String? = null,
    val region: String? = null,
    val password: String? = null,
    val passwordConfirmation: String? = null,
)
