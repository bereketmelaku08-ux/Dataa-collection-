package com.example.data.network

data class SeedUrl(
    val url: String,
    val label: String,
    val category: String
)

object StarterPacks {
    const val CATEGORY_ALL = "ሁሉም"
    const val CATEGORY_WEB = "ድረ-ገጾች"
    const val CATEGORY_FAVORITES = "የተወደዱ"

    val filterCategories = listOf(
        CATEGORY_ALL,
        CATEGORY_WEB,
        CATEGORY_FAVORITES
    )
}
