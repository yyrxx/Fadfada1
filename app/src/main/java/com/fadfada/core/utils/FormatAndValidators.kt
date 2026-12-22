
package com.fadfada.core.utils

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

fun timeAgo(millis: Long, ar: Boolean = true): String {
    val diffSeconds = ((System.currentTimeMillis() - millis) / 1000L).coerceAtLeast(0L)
    if (diffSeconds < 45L) return if (ar) "الآن" else "just now"
    val diffMinutes = diffSeconds / 60L
    if (diffMinutes < 60L) return if (ar) "قبل $diffMinutes د" else "${diffMinutes}m ago"
    val diffHours = diffMinutes / 60L
    if (diffHours < 24L) return if (ar) "قبل $diffHours س" else "${diffHours}h ago"
    val diffDays = diffHours / 24L
    if (diffDays < 7L) return if (ar) "قبل $diffDays ي" else "${diffDays}d ago"
    return fullDate(millis)
}

fun fullDate(millis: Long): String {
    val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val m = dt.monthValue.toString().padStart(2, '0')
    val d = dt.dayOfMonth.toString().padStart(2, '0')
    return "${dt.year}/$m/$d"
}

fun compactNumber(value: Int): String {
    if (value < 1000) return "$value"
    if (value < 1_000_000) {
        val v = value / 1000.0
        return if (v >= 10) String.format(Locale.US, "%.0fK", v)
        else String.format(Locale.US, "%.1fK", v)
    }
    val v = value / 1_000_000.0
    return String.format(Locale.US, "%.1fM", v)
}

object AppValidators {
    private val emailRegex = Regex("""^[\w.\-+]+@[\w\-]+\.[\w.\-]+$""")
    private val usernameRegex = Regex("""^[A-Za-z0-9_]{3,24}$""")

    fun email(value: String, tr: (String) -> String): String? {
        val v = value.trim()
        if (v.isEmpty()) return tr("required")
        return if (emailRegex.matches(v)) null else tr("invalidEmail")
    }

    // التحقق من Gmail مخصص لإنشاء الحسابات الجديدة فقط.
    fun gmailEmail(value: String, tr: (String) -> String): String? {
        val v = value.trim()

        if (v.isEmpty()) return tr("required")
        if (!emailRegex.matches(v)) return tr("invalidEmail")

        val domain = v.substringAfterLast('@')
        return if (domain.equals("gmail.com", ignoreCase = true)) {
            null
        } else {
            tr("gmailOnly")
        }
    }

    fun password(value: String, tr: (String) -> String): String? {
        if (value.isEmpty()) return tr("required")
        return if (value.length >= 6) null else tr("minPassword")
    }

    fun username(value: String, tr: (String) -> String): String? {
        val v = value.trim()
        if (v.isEmpty()) return tr("required")
        return if (usernameRegex.matches(v)) null else tr("invalidUsername")
    }

    fun notEmpty(value: String, tr: (String) -> String): String? =
        if (value.trim().isEmpty()) tr("required") else null

    fun match(value: String, other: String, tr: (String) -> String): String? =
        if (value != other) tr("passwordMismatch") else null
}
