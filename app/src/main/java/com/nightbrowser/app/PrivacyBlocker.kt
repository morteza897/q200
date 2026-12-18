package com.nightbrowser.app

import android.net.Uri

/** Small local denylist for common third-party tracking endpoints. This is not a full ad blocker. */
object PrivacyBlocker {
    private val blockedHosts = setOf(
        "doubleclick.net", "google-analytics.com", "googletagmanager.com",
        "connect.facebook.net", "pixel.facebook.com", "googlesyndication.com", "googleadservices.com", "adnxs.com", "taboola.com", "outbrain.com",
        "scorecardresearch.com", "hotjar.com", "clarity.ms",
        "adservice.google.com", "ads-twitter.com"
    )

    fun shouldBlock(rawUrl: String): Boolean {
        val host = runCatching { Uri.parse(rawUrl).host?.lowercase() }.getOrNull() ?: return false
        return blockedHosts.any { host == it || host.endsWith(".$it") }
    }
}
