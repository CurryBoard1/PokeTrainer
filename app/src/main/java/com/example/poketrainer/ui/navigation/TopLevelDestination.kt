package com.example.poketrainer.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.example.poketrainer.R

// las 3 pestañas de la barra de abajo
enum class TopLevelDestination(
    val key: NavKey,
    @param:StringRes val label: Int,
    val icon: ImageVector,
) {
    TEAM(MyPokemon, R.string.nav_team, Icons.Outlined.CatchingPokemon),
    TRAINERS(Trainers, R.string.nav_trainers, Icons.Outlined.Groups),
    PROFILE(Profile, R.string.nav_profile, Icons.Outlined.Person),
}
