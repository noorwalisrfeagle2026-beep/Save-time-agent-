package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

private val LOOPBACK_HOSTS = setOf("localhost", "127.0.0.1", "10.0.2.2")

fun normalizeWebUrl(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

fun isValidHttpUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    val isHttps = trimmed.startsWith("https://", ignoreCase = true)
    val isHttp = trimmed.startsWith("http://", ignoreCase = true)
    if (!isHttps && !isHttp) return false

    return try {
        val uri = trimmed.toUri()
        val host = uri.host?.lowercase() ?: return false
        if (host.isBlank()) return false
        if (isHttp) host in LOOPBACK_HOSTS else true
    } catch (_: Exception) {
        false
    }
}

fun openTargetLink(context: Context, url: String): Result<Unit> {
    return try {
        val trimmed = url.trim()
        if (trimmed.contains("://") &&
            !trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return Result.failure(SecurityException("Unsupported URL scheme"))
        }
        val normalized = normalizeWebUrl(trimmed)
        val uri = normalized.toUri()
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "https" && scheme != "http") || uri.host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Invalid web URL"))
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
