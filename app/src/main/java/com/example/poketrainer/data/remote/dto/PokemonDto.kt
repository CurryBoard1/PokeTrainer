package com.example.poketrainer.data.remote.dto

data class PokemonDto(
    val id: Int,
    val userId: Int,
    val nombre: String,
    val tipo: String, // viene asi: "grass,poison"
    val nivel: Int,
    val spriteUrl: String?,
    val trainer: TrainerDto? = null, // solo en GET pokemons/{id}
    val createdAt: String? = null,
    val updatedAt: String? = null,
) {
    val tipos: List<String>
        get() = tipo.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

data class StorePokemonRequest(
    val nombre: String,
    val tipo: String,
    val nivel: Int = 1,
)

data class UpdatePokemonRequest(
    val nombre: String? = null,
    val tipo: String? = null,
    val nivel: Int? = null,
)
