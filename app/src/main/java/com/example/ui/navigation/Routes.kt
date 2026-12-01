package com.example.ui.navigation

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val READER = "reader/{pageId}"

    fun reader(pageId: Long): String = "reader/$pageId"
}
