package com.example.poketrainer.data.remote.dto

data class LoginRequest(
    val email: String,
    val password: String,
    val deviceName: String = "android",
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val passwordConfirmation: String,
    val region: String = "Kanto",
    val deviceName: String = "android",
)

data class AuthResponse(
    val trainer: TrainerDto,
    val accessToken: String,
    val tokenType: String,
)
