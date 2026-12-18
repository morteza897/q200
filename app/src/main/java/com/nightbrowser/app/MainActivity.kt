package com.nightbrowser.app

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val Bg = Color(0xFF080D17)
private val Panel = Color(0xFF151E2D)
private val Accent = Color(0xFF91A4FF)
private val Muted = Color(0xFF9AA8BD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WebView.setWebContentsDebuggingEnabled(false)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) { NightBrowser(this) } }
    }
}

private data class BrowserTab(val id: Int, var url: String, var title: String = "New tab")

@Composable
private fun NightBrowser(context: Context) {
    val storage = remember { BrowserStorage(context) }
    val tabs = remember { mutableStateListOf(BrowserTab(1, "https://duckduckgo.com")) }
    var selected by remember { mutableIntStateOf(1) }
    var address by remember { mutableStateOf("https://duckduckgo.com") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var privateMode by remember { mutableStateOf(false) }
    var pageTitle by remember { mutableStateOf("New tab") }
    var showPanel by remember { mutableStateOf("") }
    var nextId by remember { mutableIntStateOf(2) }
    val activeTab = tabs.firstOrNull { it.id == selected }

    fun navigate(input: String) {
        val value = input.trim()
        if (value.isBlank()) return
        val target = when {
            value.startsWith("https://") || value.startsWith("http://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> "https://duckduckgo.com/?q=" + Uri.encode(value)
        }
        address = target
        activeTab?.url = target
        webView?.loadUrl(target)
    }
    fun newTab() {
        val tab = BrowserTab(nextId++, "https://duckduckgo.com")
        tabs.add(tab); selected = tab.id; address = tab.url; webView?.loadUrl(tab.url)
    }
    fun switchTab(tab: BrowserTab) {
        selected = tab.id; address = tab.url; webView?.loadUrl(tab.url)
    }

    BackHandler(enabled = webView?.canGoBack() == true || showPanel.isNotEmpty()) {
        if (showPanel.isNotEmpty()) showPanel = "" else webView?.goBack()
    }

    Column(Modifier.fillMaxSize().background(Bg).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("NIGHT", color = Color.White, fontSize = 23.sp)
            Spacer(Modifier.width(6.dp))
            Text("BROWSER", color = Accent, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(if (privateMode) "PRIVATE" else "PROTECTED", color = if (privateMode) Accent else Muted, fontSize = 10.sp)
        }
        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = address, onValueChange = { address = it }, modifier = Modifier.weight(1f), singleLine = true, placeholder = { Text("Search or enter address") }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Accent, unfocusedBorderColor = Color.Transparent))
            Spacer(Modifier.width(6.dp))
            Button(onClick = { navigate(address) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("GO") }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (webView?.canGoBack() == true) webView?.goBack() }) { Text("‹", fontSize = 22.sp) }
            TextButton(onClick = { if (webView?.canGoForward() == true) webView?.goForward() }) { Text("›", fontSize = 22.sp) }
            TextButton(onClick = { webView?.reload() }) { Text("↻", fontSize = 20.sp) }
            TextButton(onClick = { activeTab?.url?.let { storage.addBookmark(it) }; showPanel = "Bookmarks" }) { Text("☆") }
            TextButton(onClick = { showPanel = "Tabs" }) { Text("▢ ${tabs.size}") }
            TextButton(onClick = { showPanel = "Menu" }) { Text("⋮") }
        }
        if (showPanel.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(showPanel, color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showPanel = "" }) { Text("CLOSE") }
                    }
                    when (showPanel) {
                        "Tabs" -> {
                            tabs.forEach { tab -> Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { switchTab(tab); showPanel = "" }, modifier = Modifier.weight(1f)) { Text(tab.title.ifBlank { tab.url }, maxLines = 1) }
                                TextButton(onClick = { tabs.remove(tab); if (tabs.isEmpty()) newTab() else if (selected == tab.id) switchTab(tabs.first()) }) { Text("×") }
                            } }
                            Button(onClick = { newTab(); showPanel = "" }) { Text("New tab") }
                        }
                        "Bookmarks" -> LazyColumn { items(storage.bookmarks()) { url -> TextButton(onClick = { navigate(url); showPanel = "" }) { Text(url, maxLines = 1) } } }
                        "Menu" -> {
                            TextButton(onClick = { privateMode = !privateMode; CookieManager.getInstance().setAcceptCookie(!privateMode); webView?.let { CookieManager.getInstance().setAcceptThirdPartyCookies(it, !privateMode) }; CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush(); webView?.clearCache(true); webView?.clearHistory(); showPanel = "" }) { Text(if (privateMode) "Turn off private mode" else "New private session") }
                            TextButton(onClick = { showPanel = "Bookmarks" }) { Text("Bookmarks") }
                            TextButton(onClick = { showPanel = "History" }) { Text("History") }
                            TextButton(onClick = { webView?.clearCache(true); CookieManager.getInstance().removeAllCookies(null); storage.clearHistory() }) { Text("Clear browsing data") }
                            Text("Tracker blocking: basic list. IP masking requires a VPN/proxy configured separately.", color = Muted, fontSize = 12.sp)
                        }
                        "History" -> LazyColumn { items(storage.history()) { url -> TextButton(onClick = { navigate(url); showPanel = "" }) { Text(url, maxLines = 1) } } }
                    }
                }
            }
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.loadsImagesAutomatically = true
                    settings.blockNetworkImage = false
                    settings.setSupportMultipleWindows(false)
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?) =
                            if (request?.url?.toString()?.let { PrivacyBlocker.shouldBlock(it) } == true) android.webkit.WebResourceResponse("text/plain", "utf-8", null) else super.shouldInterceptRequest(view, request)
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (!privateMode && !url.isNullOrBlank()) storage.addHistory(url)
                            if (!url.isNullOrBlank()) { address = url; activeTab?.url = url }
                            pageTitle = view?.title ?: "NIGHT BROWSER"
                            activeTab?.title = pageTitle
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onReceivedTitle(view: WebView?, title: String?) { pageTitle = title ?: "NIGHT BROWSER" }
                    }
                    setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                        runCatching {
                            val request = DownloadManager.Request(Uri.parse(url))
                                .setMimeType(mimeType)
                                .addRequestHeader("User-Agent", userAgent)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "night-" + System.currentTimeMillis())
                            (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                        }
                    })
                    if (privateMode) { CookieManager.getInstance().setAcceptCookie(false); CookieManager.getInstance().setAcceptThirdPartyCookies(this, false); clearCache(true); clearHistory(); CookieManager.getInstance().removeAllCookies(null) }
                    loadUrl(activeTab?.url ?: "https://duckduckgo.com")
                    webView = this
                }
            },
            update = { webView = it }
        )
        Text(if (privateMode) "Private session • local history disabled" else pageTitle, color = Muted, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(4.dp))
    }
}
