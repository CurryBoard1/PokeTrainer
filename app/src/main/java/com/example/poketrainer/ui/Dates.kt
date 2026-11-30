package com.example.poketrainer.ui

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

// la API manda las fechas asi: 2026-11-24T18:00:00+00:00

private val dayFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val monthFormat = DateTimeFormatter.ofPattern("MM/yyyy")

// "Capturado" en el detalle del pokemon
fun formatDate(apiDate: String?): String = parse(apiDate)?.format(dayFormat).orEmpty()

// "Entrenador desde" en el perfil
fun formatMonthYear(apiDate: String?): String = parse(apiDate)?.format(monthFormat).orEmpty()

private fun parse(apiDate: String?): ZonedDateTime? {
    if (apiDate.isNullOrBlank()) return null
    return try {
        OffsetDateTime.parse(apiDate).atZoneSameInstant(ZoneId.systemDefault())
    } catch (_: Exception) {
        null
    }
}
