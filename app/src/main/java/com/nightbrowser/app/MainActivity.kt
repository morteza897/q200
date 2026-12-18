package com.nightbrowser.app

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val NightBg = Color(0xFF090D16)
private val NightPanel = Color(0xFF172131)
private val NightAccent = Color(0xFF91A4FF)
private val NightMuted = Color(0xFF9AA8BD)
private data class BrowserTab(val id: Int, var url: String, var title: String = "تب جدید")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WebView.setWebContentsDebuggingEnabled(false)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = NightAccent, background = NightBg, surface = NightPanel)) {
                NightBrowser(this)
            }
        }
    }
}

@Composable
private fun NightBrowser(context: Context) {
    val storage = remember { BrowserStorage(context) }
    val tabs = remember { mutableStateListOf(BrowserTab(1, "https://duckduckgo.com")) }
    var selectedId by remember { mutableIntStateOf(1) }
    var nextId by remember { mutableIntStateOf(2) }
    var address by remember { mutableStateOf("") }
    var pageTitle by remember { mutableStateOf("NIGHT BROWSER") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var showTabs by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showPrivacyInfo by remember { mutableStateOf(false) }
    val activeTab = tabs.firstOrNull { it.id == selectedId }
    val currentSelectedId = rememberUpdatedState(selectedId)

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

    fun addTab() {
        val tab = BrowserTab(nextId++, "https://duckduckgo.com")
        tabs.add(tab)
        selectedId = tab.id
        address = tab.url
        webView?.loadUrl(tab.url)
    }

    fun selectTab(tab: BrowserTab) {
        selectedId = tab.id
        address = tab.url
        webView?.loadUrl(tab.url)
    }

    BackHandler(enabled = webView?.canGoBack() == true || showTabs || showBookmarks || showPrivacyInfo) {
        when {
            showTabs -> showTabs = false
            showBookmarks -> showBookmarks = false
            showPrivacyInfo -> showPrivacyInfo = false
            else -> webView?.goBack()
        }
    }

    Column(Modifier.fillMaxSize().background(NightBg).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("NIGHT", color = Color.White, fontSize = 23.sp)
            Spacer(Modifier.width(6.dp))
            Text("BROWSER", color = NightAccent, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text("بدون حساب • خصوصی", color = NightMuted, fontSize = 10.sp)
        }
        Row(Modifier.fillMaxWidth().background(NightPanel, RoundedCornerShape(18.dp)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = address, onValueChange = { address = it }, modifier = Modifier.weight(1f), singleLine = true,
                placeholder = { Text("جست‌وجو یا آدرس سایت") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = NightAccent, unfocusedBorderColor = Color.Transparent
                )
            )
            Spacer(Modifier.width(6.dp))
            Button(onClick = { navigate(address) }) { Text("برو") }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (webView?.canGoBack() == true) webView?.goBack() }) { Text("‹") }
            TextButton(onClick = { if (webView?.canGoForward() == true) webView?.goForward() }) { Text("›") }
            TextButton(onClick = { webView?.reload() }) { Text("↻") }
            TextButton(onClick = { activeTab?.url?.let { storage.addBookmark(it) }; showBookmarks = true }) { Text("☆") }
            TextButton(onClick = { showTabs = true }) { Text("تب‌ها " + tabs.size) }
            TextButton(onClick = { showPrivacyInfo = true }) { Text("حریم خصوصی") }
        }
        if (showTabs) {
            Card(colors = CardDefaults.cardColors(containerColor = NightPanel), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("تب‌های باز", color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { addTab(); showTabs = false }) { Text("+ تب جدید") }
                        TextButton(onClick = { showTabs = false }) { Text("بستن") }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(tabs, key = { it.id }) { tab ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { selectTab(tab); showTabs = false }, modifier = Modifier.weight(1f)) {
                                    Text(tab.title.ifBlank { tab.url }, color = if (tab.id == selectedId) NightAccent else Color.White, maxLines = 1)
                                }
                                TextButton(onClick = {
                                    tabs.remove(tab)
                                    if (tabs.isEmpty()) addTab()
                                    else if (selectedId == tab.id) selectTab(tabs.first())
                                }) { Text("×") }
                            }
                        }
                    }
                }
            }
        }
        if (showBookmarks) {
            Card(colors = CardDefaults.cardColors(containerColor = NightPanel), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("نشانک‌ها", color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showBookmarks = false }) { Text("بستن") }
                    }
                    val saved = storage.bookmarks()
                    if (saved.isEmpty()) Text("هنوز نشانی ذخیره نشده است.", color = NightMuted, fontSize = 12.sp)
                    LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                        items(saved) { url ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { navigate(url); showBookmarks = false }, modifier = Modifier.weight(1f)) {
                                    Text(url, color = Color.White, maxLines = 1)
                                }
                                TextButton(onClick = { storage.removeBookmark(url) }) { Text("حذف") }
                            }
                        }
                    }
                }
            }
        }
        if (showPrivacyInfo) {
            AlertDialog(
                onDismissRequest = { showPrivacyInfo = false }, containerColor = NightPanel,
                title = { Text("حریم خصوصی NIGHT", color = Color.White) },
                text = { Text("برنامه حساب یا ایمیل نمی‌خواهد و تاریخچه جست‌وجو را ذخیره نمی‌کند. کوکی‌ها، ذخیره‌سازی سایت و کش دیسک غیرفعال‌اند. وب‌سایت و ارائه‌دهنده اینترنت هنوز ممکن است IP و درخواست‌ها را ببینند؛ این مرورگر IP را مخفی نمی‌کند.", color = Color.White) },
                confirmButton = { TextButton(onClick = { showPrivacyInfo = false }) { Text("متوجه شدم") } }
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.databaseEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.loadsImagesAutomatically = true
                    settings.cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
                    settings.saveFormData = false
                    settings.setSupportMultipleWindows(false)
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    CookieManager.getInstance().setAcceptCookie(false)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?) =
                            if (request?.url?.toString()?.let { PrivacyBlocker.shouldBlock(it) } == true)
                                android.webkit.WebResourceResponse("text/plain", "utf-8", null)
                            else super.shouldInterceptRequest(view, request)

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (!url.isNullOrBlank()) {
                                address = url
                                tabs.firstOrNull { it.id == currentSelectedId.value }?.url = url
                            }
                            pageTitle = view?.title ?: "NIGHT BROWSER"
                            tabs.firstOrNull { it.id == currentSelectedId.value }?.title = pageTitle
                        }
                    }
                    setDownloadListener(DownloadListener { url, userAgent, _, mimeType, _ ->
                        runCatching {
                            val request = DownloadManager.Request(Uri.parse(url)).setMimeType(mimeType)
                                .addRequestHeader("User-Agent", userAgent)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "night-" + System.currentTimeMillis())
                            (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                        }
                    })
                    clearCache(true)
                    clearHistory()
                    loadUrl("https://duckduckgo.com")
                    webView = this
                }
            },
            update = { webView = it }
        )
        Text("حالت خصوصی • تاریخچه ذخیره نمی‌شود", color = NightMuted, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(4.dp))
    }
}
