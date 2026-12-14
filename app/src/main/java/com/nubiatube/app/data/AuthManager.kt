package com.nubiatube.app.data

import android.content.Context
import android.webkit.CookieManager
import java.security.MessageDigest

object AuthManager {
    private const val PREFS = "nubiatube_auth"
    private const val KEY_COOKIE = "yt_cookie"
    private const val KEY_LOGGED_IN = "is_logged_in"

    fun isLoggedIn(context: Context): Boolean {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getBoolean(KEY_LOGGED_IN, false) && !getCookie(context).isNullOrBlank()
    }

    fun getCookie(context: Context): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_COOKIE, null)
    }

    fun saveCookie(context: Context, cookie: String) {
        val hasSession = cookie.contains("SAPISID=") || cookie.contains("__Secure-3PAPISID=")
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_COOKIE, cookie)
            .putBoolean(KEY_LOGGED_IN, hasSession)
            .apply()
    }

    fun logout(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
    }

    fun buildSapisidHash(cookie: String, origin: String = "https://www.youtube.com"): String? {
        val sapisid = extractCookieValue(cookie, "SAPISID")
            ?: extractCookieValue(cookie, "__Secure-3PAPISID")
            ?: return null
        val ts = System.currentTimeMillis() / 1000L
        val input = "$ts $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${ts}_$hex"
    }

    private fun extractCookieValue(cookie: String, name: String): String? {
        return cookie.split(";")
            .map { it.trim() }
            .firstOrNull { it.startsWith("$name=") }
            ?.substringAfter("=")
            ?.takeIf { it.isNotBlank() }
    }
}
