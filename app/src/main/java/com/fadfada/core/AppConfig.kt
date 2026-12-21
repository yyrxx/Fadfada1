package com.fadfada.core

import com.fadfada.BuildConfig

/**
 * Runtime & build-time configuration for Fadfada.
 * Only the public anon key may ever be shipped inside the app — NEVER service_role.
 */
object AppConfig {
    val buildSupabaseUrl: String
        get() = try {
            BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        } catch (_: Throwable) {
            ""
        }

    val buildSupabaseAnonKey: String
        get() = try {
            BuildConfig.SUPABASE_ANON_KEY.trim()
        } catch (_: Throwable) {
            ""
        }

    const val MEDIA_BUCKET = "fadfada-media"
    const val APP_VERSION = "1.0.0"
    const val AUTH_REDIRECT_URL = "fadfada://auth/callback"

    const val PREFS_NAME = "fadfada_prefs"
    const val PREF_URL = "fadfada.supabase.url"
    const val PREF_KEY = "fadfada.supabase.anonKey"
    const val PREF_ACCESS_TOKEN = "fadfada.auth.accessToken"
    const val PREF_REFRESH_TOKEN = "fadfada.auth.refreshToken"
    const val PREF_USER_ID = "fadfada.auth.userId"
    const val PREF_USER_EMAIL = "fadfada.auth.userEmail"
    const val PREF_THEME = "fadfada.theme"
    const val PREF_LOCALE = "fadfada.locale"
}
