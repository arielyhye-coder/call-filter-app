package com.example.callfilter

import android.content.Context
import java.security.MessageDigest

/**
 * Stores a hash of the entry code (never the code itself) and tracks failed attempts.
 * After MAX_FAILS wrong codes in a row, the app is locked for LOCK_MS.
 */
object PinStore {
    private const val PREFS = "pin_prefs"
    private const val KEY_HASH = "pin_hash"
    private const val KEY_FAILS = "fails"
    private const val KEY_LOCK_UNTIL = "lock_until"
    private const val MAX_FAILS = 3
    private const val LOCK_MS = 5 * 60 * 1000L

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isSet(c: Context): Boolean = prefs(c).getString(KEY_HASH, null) != null

    fun setPin(c: Context, pin: String) {
        prefs(c).edit().putString(KEY_HASH, hash(pin)).putInt(KEY_FAILS, 0).apply()
    }

    fun lockedUntil(c: Context): Long = prefs(c).getLong(KEY_LOCK_UNTIL, 0L)

    fun isLocked(c: Context): Boolean = System.currentTimeMillis() < lockedUntil(c)

    /** Returns true if the code is correct. A wrong code counts toward the lock. */
    fun check(c: Context, pin: String): Boolean {
        val p = prefs(c)
        if (hash(pin) == p.getString(KEY_HASH, null)) {
            p.edit().putInt(KEY_FAILS, 0).putLong(KEY_LOCK_UNTIL, 0L).apply()
            return true
        }
        val fails = p.getInt(KEY_FAILS, 0) + 1
        val editor = p.edit()
        if (fails >= MAX_FAILS) {
            editor.putInt(KEY_FAILS, 0).putLong(KEY_LOCK_UNTIL, System.currentTimeMillis() + LOCK_MS)
        } else {
            editor.putInt(KEY_FAILS, fails)
        }
        editor.apply()
        return false
    }

    private fun hash(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(("callfilter:" + pin).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
