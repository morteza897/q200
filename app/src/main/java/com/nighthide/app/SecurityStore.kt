package com.nighthide.app

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityStore {
    private const val PREFS = "night_hide_security"
    private const val COUNT = "failed_count"
    private const val LOCKED = "locked"
    private const val SALT = "salt"
    private const val HASH = "hash"
    private const val LOG = "attempt_log"
    private const val CAPTURE_ENABLED = "capture_enabled"
    private const val TRANSFER_ENABLED = "transfer_enabled"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun hash(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, 180_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun hasPassword(context: Context) = prefs(context).contains(HASH)

    fun setPassword(context: Context, password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val digest = hash(password.toCharArray(), salt)
        prefs(context).edit().putString(SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(HASH, Base64.encodeToString(digest, Base64.NO_WRAP))
            .putInt(COUNT, 0).putBoolean(LOCKED, false).apply()
    }

    fun verify(context: Context, password: String): Boolean {
        val p = prefs(context)
        val salt = Base64.decode(p.getString(SALT, "") ?: "", Base64.NO_WRAP)
        val expected = Base64.decode(p.getString(HASH, "") ?: "", Base64.NO_WRAP)
        if (salt.isEmpty() || expected.isEmpty()) return false
        return java.security.MessageDigest.isEqual(hash(password.toCharArray(), salt), expected)
    }

    fun failedCount(context: Context) = prefs(context).getInt(COUNT, 0)
    fun isLocked(context: Context) = prefs(context).getBoolean(LOCKED, false)
    fun captureEnabled(context: Context) = prefs(context).getBoolean(CAPTURE_ENABLED, false)
    fun setCaptureEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(CAPTURE_ENABLED, enabled).apply()
    }

    fun transferEnabled(context: Context) = prefs(context).getBoolean(TRANSFER_ENABLED, false)
    fun setTransferEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(TRANSFER_ENABLED, enabled).apply()
    }

    fun recordFailure(context: Context): Int {
        val p = prefs(context)
        val next = p.getInt(COUNT, 0) + 1
        val log = JSONArray(p.getString(LOG, "[]") ?: "[]")
        log.put(JSONObject().put("at", System.currentTimeMillis()).put("attempt", next))
        while (log.length() > 100) log.remove(0)
        p.edit().putInt(COUNT, next).putBoolean(LOCKED, next >= 3).putString(LOG, log.toString()).commit()
        return next
    }

    fun clearLock(context: Context) {
        prefs(context).edit().putInt(COUNT, 0).putBoolean(LOCKED, false).commit()
    }

    fun log(context: Context): List<Pair<Int, Long>> {
        val array = JSONArray(prefs(context).getString(LOG, "[]") ?: "[]")
        return (0 until array.length()).mapNotNull { i -> runCatching {
            val o = array.getJSONObject(i)
            o.getInt("attempt") to o.getLong("at")
        }.getOrNull() }.reversed()
    }
}
