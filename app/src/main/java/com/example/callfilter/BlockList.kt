package com.example.callfilter

import android.content.Context

/**
 * Stores the blocked numbers and the "block hidden numbers" switch in private SharedPreferences.
 * Nothing leaves the phone.
 */
object BlockList {

    private const val PREFS = "block_prefs"
    private const val KEY_NUMBERS = "numbers"
    private const val KEY_HIDDEN = "block_hidden"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Sorted copy of the stored numbers, as the user typed them. */
    fun numbers(context: Context): List<String> =
        (prefs(context).getStringSet(KEY_NUMBERS, emptySet()) ?: emptySet()).sorted()

    fun add(context: Context, raw: String) {
        val number = raw.trim()
        if (number.isEmpty() || digitsOf(number).isEmpty()) return
        // getStringSet must not be modified in place, so copy it first.
        val updated = HashSet(prefs(context).getStringSet(KEY_NUMBERS, emptySet()) ?: emptySet())
        updated.add(number)
        prefs(context).edit().putStringSet(KEY_NUMBERS, updated).apply()
    }

    fun remove(context: Context, number: String) {
        val updated = HashSet(prefs(context).getStringSet(KEY_NUMBERS, emptySet()) ?: emptySet())
        updated.remove(number)
        prefs(context).edit().putStringSet(KEY_NUMBERS, updated).apply()
    }

    fun blocksHidden(context: Context): Boolean = prefs(context).getBoolean(KEY_HIDDEN, false)

    fun setBlocksHidden(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_HIDDEN, value).apply()
    }

    /**
     * True when the incoming number is on the list, or when it is hidden and the switch is on.
     * Numbers are compared by their digits only, so "050-123-4567" matches "+972 50 123 4567".
     */
    fun isBlocked(context: Context, incoming: String?): Boolean {
        val incomingDigits = digitsOf(incoming.orEmpty())
        if (incomingDigits.isEmpty()) return blocksHidden(context)
        return numbers(context).any { sameNumber(digitsOf(it), incomingDigits) }
    }

    private fun digitsOf(s: String): String = s.filter { it.isDigit() }

    private fun sameNumber(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        // Compare the last 9 digits when both numbers are long enough, so that a local
        // number (0501234567) and an international one (+972501234567) still match.
        return a.length >= 9 && b.length >= 9 && a.takeLast(9) == b.takeLast(9)
    }
}
