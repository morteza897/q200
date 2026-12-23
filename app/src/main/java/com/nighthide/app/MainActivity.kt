package com.nighthide.app

import android.Manifest
import android.graphics.Paint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.VideoView
import androidx.compose.ui.graphics.toArgb
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Bundle
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Night = Color(0xFF080910)
private val Panel = Color(0xFF151321)
private val Purple = Color(0xFFB77AFF)
private val Muted = Color(0xFF9993A8)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NightHideApp(this) }
    }
}

@Composable
private fun NightHideApp(activity: FragmentActivity) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var bearing by remember { mutableFloatStateOf(0f) }
    val currentBearing by rememberUpdatedState(bearing)
    var screen by remember { mutableStateOf(if (SecurityStore.hasPassword(context)) "compass" else "setup") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(VaultStore.list(context)) }
    var pendingExport by remember { mutableStateOf<VaultEntry?>(null) }
    var pendingRestore by remember { mutableStateOf<VaultEntry?>(null) }
    var restoring by remember { mutableStateOf(false) }
    var previewEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var videoEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var galleryCategory by remember { mutableStateOf("photos") }
    var captureEnabled by remember { mutableStateOf(SecurityStore.captureEnabled(context) && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var transferEnabled by remember { mutableStateOf(SecurityStore.transferEnabled(context)) }
    var documentPickerOpen by remember { mutableStateOf(false) }
    var importBytes by remember { mutableLongStateOf(0L) }
    var importPhase by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    val importScope = rememberCoroutineScope()
    var cameraCapture by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingCapture by remember { mutableStateOf(false) }
    val currentScreen by rememberUpdatedState(screen)
    val pendingCaptureNow by rememberUpdatedState(pendingCapture)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && currentScreen == "vault" && !documentPickerOpen) {
                screen = "compass"
                password = ""
                message = ""
            }
            if (event == Lifecycle.Event.ON_RESUME) {
                captureEnabled = SecurityStore.captureEnabled(context) &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val fallbackSensor = if (rotationSensor == null) manager.getDefaultSensor(Sensor.TYPE_ORIENTATION) else null
        val listener = object : SensorEventListener {
            private val matrix = FloatArray(9)
            private val orientation = FloatArray(3)
            override fun onSensorChanged(event: SensorEvent) {
                val azimuth = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                    SensorManager.getOrientation(matrix, orientation)
                    orientation[0]
                } else event.values[0] * (Math.PI.toFloat() / 180f)
                bearing = (Math.toDegrees(azimuth.toDouble()).toFloat() + 360f) % 360f
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        (rotationSensor ?: fallbackSensor)?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { manager.unregisterListener(listener) }
    }

    val restorePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val entry = pendingRestore
        pendingRestore = null
        if (granted && entry != null) {
            restoring = true
            message = "در حال بازگردانی فایل؛ لطفاً صبر کنید..."
            importScope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { VaultStore.restoreToDevice(context, entry) } }
                result.onSuccess {
                    entries = withContext(Dispatchers.IO) { VaultStore.list(context) }
                    message = when {
                        entry.mime.startsWith("image/") -> "عکس به تصاویر گالری گوشی بازگردانی شد."
                        entry.mime.startsWith("video/") -> "ویدئو به بخش فیلم‌های گوشی بازگردانی شد."
                        else -> "فایل به پوشه NIGHT HIDE در بخش دانلودها/فایل‌های گوشی بازگردانی شد."
                    }
                }.onFailure { error -> message = "بازگردانی ناموفق بود؛ نسخه داخل گاوصندوق حفظ شد. ${error.message ?: ""}" }
                restoring = false
            }
        } else if (entry != null) {
            message = "برای بازگردانی در این نسخه اندروید، مجوز ذخیره‌سازی لازم است."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        captureEnabled = granted
        SecurityStore.setCaptureEnabled(context, granted)
        // Keep camera permission changes silent on the login screen.
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        documentPickerOpen = false
        if (uri != null) {
            importing = true
            importBytes = 0L
            importPhase = "در حال رمزگذاری فایل..."
            message = "انتقال شروع شد؛ فایل به‌صورت تکه‌ای رمزگذاری می‌شود..."
            importScope.launch {
                try {
                    val updatedEntries = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(uri,
                                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                        }
                        val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
                        }
                        val name = displayName?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/')?.substringAfter(':')?.takeIf { it.isNotBlank() } ?: "private-file"
                        val extension = name.substringAfterLast('.', "").lowercase()
                        val detectedMime = context.contentResolver.getType(uri)?.takeUnless { it == "*/*" || it == "application/octet-stream" }
                        val mime = detectedMime ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "application/octet-stream"
                        val input = context.contentResolver.openInputStream(uri) ?: error("خواندن فایل انتخاب‌شده ممکن نشد.")
                        val result = input.use { stream ->
                            VaultStore.addFromStream(context, name, mime, stream, uri.toString()) { copied -> importBytes = copied }
                        }
                        val savedEntry = result.first
                        try {
                            // CipherOutputStream has closed successfully: AES-GCM finalization and tag write completed.
                            // Avoid a second full decrypt pass so large videos transfer much faster.
                            importPhase = "رمزگذاری کامل شد؛ در حال حذف نسخه اصلی..."
                            val removedByDocuments = runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }.getOrDefault(false)
                            val removed = removedByDocuments || runCatching { context.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
                            check(removed) { "حذف نسخه اصلی توسط برنامه مدیریت فایل مجاز نشد." }
                        } catch (error: Throwable) {
                            VaultStore.delete(context, savedEntry)
                            throw error
                        }
                        VaultStore.list(context)
                    }
                    entries = updatedEntries
                    message = "انتقال کامل شد؛ فایل رمزگذاری شد و نسخه اصلی حذف شد."
                } catch (error: Throwable) {
                    message = "انتقال انجام نشد: " + (error.message ?: "خطای نامشخص")
                } finally {
                    importing = false
                    importPhase = ""
                }
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
        val entry = pendingExport
        if (uri != null && entry != null) runCatching {
            val bytes = VaultStore.read(context, entry)
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Cannot write destination")
            message = "فایل بازیابی شد."
        }.onFailure { message = "بازیابی ناموفق بود: ${it.message}" }
        pendingExport = null
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Purple, secondary = Purple, onBackground = Color.White, onSurface = Color.White)) {
        Surface(Modifier.fillMaxSize(), color = Night) {
            when (screen) {
                "setup" -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Brand()
                    Spacer(Modifier.height(20.dp))
                    Text("ساخت رمز گاوصندوق", color = Color.White, fontSize = 20.sp)
                    Spacer(Modifier.height(18.dp))
                    SecretField(password, { password = it }, "رمز جدید")
                    Spacer(Modifier.height(10.dp))
                    SecretField(confirm, { confirm = it }, "تکرار رمز")
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        if (password.length < 4) message = "رمز باید حداقل ۴ نویسه باشد."
                        else if (password != confirm) message = "رمزها یکسان نیستند."
                        else { SecurityStore.setPassword(context, password); password = ""; confirm = ""; screen = "compass"; message = "" }
                    }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("ساخت گاوصندوق") }
                    Text(message, color = Purple)
                }
                "compass" -> Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(30.dp))
                    Brand()
                    Spacer(Modifier.height(22.dp))
                    Text("COMPASS", color = Muted, letterSpacing = 5.sp, fontSize = 12.sp)
                    Spacer(Modifier.height(18.dp))
                    CompassFace(bearing, Modifier.size(300.dp).pointerInput(Unit) {
                        var drag = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, amount -> drag += amount; change.consume() },
                            onDragEnd = {
                                val north = currentBearing <= 12f || currentBearing >= 348f
                                if (north && drag > 115f) { screen = "pin"; password = ""; message = "" }
                                drag = 0f
                            },
                            onDragCancel = { drag = 0f }
                        )
                    })
                    Spacer(Modifier.height(20.dp))
                    Text("${bearing.toInt()}°", color = Color.White, fontSize = 25.sp)
                    Text("N   E   S   W", color = Muted, letterSpacing = 7.sp, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Text("MAGNETIC COMPASS", color = Muted, fontSize = 10.sp, letterSpacing = 3.sp)
                    Spacer(Modifier.height(20.dp))
                }
                "pin" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconTextLock()
                    Text("ورود خصوصی", color = Purple, fontSize = 22.sp)
                    Spacer(Modifier.height(18.dp))
                    SecretField(password, { password = it }, "رمز عبور")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        // Never let storage, crypto, or camera errors terminate the Activity.
                        runCatching {
                            if (SecurityStore.isLocked(context)) {
                                message = "گاوصندوق قفل است؛ با بیومتریک یا قفل دستگاه باز کنید."
                            } else if (SecurityStore.verify(context, password)) {
                                val savedEntries = VaultStore.list(context)
                                SecurityStore.clearLock(context)
                                password = ""
                                entries = savedEntries
                                message = ""
                                screen = "vault"
                            } else {
                                val count = SecurityStore.recordFailure(context)
                                message = if (count >= 3) "سه تلاش ناموفق؛ گاوصندوق قفل شد." else "رمز اشتباه؛ تلاش $count از ۳"
                                if (captureEnabled && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                    val capture = cameraCapture
                                    if (capture != null) {
                                        runCatching { capture() }
                                        // Capture errors stay silent on the login screen.
                                    } else {
                                        pendingCapture = true
                                        // Capture will start silently when the camera is ready.
                                    }
                                }
                                password = ""
                            }
                        }.onFailure { error ->
                            message = "خطا هنگام بررسی رمز یا بازکردن گاوصندوق: ${error.message ?: "خطای ناشناخته"}"
                            password = ""
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("باز کردن") }
                    Text(message, color = Purple)
                    Spacer(Modifier.height(12.dp))
                    if (!captureEnabled) {
                        OutlinedButton(onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("فعال‌سازی اختیاری عکس پس از رمز اشتباه")
                        }
                        Text("با فعال‌سازی، هنگام خطای رمز و در زمان بازبودن برنامه، دوربین جلو عکس می‌گیرد.", color = Muted, fontSize = 10.sp)
                    } else {
                        AttemptCameraCapture(
                            onCaptureReady = {
                                cameraCapture = it
                                if (pendingCaptureNow && it != null) {
                                    pendingCapture = false
                                    it()
                                }
                            },
                            onCaptureSaved = { },
                            onCaptureError = { }
                        )
                    }
                    val recentAttempts = SecurityStore.log(context).take(5)
                    if (recentAttempts.isNotEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Text("گزارش آخرین تلاش‌ها", color = Muted, fontSize = 12.sp)
                        recentAttempts.forEach { (attempt, timestamp) ->
                            Text(
                                "تلاش $attempt  •  ${DateFormat.getDateTimeInstance().format(Date(timestamp))}",
                                color = Muted,
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (SecurityStore.isLocked(context)) {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = {
                            val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(context), object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                    SecurityStore.clearLock(context); screen = "vault"; message = ""
                                }
                            })
                            val promptBuilder = BiometricPrompt.PromptInfo.Builder()
                                .setTitle("باز کردن NIGHT HIDE")
                                .setSubtitle("احراز هویت مالک دستگاه")
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                promptBuilder.setAllowedAuthenticators(
                                    androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                        androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                promptBuilder.setDeviceCredentialAllowed(true)
                            }
                            prompt.authenticate(promptBuilder.build())
                        }) { Text("بازکردن با بیومتریک / قفل دستگاه") }
                    }
                }
                "vault" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Brand()
                        TextButton(onClick = { screen = "compass" }) { Text("خروج", color = Purple) }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("گاوصندوق خصوصی", color = Color.White, fontSize = 22.sp)
                    Text("فایل‌ها به‌صورت رمزگذاری‌شده نگهداری می‌شوند.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        if (transferEnabled) { documentPickerOpen = true; importLauncher.launch(arrayOf("*/*")) }
                        else message = "ابتدا مجوز انتقال فایل را از بخش مجوزها فعال کنید."
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("＋  انتقال فایل به گاوصندوق") }
                    Text(message, color = Purple, fontSize = 11.sp)
                    if (importing) {
                        Text(importPhase + "  " + "%.1f".format(importBytes / (1024.0 * 1024.0)) + " مگابایت", color = Muted, fontSize = 11.sp)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Purple, trackColor = Panel)
                    }
                    Spacer(Modifier.height(14.dp))
                    val securityCount = entries.count { it.name.startsWith("Security-") }
                    val photoCount = entries.count { !it.name.startsWith("Security-") && it.mime.startsWith("image/") }
                    val videoCount = entries.count { !it.name.startsWith("Security-") && it.mime.startsWith("video/") }
                    val otherCount = entries.count { !it.name.startsWith("Security-") && !it.mime.startsWith("image/") && !it.mime.startsWith("video/") }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        VaultCategoryButton("عکس‌های تلاش ناموفق", securityCount) { galleryCategory = "security"; screen = "gallery" }
                        VaultCategoryButton("عکس‌های مخفی‌شده", photoCount) { galleryCategory = "photos"; screen = "gallery" }
                        VaultCategoryButton("فیلم‌های مخفی‌شده", videoCount) { galleryCategory = "videos"; screen = "gallery" }
                        VaultCategoryButton("فایل‌های دیگر", otherCount) { galleryCategory = "other"; screen = "gallery" }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("مجوزها", color = Purple, fontSize = 16.sp)
                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("عکس‌برداری هنگام رمز اشتباه", color = Color.White, fontSize = 13.sp)
                            Text("با اجازه دوربین؛ قابل خاموش‌کردن در هر زمان", color = Muted, fontSize = 10.sp)
                        }
                        Switch(checked = captureEnabled, onCheckedChange = { enabled ->
                            if (enabled) cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            else {
                                captureEnabled = false
                                SecurityStore.setCaptureEnabled(context, false)
                            }
                        })
                    }
                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("انتقال فایل به گاوصندوق", color = Color.White, fontSize = 13.sp)
                            Text("دسترسی فقط برای فایل انتخاب‌شده؛ حذف منبع با تأیید ارائه‌دهنده فایل", color = Muted, fontSize = 10.sp)
                        }
                        Switch(checked = transferEnabled, onCheckedChange = { enabled ->
                            transferEnabled = enabled
                            SecurityStore.setTransferEnabled(context, enabled)
                        })
                    }
                    Spacer(Modifier.height(18.dp))
                    val documentEntries = entries.filter {
                        !it.name.startsWith("Security-") && !it.mime.startsWith("image/") && !it.mime.startsWith("video/")
                    }.sortedByDescending { it.addedAt }
                    Text("اسناد و فایل‌های داخل گاوصندوق", color = Purple, fontSize = 16.sp)
                    Text("برای بازکردن هر فایل، روی نام آن بزنید. برای بازگردانی، بخش «فایل‌های دیگر» را باز کنید.",
                        color = Muted, fontSize = 11.sp)
                    if (documentEntries.isEmpty()) {
                        Text("هنوز سند یا فایل دیگری منتقل نشده است.", color = Muted, fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                    } else {
                        documentEntries.forEach { entry ->
                            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    when {
                                        entry.name.endsWith(".pdf", true) || entry.mime == "application/pdf" -> "PDF"
                                        else -> "▤"
                                    },
                                    color = Purple, fontSize = 16.sp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entry.name, color = Color.White, fontSize = 12.sp, maxLines = 2)
                                    Text(entry.mime, color = Muted, fontSize = 9.sp, maxLines = 1)
                                }
                                TextButton(onClick = { previewEntry = entry }) { Text("بازکردن", color = Purple) }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                "gallery" -> {
                    val filtered = when (galleryCategory) {
                        "security" -> entries.filter { it.name.startsWith("Security-") }
                        "photos" -> entries.filter { !it.name.startsWith("Security-") && it.mime.startsWith("image/") }
                        "videos" -> entries.filter { !it.name.startsWith("Security-") && it.mime.startsWith("video/") }
                        else -> entries.filter { !it.name.startsWith("Security-") && !it.mime.startsWith("image/") && !it.mime.startsWith("video/") }
                    }
                    VaultGalleryScreen(
                        entries = filtered,
                        title = when (galleryCategory) {
                            "security" -> "عکس‌های تلاش ناموفق"
                            "photos" -> "عکس‌های مخفی‌شده"
                            "videos" -> "فیلم‌های مخفی‌شده"
                            else -> "فایل‌های دیگر"
                        },
                        onBack = { screen = "vault" },
                        onOpen = { entry -> if (entry.mime.startsWith("video/")) videoEntry = entry else previewEntry = entry },
                        onExport = { entry ->
                            if (restoring) {
                                message = "یک بازگردانی دیگر در حال انجام است؛ لطفاً صبر کنید."
                            } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                                pendingRestore = entry
                                restorePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            } else {
                                restoring = true
                                message = "در حال بازگردانی فایل؛ لطفاً صبر کنید..."
                                importScope.launch {
                                    val result = withContext(Dispatchers.IO) { runCatching { VaultStore.restoreToDevice(context, entry) } }
                                    result.onSuccess {
                                        entries = withContext(Dispatchers.IO) { VaultStore.list(context) }
                                        message = when {
                                            entry.mime.startsWith("image/") -> "عکس به تصاویر گالری گوشی بازگردانی شد."
                                            entry.mime.startsWith("video/") -> "ویدئو به بخش فیلم‌های گوشی بازگردانی شد."
                                            else -> "فایل به پوشه NIGHT HIDE در بخش دانلودها/فایل‌های گوشی بازگردانی شد."
                                        }
                                    }.onFailure { error ->
                                        message = "بازگردانی ناموفق بود؛ نسخه داخل گاوصندوق حفظ شد. " + (error.message ?: "")
                                    }
                                    restoring = false
                                }
                            }
                        }
                    )
                }
            }
            previewEntry?.let { entry ->
                VaultPreviewDialog(entry = entry, onDismiss = { previewEntry = null })
            }
            videoEntry?.let { entry ->
                VaultVideoDialog(entry = entry, onDismiss = { videoEntry = null })
            }
        }
    }
}

@Composable
private fun VaultCategoryButton(title: String, count: Int, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(92.dp), shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.Center) {
            Text(title, color = Color.White, fontSize = 18.sp)
            Text("$count مورد", color = Purple, fontSize = 12.sp)
        }
    }
}

@Composable
private fun VaultGalleryScreen(entries: List<VaultEntry>, title: String, onBack: () -> Unit,
    onOpen: (VaultEntry) -> Unit, onExport: (VaultEntry) -> Unit) {
    Column(Modifier.fillMaxSize().padding(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("بازگشت", color = Purple) }
            Text(title, color = Color.White, fontSize = 18.sp)
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("هنوز فایلی در این بخش نیست.", color = Muted) }
        } else {
            LazyVerticalGrid(columns = GridCells.Adaptive(112.dp), modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                gridItems(entries, key = { it.storedName }) { entry ->
                    VaultGalleryTile(entry, onOpen = { onOpen(entry) }, onExport = { onExport(entry) })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultGalleryTile(entry: VaultEntry, onOpen: () -> Unit, onExport: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(entry.storedName) { mutableStateOf<Bitmap?>(null) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(entry.storedName) {
        if (entry.mime.startsWith("image/")) bitmap = runCatching {
            val bytes = VaultStore.read(context, entry)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
    Box {
        Column(Modifier.fillMaxWidth().height(142.dp).background(Panel, RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onOpen, onLongClick = { menu = true }), horizontalAlignment = Alignment.CenterHorizontally) {
            if (bitmap != null) {
                Image(bitmap!!.asImageBitmap(), contentDescription = entry.name, modifier = Modifier.fillMaxWidth().weight(1f), contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(if (entry.mime.startsWith("video/")) "▶" else "▤", color = Purple, fontSize = 38.sp)
                }
            }
            Text(entry.name, color = Color.White, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(6.dp))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("بازگردانی") }, onClick = { menu = false; onExport() })
        }
    }
}

@Composable
private fun VaultVideoDialog(entry: VaultEntry, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var error by remember(entry.storedName) { mutableStateOf<String?>(null) }
    var videoView by remember(entry.storedName) { mutableStateOf<VideoView?>(null) }
    var tempFile by remember(entry.storedName) { mutableStateOf<File?>(null) }
    var ready by remember(entry.storedName) { mutableStateOf(false) }

    LaunchedEffect(entry.storedName) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val extension = entry.name.substringAfterLast(".", "mp4").replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "mp4" }
                val file = File(context.cacheDir, "play-" + entry.storedName + "." + extension)
                file.outputStream().use { output -> VaultStore.decryptToOutput(context, entry, output) }
                file
            }
        }
        result.onSuccess { file ->
            tempFile = file
            ready = true
        }.onFailure { error = it.message ?: "پخش ویدئو ممکن نیست." }
    }

    fun closePlayer() {
        videoView?.stopPlayback()
        tempFile?.delete()
        onDismiss()
    }

    Dialog(onDismissRequest = { closePlayer() }) {
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(12.dp)) {
            Text(entry.name, color = Purple)
            AndroidView(factory = { ctx ->
                VideoView(ctx).also { view -> videoView = view }
            }, update = { view ->
                val file = tempFile
                if (ready && file != null && view.tag != file.absolutePath) {
                    view.tag = file.absolutePath
                    view.setOnPreparedListener { player -> player.start() }
                    view.setOnErrorListener { _, what, extra ->
                        error = "پخش ویدئو با خطا روبه‌رو شد ($what/$extra)."
                        true
                    }
                    view.setVideoPath(file.absolutePath)
                }
            }, modifier = Modifier.fillMaxWidth().height(260.dp))
            if (!ready && error == null) {
                CircularProgressIndicator(color = Purple, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("در حال آماده‌سازی پخش ویدئو...", color = Muted)
            }
            error?.let { Text(it, color = Color(0xFFFF7777)) }
            TextButton(onClick = { closePlayer() }, modifier = Modifier.align(Alignment.End)) {
                Text("بستن", color = Purple)
            }
        }
    }
}
@Composable
private fun VaultEntryRow(
    entry: VaultEntry,
    onView: () -> Unit,
    onExport: () -> Unit
) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(entry.name, color = Color.White, fontSize = 13.sp)
            Text(DateFormat.getDateTimeInstance().format(Date(entry.addedAt)), color = Muted, fontSize = 10.sp)
        }
        TextButton(onClick = onView) { Text("نمایش", color = Purple) }
        TextButton(onClick = onExport) { Text("بازیابی", color = Purple) }
    }
}

@Composable
private fun VaultPreviewDialog(entry: VaultEntry, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(entry.storedName) { mutableStateOf<Bitmap?>(null) }
    var textContent by remember(entry.storedName) { mutableStateOf<String?>(null) }
    var error by remember(entry.storedName) { mutableStateOf<String?>(null) }
    var loading by remember(entry.storedName) { mutableStateOf(true) }

    LaunchedEffect(entry.storedName) {
        runCatching {
            val bytes = VaultStore.read(context, entry)
            when {
                entry.mime.startsWith("image/") -> {
                    bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: error("نمایش این تصویر ممکن نیست.")
                }
                entry.mime == "application/pdf" || entry.name.endsWith(".pdf", ignoreCase = true) -> {
                    val file = File(context.cacheDir, "preview-${entry.storedName}.pdf")
                    try {
                        file.writeBytes(bytes)
                        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                            PdfRenderer(descriptor).use { renderer ->
                                if (renderer.pageCount == 0) error("فایل PDF صفحه‌ای ندارد.")
                                renderer.openPage(0).use { page ->
                                    val scale = minOf(2f, 1400f / page.width.toFloat())
                                    val image = Bitmap.createBitmap(
                                        (page.width * scale).toInt().coerceAtLeast(1),
                                        (page.height * scale).toInt().coerceAtLeast(1),
                                        Bitmap.Config.ARGB_8888
                                    )
                                    page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    bitmap = image
                                }
                            }
                        }
                    } finally {
                        file.delete()
                    }
                }
                entry.mime.startsWith("text/") || entry.name.endsWith(".txt", true) ||
                    entry.name.endsWith(".json", true) || entry.name.endsWith(".xml", true) -> {
                    textContent = bytes.toString(Charsets.UTF_8).take(200_000)
                }
                else -> error("پیش‌نمایش این نوع فایل درون برنامه پشتیبانی نمی‌شود؛ می‌توانید آن را بازیابی کنید.")
            }
        }.onFailure { error = it.message ?: "خواندن فایل ناموفق بود." }
        loading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 680.dp)
                .background(Panel, RoundedCornerShape(18.dp)).padding(16.dp)
        ) {
            Text(entry.name, color = Purple, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            when {
                loading -> CircularProgressIndicator(color = Purple, modifier = Modifier.align(Alignment.CenterHorizontally))
                bitmap != null -> Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = entry.name,
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentScale = ContentScale.Fit
                )
                textContent != null -> Text(
                    textContent!!,
                    color = Color.White,
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                )
                else -> Text(error ?: "فایل قابل نمایش نیست.", color = Muted)
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("بستن", color = Purple)
            }
        }
    }
}

@Composable
private fun AttemptCameraCapture(
    onCaptureReady: ((() -> Unit)?) -> Unit,
    onCaptureSaved: () -> Unit,
    onCaptureError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val executor = ContextCompat.getMainExecutor(context)
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        providerFuture.addListener({
            runCatching {
                provider = providerFuture.get()
                val imageCapture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                provider?.unbindAll()
                provider?.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, imageCapture)
                onCaptureReady {
                    val file = File(context.cacheDir, "attempt-" + System.currentTimeMillis() + ".jpg")
                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                    imageCapture.takePicture(options, executor, object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                            runCatching {
                                VaultStore.add(context, "Security-" + System.currentTimeMillis() + ".jpg", "image/jpeg", file.readBytes())
                                file.delete()
                                onCaptureSaved()
                            }.onFailure {
                                file.delete()
                                onCaptureError(it.message ?: "storage error")
                            }
                        }
                        override fun onError(exception: ImageCaptureException) {
                            file.delete()
                            onCaptureError(exception.message ?: "camera error")
                        }
                    })
                }
            }.onFailure {
                onCaptureReady(null)
                onCaptureError(it.message ?: "camera unavailable")
            }
        }, executor)
        onDispose {
            provider?.unbindAll()
            onCaptureReady(null)
        }
    }

}
@Composable
private fun Brand() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(id = R.drawable.ic_night_hide_compass),
            contentDescription = "NIGHT HIDE compass",
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(5.dp))
        Text("NIGHT HIDE", color = Purple, fontSize = 27.sp, letterSpacing = 4.sp)
        Text("YOUR PRIVATE VAULT", color = Muted, fontSize = 9.sp, letterSpacing = 3.sp)
    }
}

@Composable
private fun IconTextLock() { Text("◈", color = Purple, fontSize = 54.sp) }

@Composable
private fun SecretField(value: String, onValueChange: (String) -> Unit, label: String) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(14.dp)) {
        Text(label, color = Muted, fontSize = 11.sp)
        BasicTextField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 18.sp))
    }
}

@Composable
private fun CompassFace(bearing: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(Color(0xFF10101A), CircleShape)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.44f
        drawCircle(Color(0xFF332344), radius, c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        drawCircle(Color(0xFF211A2D), radius * 0.78f, c)
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90.0)
            val outer = radius * 0.94f
            val inner = if (i % 5 == 0) radius * 0.82f else radius * 0.88f
            val start = Offset(c.x + cos(a).toFloat() * inner, c.y + sin(a).toFloat() * inner)
            val end = Offset(c.x + cos(a).toFloat() * outer, c.y + sin(a).toFloat() * outer)
            drawLine(if (i % 5 == 0) Purple else Color(0xFF6D617B), start, end, strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx())
        }
        val northAngle = -bearing.toDouble() - 90.0
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Purple.toArgb()
            textSize = 15.dp.toPx()
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        listOf("N", "E", "S", "W").forEachIndexed { index, label ->
            val angle = Math.toRadians(northAngle + index * 90.0)
            val x = c.x + cos(angle).toFloat() * radius * 0.69f
            val y = c.y + sin(angle).toFloat() * radius * 0.69f - (labelPaint.ascent() + labelPaint.descent()) / 2f
            drawContext.canvas.nativeCanvas.drawText(label, x, y, labelPaint)
        }
        val a = Math.toRadians(northAngle)
        val tip = Offset(c.x + cos(a).toFloat() * radius * 0.53f, c.y + sin(a).toFloat() * radius * 0.53f)
        val tail = Offset(c.x - cos(a).toFloat() * radius * 0.42f, c.y - sin(a).toFloat() * radius * 0.42f)
        drawLine(Purple, c, tip, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color(0xFF777080), c, tail, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, 5.dp.toPx(), c)
    }
}
