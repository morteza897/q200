package com.nightbrowser.app

import android.content.Context

class BrowserStorage(context: Context) {
    private val prefs = context.getSharedPreferences("night_browser_local", Context.MODE_PRIVATE)

    fun addBookmark(url: String) {
        val items = prefs.getStringSet("bookmarks", emptySet()).orEmpty().toMutableSet()
        items.add(url)
        prefs.edit().putStringSet("bookmarks", items).apply()
    }

    fun bookmarks(): List<String> =
        prefs.getStringSet("bookmarks", emptySet()).orEmpty().toList().sorted()

    fun removeBookmark(url: String) {
        val items = prefs.getStringSet("bookmarks", emptySet()).orEmpty().toMutableSet()
        items.remove(url)
        prefs.edit().putStringSet("bookmarks", items).apply()
    }

    fun searchEngine(): String = prefs.getString("search_engine", "DuckDuckGo") ?: "DuckDuckGo"

    fun setSearchEngine(value: String) {
        val safeValue = value.takeIf { it in setOf("DuckDuckGo", "Google", "Bing") } ?: "DuckDuckGo"
        prefs.edit().putString("search_engine", safeValue).apply()
    }

    fun desktopMode(): Boolean = prefs.getBoolean("desktop_mode", false)

    fun setDesktopMode(enabled: Boolean) {
        prefs.edit().putBoolean("desktop_mode", enabled).apply()
    }

    fun javascriptEnabled(): Boolean = prefs.getBoolean("javascript_enabled", true)

    fun setJavascriptEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("javascript_enabled", enabled).apply()
    }

    fun imagesEnabled(): Boolean = prefs.getBoolean("images_enabled", true)

    fun setImagesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("images_enabled", enabled).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }
}
