package com.nighthide.app

import android.content.Context
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.SequenceInputStream
import javax.crypto.CipherOutputStream
import java.security.MessageDigest
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class VaultEntry(val name: String, val storedName: String, val mime: String, val addedAt: Long, val sourceUri: String? = null)

object VaultStore {
    private const val PREFS = "night_hide_vault"
    private const val ITEMS = "items"
    private const val KEY_ALIAS = "night_hide_aes_key"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    fun list(context: Context): List<VaultEntry> {
        val array = JSONArray(prefs(context).getString(ITEMS, "[]") ?: "[]")
        return (0 until array.length()).mapNotNull { i -> runCatching {
            val o = array.getJSONObject(i)
            VaultEntry(o.getString("name"), o.getString("stored"), o.optString("mime", "*/*"), o.optLong("added"), o.optString("sourceUri").takeIf { it.isNotBlank() })
        }.getOrNull() }
    }

    private fun saveList(context: Context, entries: List<VaultEntry>) {
        val array = JSONArray()
        entries.forEach { e -> array.put(JSONObject().put("name", e.name).put("stored", e.storedName).put("mime", e.mime).put("added", e.addedAt).put("sourceUri", e.sourceUri ?: "")) }
        prefs(context).edit().putString(ITEMS, array.toString()).apply()
    }

    /**
     * Encrypts a large source stream in bounded 64 KiB chunks. Returns only after
     * the GCM authentication tag has been written and the file is closed.
     */
    fun addFromStream(
        context: Context,
        name: String,
        mime: String,
        input: java.io.InputStream,
        sourceUri: String? = null,
        onProgress: (Long) -> Unit = {}
    ): Pair<VaultEntry, ByteArray> {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val stored = "vault_" + java.util.UUID.randomUUID().toString() + ".bin"
        val target = File(context.filesDir, stored)
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        try {
            FileOutputStream(target).use { fileOut ->
                fileOut.write(cipher.iv)
                CipherOutputStream(fileOut, cipher).use { encryptedOut ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (count == 0) continue
                        digest.update(buffer, 0, count)
                        encryptedOut.write(buffer, 0, count)
                        total += count
                        onProgress(total)
                    }
                }
            }
            check(total > 0L) { "فایل انتخاب‌شده خالی است یا قابل خواندن نیست." }
            val entry = VaultEntry(name, stored, mime, System.currentTimeMillis(), sourceUri)
            saveList(context, list(context) + entry)
            return entry to digest.digest()
        } catch (error: Throwable) {
            target.delete()
            throw error
        }
    }

    /** Streams ciphertext through AES-GCM explicitly so authentication failures are surfaced. */
    fun verifyStream(context: Context, entry: VaultEntry, expectedDigest: ByteArray, onProgress: (Long) -> Unit = {}): Boolean {
        val file = File(context.filesDir, entry.storedName)
        FileInputStream(file).use { encryptedFile ->
            val iv = ByteArray(12)
            var offset = 0
            while (offset < iv.size) {
                val count = encryptedFile.read(iv, offset, iv.size - offset)
                if (count < 0) return false
                offset += count
            }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            val digest = MessageDigest.getInstance("SHA-256")
            val inputBuffer = ByteArray(1024 * 1024)
            var verified = 0L
            while (true) {
                val count = encryptedFile.read(inputBuffer)
                if (count < 0) break
                if (count == 0) continue
                val plain = cipher.update(inputBuffer, 0, count)
                if (plain != null && plain.isNotEmpty()) {
                    digest.update(plain)
                    verified += plain.size
                    onProgress(verified)
                }
            }
            // doFinal validates the GCM authentication tag; tampered/truncated data throws here.
            val finalBytes = cipher.doFinal()
            if (finalBytes.isNotEmpty()) {
                digest.update(finalBytes)
                verified += finalBytes.size
                onProgress(verified)
            }
            return MessageDigest.isEqual(digest.digest(), expectedDigest)
        }
    }

    fun add(context: Context, name: String, mime: String, bytes: ByteArray, sourceUri: String? = null) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.iv + cipher.doFinal(bytes)
        val stored = "vault_" + java.util.UUID.randomUUID().toString() + ".bin"
        File(context.filesDir, stored).writeBytes(encrypted)
        saveList(context, list(context) + VaultEntry(name, stored, mime, System.currentTimeMillis(), sourceUri))
    }

    /** Decrypts a vault item in bounded chunks and validates its GCM tag at EOF. */
    fun decryptToOutput(context: Context, entry: VaultEntry, output: java.io.OutputStream, onProgress: (Long) -> Unit = {}) {
        FileInputStream(File(context.filesDir, entry.storedName)).use { encrypted ->
            val iv = ByteArray(12)
            var offset = 0
            while (offset < iv.size) {
                val count = encrypted.read(iv, offset, iv.size - offset)
                require(count > 0) { "فایل رمزگذاری‌شده ناقص است." }
                offset += count
            }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            val buffer = ByteArray(1024 * 1024)
            var total = 0L
            while (true) {
                val count = encrypted.read(buffer)
                if (count < 0) break
                if (count == 0) continue
                val plain = cipher.update(buffer, 0, count)
                if (plain != null && plain.isNotEmpty()) {
                    output.write(plain)
                    total += plain.size
                    onProgress(total)
                }
            }
            val tail = cipher.doFinal()
            if (tail.isNotEmpty()) {
                output.write(tail)
                total += tail.size
                onProgress(total)
            }
            output.flush()
        }
    }

    fun read(context: Context, entry: VaultEntry): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        decryptToOutput(context, entry, output)
        return output.toByteArray()
    }

    fun restoreToDevice(context: Context, entry: VaultEntry): android.net.Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, entry.name)
            put(MediaStore.MediaColumns.MIME_TYPE, entry.mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relativePath = when {
                    entry.mime.startsWith("image/") -> Environment.DIRECTORY_PICTURES + "/"
                    entry.mime.startsWith("video/") -> Environment.DIRECTORY_MOVIES + "/"
                    else -> Environment.DIRECTORY_DOWNLOADS + "/NIGHT HIDE/"
                }
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val collection = when {
            entry.mime.startsWith("image/") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            entry.mime.startsWith("video/") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else -> MediaStore.Files.getContentUri("external")
        }
        val uri = resolver.insert(collection, values) ?: error("ساخت فایل در حافظه گوشی ممکن نشد.")
        try {
            resolver.openOutputStream(uri, "w")?.use { output ->
                decryptToOutput(context, entry, output)
            } ?: error("نوشتن فایل بازگردانی‌شده ممکن نشد.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(uri, ready, null, null)
            }
            delete(context, entry)
            return uri
        } catch (error: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }

    fun delete(context: Context, entry: VaultEntry) {
        File(context.filesDir, entry.storedName).delete()
        saveList(context, list(context).filterNot { it.storedName == entry.storedName })
    }
}
