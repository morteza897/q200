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
    var address by remember { mutableStateOf("") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var privateMode by remember { mutableStateOf(true) }
    var pageTitle by remember { mutableStateOf("جست‌وجوی خصوصی") }
    var showInfo by remember { mutableStateOf(false) }

    fun go(input: String) {
        val value = input.trim()
        if (value.isEmpty()) return
        val target = when {
            value.startsWith("https://") || value.startsWith("http://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> "https://duckduckgo.com/?q=" + Uri.encode(value)
        }
        address = target
        webView?.loadUrl(target)
    }

    BackHandler(enabled = webView?.canGoBack() == true || showInfo) {
        if (showInfo) showInfo = false else webView?.goBack()
    }

    Column(Modifier.fillMaxSize().background(NightBg).padding(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("NIGHT", color = Color.White, fontSize = 23.sp)
            Spacer(Modifier.width(6.dp))
            Text("BROWSER", color = NightAccent, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text("بدون حساب کاربری", color = Color(0xFFB7C2D5), fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth().background(NightPanel, RoundedCornerShape(18.dp)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("جست‌وجو یا واردکردن آدرس") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NightAccent,
                    unfocusedBorderColor = Color.Transparent
                )
            )
            Spacer(Modifier.width(6.dp))
            Button(onClick = { go(address) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("برو") }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (webView?.canGoBack() == true) webView?.goBack() }) { Text("قبلی") }
            TextButton(onClick = { if (webView?.canGoForward() == true) webView?.goForward() }) { Text("بعدی") }
            TextButton(onClick = { webView?.reload() }) { Text("تازه‌سازی") }
            TextButton(onClick = {
                privateMode = !privateMode
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                webView?.clearCache(true)
                webView?.clearHistory()
                CookieManager.getInstance().setAcceptCookie(!privateMode)
                webView?.let { CookieManager.getInstance().setAcceptThirdPartyCookies(it, false) }
            }) { Text(if (privateMode) "حالت عادی" else "حالت خصوصی") }
            TextButton(onClick = { showInfo = !showInfo }) { Text("راهنما") }
        }
        if (showInfo) {
            Card(colors = CardDefaults.cardColors(containerColor = NightPanel), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text(
                    "این برنامه حساب کاربری یا ایمیل نمی‌خواهد و جست‌وجوها را در تاریخچهٔ محلی برنامه ذخیره نمی‌کند. موتور جست‌وجو و اپراتور اینترنت ممکن است درخواست‌ها و IP را ببینند؛ برای پنهان‌کردن IP باید VPN معتبر را جداگانه فعال کنید.",
                    color = Color.White,
                    modifier = Modifier.padding(12.dp),
                    fontSize = 12.sp
                )
            }
        }
        AndroidView(
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
                    settings.saveFormData = false
                    settings.databaseEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.loadsImagesAutomatically = true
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
                            if (!url.isNullOrBlank()) address = url
                            pageTitle = view?.title ?: "NIGHT BROWSER"
                        }
                    }
                    setDownloadListener(DownloadListener { url, userAgent, _, mimeType, _ ->
                        runCatching {
                            val request = DownloadManager.Request(Uri.parse(url))
                                .setMimeType(mimeType)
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
        Text(if (privateMode) "حالت خصوصی • ذخیره‌نشدن جست‌وجو در برنامه" else pageTitle, color = Color(0xFF9AA8BD), fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(4.dp))
    }
}
