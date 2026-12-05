package com.lumo.video.data

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Private vault: videos moved here disappear from the library until unlocked with a PIN or fingerprint.
 * Files are not moved or encrypted, only hidden inside Lumo; the PIN is stored as a salted hash.
 */
object VaultStore {
    private lateinit var prefs: SharedPreferences
    private val _hidden = MutableStateFlow<Set<Long>>(emptySet())
    val hidden: StateFlow<Set<Long>> = _hidden
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked

    fun init(context: Context) {
        prefs = context.getSharedPreferences("vault", Context.MODE_PRIVATE)
        _hidden.value = prefs.getStringSet("ids", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    val hasPin: Boolean get() = prefs.contains("pin")

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        prefs.edit().putString("salt", salt).putString("pin", hash(salt, pin)).apply()
        _unlocked.value = true
    }

    /** Unlocks when the PIN matches; returns whether it did. */
    fun tryPin(pin: String): Boolean {
        val salt = prefs.getString("salt", null) ?: return false
        val ok = MessageDigest.isEqual(hash(salt, pin).toByteArray(), prefs.getString("pin", "")!!.toByteArray())
        if (ok) _unlocked.value = true
        return ok
    }

    /** After a successful fingerprint / face check. */
    fun unlockWithBiometric() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }

    fun hide(id: Long) = edit { it + id }
    fun unhide(id: Long) = edit { it - id }

    private fun edit(transform: (Set<Long>) -> Set<Long>) {
        _hidden.update(transform)
        prefs.edit().putStringSet("ids", _hidden.value.map { it.toString() }.toSet()).apply()
    }

    private fun hash(salt: String, pin: String): String =
        MessageDigest.getInstance("SHA-256").digest("$salt:$pin".toByteArray()).joinToString("") { "%02x".format(it) }
}
