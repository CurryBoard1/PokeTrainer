package com.example.poketrainer.ui

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

// la API manda las fechas asi: 2026-11-24T18:00:00+00:00

private val dayFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val monthFormat = DateTimeFormatter.ofPattern("MM/yyyy")

// "Capturado" en el detalle del pokemon
fun formatDate(apiDate: String?): String {
    val date = parse(apiDate) ?: return ""
    return date.format(dayFormat)
}

// "Entrenador desde" en el perfil
fun formatMonthYear(apiDate: String?): String {
    val date = parse(apiDate) ?: return ""
    return date.format(monthFormat)
}

private fun parse(apiDate: String?): ZonedDateTime? {
    if (apiDate.isNullOrBlank()) return null
    return try {
        OffsetDateTime.parse(apiDate).atZoneSameInstant(ZoneId.systemDefault())
    } catch (_: Exception) {
        null
    }
}
