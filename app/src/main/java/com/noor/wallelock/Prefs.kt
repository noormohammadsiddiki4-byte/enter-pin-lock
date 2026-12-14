package com.noor.wallelock

import android.content.Context
import java.security.MessageDigest
import java.util.UUID

object Prefs {
    /** The locked app the user has just unlocked (in memory only). */
    @Volatile
    var unlockedPkg: String? = null

    /** Elapsed-realtime timestamp of the last successful unlock. */
    @Volatile
    var unlockedAt: Long = 0L

    private fun sp(c: Context) = c.getSharedPreferences("walle_lock", Context.MODE_PRIVATE)

    fun hasPin(c: Context) = sp(c).contains("pin")

    fun setPin(c: Context, pin: String) {
        val salt = UUID.randomUUID().toString()
        sp(c).edit().putString("salt", salt).putString("pin", hash(pin, salt)).apply()
    }

    fun checkPin(c: Context, pin: String): Boolean {
        val s = sp(c)
        val salt = s.getString("salt", null) ?: return false
        return s.getString("pin", null) == hash(pin, salt)
    }

    private fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + pin).toByteArray())
            .joinToString("") { "%02x".format(it) }

    fun locked(c: Context): Set<String> = sp(c).getStringSet("locked", emptySet()) ?: emptySet()
    fun masked(c: Context): Set<String> = sp(c).getStringSet("masked", emptySet()) ?: emptySet()

    fun setLocked(c: Context, pkg: String, on: Boolean) = toggle(c, "locked", pkg, on)
    fun setMasked(c: Context, pkg: String, on: Boolean) = toggle(c, "masked", pkg, on)

    private fun toggle(c: Context, key: String, pkg: String, on: Boolean) {
        val set = (sp(c).getStringSet(key, emptySet()) ?: emptySet()).toMutableSet()
        if (on) set.add(pkg) else set.remove(pkg)
        sp(c).edit().putStringSet(key, set).apply()
    }
}
