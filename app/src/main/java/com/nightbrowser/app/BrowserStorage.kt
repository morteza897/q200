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
        prefs.getStringSet("bookmarks", emptySet()).orEmpty().toList()

    fun removeBookmark(url: String) {
        val items = prefs.getStringSet("bookmarks", emptySet()).orEmpty().toMutableSet()
        items.remove(url)
        prefs.edit().putStringSet("bookmarks", items).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }
}
