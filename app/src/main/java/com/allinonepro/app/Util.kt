package com.allinonepro.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun openUrl(ctx: Context, url: String, onError: (String) -> Unit) {
    val raw = url.trim()
    if (raw.isEmpty()) {
        onError("No link saved")
        return
    }
    val clean = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    } catch (e: Exception) {
        onError("No app found to open this link")
    }
}

fun openVpnSettings(ctx: Context, onError: (String) -> Unit) {
    try {
        val intent = Intent(Settings.ACTION_VPN_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    } catch (e: Exception) {
        try {
            val fallback = Intent(Settings.ACTION_SETTINGS)
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(fallback)
        } catch (_: Exception) {
            onError("Could not open VPN settings")
        }
    }
}

fun displayNameOf(ctx: Context, uri: Uri): String? {
    try {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
    } catch (_: Exception) {
    }
    return null
}

fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

fun timeAgo(ms: Long): String {
    if (ms <= 0L) return "Never"
    val diff = System.currentTimeMillis() - ms
    if (diff < 60_000L) return "Just now"
    val mins = diff / 60_000L
    if (mins < 60) return "$mins min ago"
    val hours = mins / 60
    if (hours < 24) return "$hours h ago"
    val days = hours / 24
    return "$days d ago"
}

fun fmtDateTime(ms: Long): String {
    return try {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ms))
    } catch (_: Exception) {
        ""
    }
}

fun fmtClock(ms: Long): String {
    return try {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(ms))
    } catch (_: Exception) {
        ""
    }
}

fun fmtDate(ms: Long): String {
    if (ms <= 0L) return "—"
    return try {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))
    } catch (_: Exception) {
        "—"
    }
}

// ------------------------------------------------------------ ngrok / connector

/**
 * The video's field accepts either a bare token or the whole
 * `ngrok config add-authtoken <token>` line. Pull the token out of both.
 */
fun parseNgrokToken(input: String): String? {
    val raw = input.trim()
    if (raw.isEmpty()) return null
    val m = Regex("add-authtoken\\s+[\"']?([A-Za-z0-9_\\-]+)[\"']?").find(raw)
    if (m != null) return m.groupValues[1]
    if (raw.contains(" ") || raw.contains("\n")) {
        val last = raw.split(Regex("\\s+")).lastOrNull { it.isNotBlank() } ?: return null
        return last.trim('"', '\'')
    }
    return raw.trim('"', '\'')
}

fun normalizeDomain(input: String): String {
    return input.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .substringBefore("/")
        .substringBefore("?")
        .lowercase()
}

fun isValidNgrokDomain(input: String): Boolean {
    val d = normalizeDomain(input)
    if (d.length < 5 || d.length > 253) return false
    return Regex("^([a-z0-9]([a-z0-9\\-]{0,61}[a-z0-9])?\\.)+[a-z]{2,}$").matches(d)
}

fun isConnectorConfigured(s: AppSettings): Boolean {
    val token = parseNgrokToken(s.ngrokToken) ?: return false
    return token.length >= 10 && isValidNgrokDomain(s.ngrokDomain) && s.connectorPassword.length >= 8
}

fun maskToken(token: String): String {
    return if (token.length <= 8) "••••" else "••••${token.takeLast(4)}"
}
