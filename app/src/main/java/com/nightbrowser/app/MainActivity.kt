package com.nightbrowser.app

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebStorage
import android.webkit.ValueCallback
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions

private val NightBg = Color(0xFF090D16)
private val NightPanel = Color(0xFF172131)
private val NightAccent = Color(0xFF91A4FF)
private val NightMuted = Color(0xFF9AA8BD)
private const val HOME_URL = ""
private class BrowserTab(val id: Int, initialUrl: String, initialTitle: String = "تب جدید") {
    var url by mutableStateOf(initialUrl)
    var title by mutableStateOf(initialTitle)
}

class MainActivity : ComponentActivity() {
    private var pendingFileChooser: ValueCallback<Array<Uri>>? = null
    private lateinit var filePickerLauncher: ActivityResultLauncher<Intent>

    override fun onDestroy() {
        pendingFileChooser?.onReceiveValue(null)
        pendingFileChooser = null
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        WebView.setWebContentsDebuggingEnabled(false)
        filePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = pendingFileChooser
            pendingFileChooser = null
            callback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data))
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = NightAccent, background = NightBg, surface = NightPanel)) {
                NightBrowser(this) { callback, params ->
                    pendingFileChooser?.onReceiveValue(null)
                    pendingFileChooser = callback
                    runCatching { filePickerLauncher.launch(params.createIntent()) }
                        .onFailure {
                            pendingFileChooser = null
                            callback.onReceiveValue(null)
                        }
                    true
                }
            }
        }
    }
}

private fun desktopUserAgent(context: Context): String {
    val defaultAgent = android.webkit.WebSettings.getDefaultUserAgent(context)
    return defaultAgent.replace("; wv", "").replace(" Mobile", "").replace("Android", "X11; Linux x86_64")
}

@Composable
private fun NightBrowser(context: Context, openFileChooser: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams) -> Boolean) {
    val storage = remember { BrowserStorage(context) }
    val tabs = remember { mutableStateListOf(BrowserTab(1, HOME_URL)) }
    val webViews = remember { mutableStateMapOf<Int, WebView>() }
    var selectedId by remember { mutableIntStateOf(1) }
    var nextId by remember { mutableIntStateOf(2) }
    var address by remember { mutableStateOf("") }
    var hasNavigated by remember { mutableStateOf(false) }
    var showTabs by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showPrivacyInfo by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var confirmClearData by remember { mutableStateOf(false) }
    var javascriptEnabled by remember { mutableStateOf(storage.javascriptEnabled()) }
    var imagesEnabled by remember { mutableStateOf(storage.imagesEnabled()) }
    var pageProgress by remember { mutableIntStateOf(0) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var searchEngine by remember { mutableStateOf(storage.searchEngine()) }
    var desktopMode by remember { mutableStateOf(storage.desktopMode()) }
    var savedBookmarks by remember { mutableStateOf(storage.bookmarks()) }
    val activeTab = tabs.firstOrNull { it.id == selectedId }
    val currentSelectedId = rememberUpdatedState(selectedId)
    val activeWebView = webViews[selectedId]

    DisposableEffect(Unit) {
        onDispose {
            webViews.values.toList().forEach { view ->
                runCatching {
                    view.stopLoading()
                    view.loadUrl("about:blank")
                    view.clearHistory()
                    view.destroy()
                }
            }
            webViews.clear()
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    fun navigate(input: String) {
        val value = input.trim()
        if (value.isBlank()) return
        val target = when {
            value.startsWith("https://", true) || value.startsWith("http://", true) -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> {
                val query = Uri.encode(value)
                when (searchEngine) {
                    "Google" -> "https://www.google.com/search?q=$query"
                    "Bing" -> "https://www.bing.com/search?q=$query"
                    else -> "$HOME_URL/?q=$query"
                }
            }
        }
        pageError = null
        hasNavigated = true
        address = target
        activeTab?.url = target
        webViews[selectedId]?.loadUrl(target)
    }

    fun addTab() {
        val tab = BrowserTab(nextId++, HOME_URL)
        tabs.add(tab)
        selectedId = tab.id
        address = ""
        pageProgress = 0
        showTabs = false
    }

    fun selectTab(tab: BrowserTab) {
        selectedId = tab.id
        address = tab.url
        pageProgress = 0
        showTabs = false
    }

    fun closeTab(tab: BrowserTab) {
        webViews.remove(tab.id)?.let { view ->
            view.stopLoading()
            view.loadUrl("about:blank")
            view.destroy()
        }
        tabs.remove(tab)
        if (tabs.isEmpty()) addTab()
        else if (selectedId == tab.id) selectTab(tabs.last())
    }

    BackHandler(enabled = activeWebView?.canGoBack() == true || showTabs || showBookmarks || showPrivacyInfo || showSettings || confirmClearData) {
        when {
            showTabs -> showTabs = false
            showBookmarks -> showBookmarks = false
            showPrivacyInfo -> showPrivacyInfo = false
            confirmClearData -> confirmClearData = false
            showSettings -> showSettings = false
            else -> activeWebView?.goBack()
        }
    }

    Column(Modifier.fillMaxSize().background(NightBg).padding(horizontal = 10.dp, vertical = 8.dp)) {
        if (!hasNavigated) Spacer(Modifier.weight(1f))
        if (false) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigate(address) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = NightAccent, unfocusedBorderColor = Color.Transparent
                )
            )
            Spacer(Modifier.width(6.dp))
            Button(onClick = { navigate(address) }) { Text("برو") }
        }
        if (hasNavigated && pageProgress in 1..99) {
            LinearProgressIndicator(progress = { pageProgress / 100f }, modifier = Modifier.fillMaxWidth(), color = NightAccent)
        }
        if (hasNavigated) pageError?.let { message ->
            Card(colors = CardDefaults.cardColors(containerColor = NightPanel), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { pageError = null; activeWebView?.reload() }) { Text("تلاش دوباره") }
                }
            }
        }
        if (false) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (activeWebView?.canGoBack() == true) activeWebView.goBack() }) { Text("‹") }
            TextButton(onClick = { if (activeWebView?.canGoForward() == true) activeWebView.goForward() }) { Text("›") }
            TextButton(onClick = { activeWebView?.reload() }) { Text("↻") }
            TextButton(onClick = { activeTab?.url?.let { storage.addBookmark(it); savedBookmarks = storage.bookmarks() }; showBookmarks = true }) { Text("☆") }
            TextButton(onClick = { showTabs = true }) { Text("تب‌ها " + tabs.size) }
            TextButton(onClick = {
                val url = activeTab?.url.orEmpty()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url), "اشتراک‌گذاری لینک")) }
                }
            }) { Text("اشتراک") }
            TextButton(onClick = { showPrivacyInfo = true }) { Text("حریم خصوصی") }
            TextButton(onClick = { showSettings = true }) { Text("تنظیمات") }
        }
        if (hasNavigated && showTabs) {
            Card(colors = CardDefaults.cardColors(containerColor = NightPanel), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("تب‌های باز", color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { addTab() }) { Text("+ تب جدید") }
                        TextButton(onClick = { showTabs = false }) { Text("بستن") }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(tabs, key = { it.id }) { tab ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { selectTab(tab) }, modifier = Modifier.weight(1f)) {
                                    Text(tab.title.ifBlank { tab.url }, color = if (tab.id == selectedId) NightAccent else Color.White, maxLines = 1)
                                }
                                TextButton(onClick = { closeTab(tab) }) { Text("×") }
                            }
                        }
                    }
                }
            }
        }
        if (hasNavigated && showBookmarks) {
            Card(colors = CardDefaults.cardColors(containerColor = NightPanel), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("نشانک‌ها", color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showBookmarks = false }) { Text("بستن") }
                    }
                    val saved = savedBookmarks
                    if (saved.isEmpty()) Text("هنوز نشانی ذخیره نشده است.", color = NightMuted, fontSize = 12.sp)
                    LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                        items(saved) { url ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { navigate(url); showBookmarks = false }, modifier = Modifier.weight(1f)) {
                                    Text(url, color = Color.White, maxLines = 1)
                                }
                                TextButton(onClick = { storage.removeBookmark(url); savedBookmarks = storage.bookmarks() }) { Text("حذف") }
                            }
                        }
                    }
                }
            }
        }
        if (hasNavigated && showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                containerColor = NightPanel,
                title = { Text("تنظیمات مرورگر", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("فعال بودن JavaScript", color = Color.White, modifier = Modifier.weight(1f))
                            Switch(checked = javascriptEnabled, onCheckedChange = { enabled ->
                                javascriptEnabled = enabled
                                storage.setJavascriptEnabled(enabled)
                                webViews.values.forEach { view -> view.settings.javaScriptEnabled = enabled; view.reload() }
                            })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("بارگذاری تصاویر", color = Color.White, modifier = Modifier.weight(1f))
                            Switch(checked = imagesEnabled, onCheckedChange = { enabled ->
                                imagesEnabled = enabled
                                storage.setImagesEnabled(enabled)
                                webViews.values.forEach { view -> view.settings.loadsImagesAutomatically = enabled; view.reload() }
                            })
                        }
                        Text("موتور نمایش: Android System WebView", color = NightMuted, fontSize = 12.sp)
                        Text("موتور جست‌وجو", color = Color.White)
                        listOf("DuckDuckGo", "Google", "Bing").forEach { engine ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = searchEngine == engine, onClick = { searchEngine = engine; storage.setSearchEngine(engine) })
                                Text(engine, color = Color.White, fontSize = 13.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("نمایش دسکتاپ", color = Color.White, modifier = Modifier.weight(1f))
                            Switch(checked = desktopMode, onCheckedChange = { enabled ->
                                desktopMode = enabled
                                storage.setDesktopMode(enabled)
                                webViews.values.forEach { view ->
                                    view.settings.userAgentString = if (enabled) desktopUserAgent(context) else android.webkit.WebSettings.getDefaultUserAgent(context)
                                    view.settings.useWideViewPort = enabled
                                    view.settings.loadWithOverviewMode = enabled
                                    view.reload()
                                }
                            })
                        }
                        TextButton(onClick = { runCatching { context.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) } }) { Text("مدیریت دانلودها") }
                        TextButton(onClick = { confirmClearData = true }) { Text("پاک‌کردن داده‌های مرور") }
                    }
                },
                confirmButton = { TextButton(onClick = { showSettings = false }) { Text("بستن") } }
            )
        }
        if (hasNavigated && confirmClearData) {
            AlertDialog(
                onDismissRequest = { confirmClearData = false },
                containerColor = NightPanel,
                title = { Text("پاک‌کردن داده‌ها؟", color = Color.White) },
                text = { Text("کش، تاریخچه داخلی WebView، کوکی‌ها و داده‌های ذخیره‌شده سایت‌ها پاک می‌شوند. نشانک‌ها باقی می‌مانند.", color = Color.White) },
                dismissButton = { TextButton(onClick = { confirmClearData = false }) { Text("لغو") } },
                confirmButton = {
                    TextButton(onClick = {
                        webViews.values.forEach { it.clearCache(true); it.clearHistory(); it.clearFormData() }
                        WebStorage.getInstance().deleteAllData()
                        storage.clearHistory()
                        CookieManager.getInstance().removeAllCookies { CookieManager.getInstance().flush(); activeWebView?.reload() }
                        confirmClearData = false
                    }) { Text("پاک کن") }
                }
            )
        }

        if (hasNavigated && showPrivacyInfo) {
            AlertDialog(
                onDismissRequest = { showPrivacyInfo = false }, containerColor = NightPanel,
                title = { Text("حریم خصوصی NIGHT", color = Color.White) },
                text = { Text("برنامه حساب یا ایمیل نمی‌خواهد و تاریخچه جست‌وجو را ذخیره نمی‌کند. کوکی‌ها، ذخیره‌سازی سایت و کش دیسک غیرفعال‌اند. وب‌سایت و ارائه‌دهنده اینترنت هنوز ممکن است IP و درخواست‌ها را ببینند؛ این مرورگر IP را مخفی نمی‌کند.", color = Color.White) },
                confirmButton = { TextButton(onClick = { showPrivacyInfo = false }) { Text("متوجه شدم") } }
            )
        }

        if (hasNavigated) key(selectedId) {
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp),
                factory = { ctx ->
                    webViews[selectedId] ?: WebView(ctx).apply {
                        settings.javaScriptEnabled = javascriptEnabled
                        settings.domStorageEnabled = false
                        settings.databaseEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = true
                        settings.loadsImagesAutomatically = imagesEnabled
                        settings.userAgentString = if (desktopMode) desktopUserAgent(ctx) else android.webkit.WebSettings.getDefaultUserAgent(ctx)
                        settings.useWideViewPort = desktopMode
                        settings.loadWithOverviewMode = desktopMode
                        settings.cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
                        settings.saveFormData = false
                        settings.setSupportMultipleWindows(false)
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.setGeolocationEnabled(false)
                        settings.allowFileAccessFromFileURLs = false
                        settings.allowUniversalAccessFromFileURLs = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) settings.safeBrowsingEnabled = true
                        CookieManager.getInstance().setAcceptCookie(false)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                        val tabId = selectedId
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                if (currentSelectedId.value == tabId) pageProgress = newProgress
                            }
                            override fun onShowFileChooser(webView: WebView?, filePathCallback: ValueCallback<Array<Uri>>, fileChooserParams: FileChooserParams): Boolean = openFileChooser(filePathCallback, fileChooserParams)

                            override fun onPermissionRequest(request: PermissionRequest) {
                                request.deny()
                            }

                            override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: android.os.Message?): Boolean = false

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                tabs.firstOrNull { it.id == tabId }?.title = title ?: "تب جدید"
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                if (currentSelectedId.value == tabId) pageError = null
                            }

                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true && currentSelectedId.value == tabId) {
                                    pageError = "بارگذاری صفحه انجام نشد. اتصال اینترنت یا نشانی را بررسی کن."
                                }
                            }

                            override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, errorResponse: android.webkit.WebResourceResponse?) {
                                super.onReceivedHttpError(view, request, errorResponse)
                                if (request?.isForMainFrame == true && currentSelectedId.value == tabId && (errorResponse?.statusCode ?: 200) >= 400) {
                                    pageError = "سرور پاسخ خطا داد (" + errorResponse?.statusCode + ")."
                                }
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val scheme = request?.url?.scheme?.lowercase()
                                if (scheme == "http" || scheme == "https") return false
                                if (scheme == "mailto" || scheme == "tel") {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, request?.url)) }
                                }
                                return true
                            }
                            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: android.net.http.SslError?) {
                                handler?.cancel()
                            }

                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?) =
                                if (request?.url?.toString()?.let { PrivacyBlocker.shouldBlock(it) } == true)
                                    android.webkit.WebResourceResponse("text/plain", "utf-8", null)
                                else super.shouldInterceptRequest(view, request)
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val tab = tabs.firstOrNull { it.id == tabId }
                                if (!url.isNullOrBlank() && tab != null) {
                                    tab.url = url
                                    if (currentSelectedId.value == tabId) address = url
                                }
                            }
                        }
                        setDownloadListener(DownloadListener { url, userAgent, _, mimeType, contentLength ->
                            runCatching {
                                val parsed = Uri.parse(url)
                                val rawName = URLUtil.guessFileName(url, null, mimeType)
                                val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120).ifBlank { "download" }
                                val request = DownloadManager.Request(parsed)
                                    .setMimeType(mimeType)
                                    .addRequestHeader("User-Agent", userAgent)
                                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                    .setTitle(safeName)
                                    .setDescription("NIGHT BROWSER")
                                    .setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_DOWNLOADS, safeName)
                                (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                            }
                        })
                        clearCache(true)
                        clearHistory()
                        loadUrl(tabs.firstOrNull { it.id == selectedId }?.url?.takeIf { it.isNotBlank() } ?: "about:blank")
                        webViews[selectedId] = this
                    }
                },
                update = { webViews[selectedId] = it }
            )
        }
        if (!hasNavigated) Spacer(Modifier.weight(1f))
    }
}
