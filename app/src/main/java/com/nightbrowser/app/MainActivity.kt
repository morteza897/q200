package com.nightbrowser.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import android.webkit.WebView
import android.webkit.WebViewClient

private val NightBackground = Color(0xFF090D16)
private val NightPanel = Color(0xFF151D2B)
private val NightAccent = Color(0xFF8B9DFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { BrowserHome() } }
    }
}

@Composable
private fun BrowserHome() {
    var address by remember { mutableStateOf("https://www.google.com") }
    var currentUrl by remember { mutableStateOf(address) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    Column(Modifier.fillMaxSize().background(NightBackground).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            Text("NIGHT", color = Color.White, fontSize = 22.sp)
            Spacer(Modifier.width(6.dp))
            Text("BROWSER", color = NightAccent, fontSize = 12.sp)
        }
        Row(Modifier.fillMaxWidth().background(NightPanel, RoundedCornerShape(18.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = address, onValueChange = { address = it }, modifier = Modifier.weight(1f), singleLine = true, placeholder = { Text("Search or enter address") })
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val target = if (address.startsWith("http://") || address.startsWith("https://")) address else "https://www.google.com/search?q=" + address.trim().replace(" ", "+")
                currentUrl = target
                webView?.loadUrl(target)
            }) { Text("Go") }
        }
        Spacer(Modifier.height(10.dp))
        AndroidView(modifier = Modifier.fillMaxSize().background(Color.White, RoundedCornerShape(16.dp)), factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                loadUrl(currentUrl)
                webView = this
            }
        }, update = { webView = it })
    }
}
