package com.example.poketrainer.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.poketrainer.R

// colores de la tabla 8.2. la api manda el tipo en ingles ("grass")
enum class PokemonType(val apiName: String, @param:StringRes val label: Int, val color: Color) {
    FIRE("fire", R.string.type_fire, Color(0xFFF08030)),
    WATER("water", R.string.type_water, Color(0xFF6890F0)),
    GRASS("grass", R.string.type_grass, Color(0xFF78C850)),
    ELECTRIC("electric", R.string.type_electric, Color(0xFFF8D030)),
    POISON("poison", R.string.type_poison, Color(0xFFA040A0)),
    NORMAL("normal", R.string.type_normal, Color(0xFFA8A878)),
    PSYCHIC("psychic", R.string.type_psychic, Color(0xFFF85888)),
    ICE("ice", R.string.type_ice, Color(0xFF98D8D8)),
    FIGHTING("fighting", R.string.type_fighting, Color(0xFFC03028)),
    GROUND("ground", R.string.type_ground, Color(0xFFE0C068)),
    FLYING("flying", R.string.type_flying, Color(0xFFA890F0)),
    BUG("bug", R.string.type_bug, Color(0xFFA8B820)),
    ROCK("rock", R.string.type_rock, Color(0xFFB8A038)),
    GHOST("ghost", R.string.type_ghost, Color(0xFF705898)),
    DRAGON("dragon", R.string.type_dragon, Color(0xFF7038F8)),
    DARK("dark", R.string.type_dark, Color(0xFF705848)),
    STEEL("steel", R.string.type_steel, Color(0xFFB8B8D0)),
    FAIRY("fairy", R.string.type_fairy, Color(0xFFEE99AC));

    companion object {
        fun fromApi(name: String): PokemonType? =
            entries.find { it.apiName.equals(name.trim(), ignoreCase = true) }
    }
}

// si la api manda un tipo que no esta en la tabla (pokemon inventado) sale gris
val UnknownTypeColor = Color(0xFF9E9E9E)

fun typeColor(name: String): Color = PokemonType.fromApi(name)?.color ?: UnknownTypeColor
