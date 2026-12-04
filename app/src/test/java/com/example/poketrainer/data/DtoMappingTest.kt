package com.example.poketrainer.data

import com.example.poketrainer.data.remote.NetworkModule
import com.example.poketrainer.data.remote.dto.ApiErrorResponse
import com.example.poketrainer.data.remote.dto.AuthResponse
import com.example.poketrainer.data.remote.dto.DataResponse
import com.example.poketrainer.data.remote.dto.PageResponse
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.data.remote.dto.RegisterRequest
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.remote.dto.UpdatePokemonRequest
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// los DTOs no llevan @SerializedName, dependen de que Gson tenga
// LOWER_CASE_WITH_UNDERSCORES. si alguien quita eso del NetworkModule estas pruebas fallan
class DtoMappingTest {

    private val gson = NetworkModule.gson

    @Test
    fun `login lee access_token y token_type`() {
        val json = """
            {"trainer":{"id":1,"name":"Ash Ketchum","email":"ash@example.com","region":"Kanto",
             "created_at":"2026-11-24T18:00:00+00:00","updated_at":"2026-11-24T18:00:00+00:00"},
             "access_token":"1|abc","token_type":"Bearer"}
        """.trimIndent()

        val auth = gson.fromJson(json, AuthResponse::class.java)

        assertEquals("1|abc", auth.accessToken)
        assertEquals("Bearer", auth.tokenType)
        assertEquals("Kanto", auth.trainer.region)
        assertEquals("2026-11-24T18:00:00+00:00", auth.trainer.createdAt)
    }

    @Test
    fun `pokemon lee user_id, sprite_url y el entrenador`() {
        val json = """
            {"data":{"id":7,"user_id":3,"nombre":"Bulbasaur","tipo":"grass,poison","nivel":5,
             "sprite_url":"https://example.com/1.png",
             "trainer":{"id":3,"name":"Misty","email":"misty@example.com","region":"Kanto","pokemon_count":2}}}
        """.trimIndent()
        val type = object : TypeToken<DataResponse<PokemonDto>>() {}.type

        val pokemon: PokemonDto = gson.fromJson<DataResponse<PokemonDto>>(json, type).data

        assertEquals(3, pokemon.userId)
        assertEquals("https://example.com/1.png", pokemon.spriteUrl)
        assertEquals(listOf("grass", "poison"), pokemon.tipos)
        assertEquals(2, pokemon.trainer?.pokemonCount)
    }

    @Test
    fun `sprite_url en null se queda en null`() {
        val json = """{"id":1,"user_id":1,"nombre":"Inventadomon","tipo":"normal","nivel":1,"sprite_url":null}"""

        val pokemon = gson.fromJson(json, PokemonDto::class.java)

        assertNull(pokemon.spriteUrl)
    }

    @Test
    fun `la paginacion lee current_page, last_page y per_page`() {
        val json = """
            {"data":[{"id":1,"name":"Ash","email":"a@a.com","region":"Kanto","pokemon_count":3}],
             "links":{"first":"x?page=1","last":"x?page=2","prev":null,"next":"x?page=2"},
             "meta":{"current_page":1,"last_page":2,"per_page":15,"total":16}}
        """.trimIndent()
        val type = object : TypeToken<PageResponse<TrainerDto>>() {}.type

        val page: PageResponse<TrainerDto> = gson.fromJson(json, type)

        assertEquals(1, page.meta.currentPage)
        assertEquals(2, page.meta.lastPage)
        assertEquals(15, page.meta.perPage)
        assertEquals(16, page.meta.total)
        assertEquals(3, page.data.first().pokemonCount)
        assertEquals("x?page=2", page.links?.next)
    }

    @Test
    fun `los errores 422 traen el mensaje por campo`() {
        val json = """{"message":"The nombre field is required.","errors":{"nombre":["The nombre field is required."]}}"""

        val error = gson.fromJson(json, ApiErrorResponse::class.java)

        assertEquals("The nombre field is required.", error.errors?.get("nombre")?.first())
    }

    @Test
    fun `al registrarse se manda password_confirmation y device_name`() {
        val body = gson.toJson(RegisterRequest("Ash", "ash@example.com", "12345678", "12345678"))

        assertTrue(body.contains("\"password_confirmation\":\"12345678\""))
        assertTrue(body.contains("\"device_name\":\"android\""))
        assertFalse(body.contains("passwordConfirmation"))
    }

    @Test
    fun `al editar solo viaja lo que cambio`() {
        val body = gson.toJson(UpdatePokemonRequest(nivel = 16))

        assertEquals("""{"nivel":16}""", body)
    }
}
