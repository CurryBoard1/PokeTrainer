package com.example.poketrainer.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// los botones y el LevelBadge ya son pildora por defecto
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp), // campos de texto
    small = RoundedCornerShape(8.dp),      // TypeChip
    medium = RoundedCornerShape(12.dp),    // tarjetas
    large = RoundedCornerShape(16.dp),     // FAB
)
