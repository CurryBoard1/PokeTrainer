package com.example.poketrainer.data.remote

import com.example.poketrainer.data.local.TokenManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

// le pone Accept y el token a todas las peticiones
class AuthInterceptor(private val tokenManager: TokenManager) : Interceptor {

    // en estas rutas un 401 es "correo o contraseña mal", no que se vencio el token
    private val sessionRoutes = setOf("login", "register", "logout")

    override fun intercept(chain: Interceptor.Chain): Response {
        // okhttp corre esto en un hilo aparte, por eso se puede usar runBlocking
        val token = runBlocking { tokenManager.token.first() }

        val builder = chain.request().newBuilder()
            .header("Accept", "application/json")
        if (token != null) {
            builder.header("Authorization", "Bearer $token")
        }
        val request = builder.build()

        val response = chain.proceed(request)

        // token vencido o revocado: se borra la sesion y la navegacion regresa al login
        val route = request.url.pathSegments.lastOrNull()
        if (response.code == 401 && token != null && route !in sessionRoutes) {
            runBlocking { tokenManager.clear() }
        }
        return response
    }
}
