package com.example.poketrainer.data.remote.dto

data class DataResponse<T>(val data: T)

data class MessageResponse(val message: String)

data class PageResponse<T>(
    val data: List<T>,
    val links: PageLinks? = null,
    val meta: PageMeta,
)

data class PageLinks(
    val first: String? = null,
    val last: String? = null,
    val prev: String? = null,
    val next: String? = null,
)

data class PageMeta(
    val currentPage: Int,
    val lastPage: Int,
    val perPage: Int,
    val total: Int,
    val from: Int? = null,
    val to: Int? = null,
)
