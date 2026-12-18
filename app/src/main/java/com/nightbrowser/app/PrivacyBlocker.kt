package com.nightbrowser.app

import android.net.Uri

/** Small local denylist for common third-party tracking endpoints. This is not a full ad blocker. */
object PrivacyBlocker {
    private val blockedHosts = setOf(
        "doubleclick.net", "google-analytics.com", "googletagmanager.com",
        "connect.facebook.net", "pixel.facebook.com", "googlesyndication.com", "googleadservices.com", "adnxs.com", "taboola.com", "outbrain.com",
        "scorecardresearch.com", "hotjar.com", "clarity.ms", "segment.io",
        "adservice.google.com", "ads-twitter.com", "amazon-adsystem.com",
        "criteo.com", "criteo.net", "pubmatic.com", "openx.net", "rubiconproject.com",
        "thetradedesk.com", "adsrvr.org", "quantserve.com", "quantcount.com",
        "branch.io", "app-measurement.com", "adjust.com", "appsflyer.com"
    )

    fun shouldBlock(rawUrl: String): Boolean {
        val host = runCatching { Uri.parse(rawUrl).host?.lowercase() }.getOrNull() ?: return false
        return blockedHosts.any { host == it || host.endsWith(".$it") }
    }
}
