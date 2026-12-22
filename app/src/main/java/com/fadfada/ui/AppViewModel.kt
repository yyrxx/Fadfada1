
package com.fadfada.ui

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fadfada.core.AppConfig
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.theme.ThemePref
import com.fadfada.data.AuthCallbackResult
import com.fadfada.data.InteractionCache
import com.fadfada.data.MessagesRepo
import com.fadfada.data.NotificationRepo
import com.fadfada.data.Profile
import com.fadfada.data.ProfileRepo
import com.fadfada.data.SupabaseClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val supabaseReady: Boolean = false,
    val themePref: ThemePref = ThemePref.DARK,
    val localeCode: String = "ar",
    val authLoading: Boolean = true,
    val loggedIn: Boolean = false,
    val profile: Profile? = null,
    val lastError: Throwable? = null,
    val unreadCount: Int = 0,
    val unreadMessagesCount: Int = 0,
    val pendingPasswordReset: Boolean = false,
    val authCallbackMessage: String? = null,
    val feedRefreshSignal: Int = 0,
    val storiesRefreshSignal: Int = 0,
    val notificationsRefreshSignal: Int = 0,
) {
    val isAdmin: Boolean get() = profile?.isAdmin == true
    val isSuperAdmin: Boolean get() = profile?.isSuperAdmin == true
    val isBanned: Boolean get() = profile?.isBanned == true
    val isArabic: Boolean get() = localeCode == "ar"
}

class AppViewModel(context: Context) : ViewModel() {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        SupabaseClient.init(prefs)
        val savedTheme = ThemePref.fromKey(prefs.getString(AppConfig.PREF_THEME, "dark"))
        val savedLocale = prefs.getString(AppConfig.PREF_LOCALE, "ar") ?: "ar"
        _state.update {
            it.copy(
                supabaseReady = SupabaseClient.isConfigured,
                themePref = savedTheme,
                localeCode = if (savedLocale == "en") "en" else "ar",
                loggedIn = SupabaseClient.currentUserId != null,
            )
        }
        if (SupabaseClient.isConfigured) {
            refreshAuth()
        } else {
            _state.update { it.copy(authLoading = false) }
        }
    }

    fun configureSupabase(url: String, anonKey: String) {
        SupabaseClient.configure(url, anonKey)
        _state.update {
            it.copy(
                supabaseReady = true,
                authLoading = true,
                lastError = null,
            )
        }
        refreshAuth()
    }

    fun setTheme(pref: ThemePref) {
        prefs.edit().putString(AppConfig.PREF_THEME, pref.key).apply()
        _state.update { it.copy(themePref = pref) }
    }

    fun setLocale(code: String) {
        val clean = if (code == "en") "en" else "ar"
        prefs.edit().putString(AppConfig.PREF_LOCALE, clean).apply()
        _state.update { it.copy(localeCode = clean) }
    }

    fun refreshAuth() {
        val uid = SupabaseClient.currentUserId

        if (uid == null) {
            _state.update {
                it.copy(
                    loggedIn = false,
                    profile = null,
                    authLoading = false,
                    lastError = null,
                    unreadCount = 0,
                    unreadMessagesCount = 0,
                )
            }
            return
        }

        // Show loading state before starting the profile request.
        _state.update {
            it.copy(
                loggedIn = true,
                authLoading = true,
                lastError = null,
            )
        }

        viewModelScope.launch {
            try {
                var profile = ProfileRepo.byId(uid)

                if (profile == null) {
                    val email = SupabaseClient.currentUserEmail ?: "user"
                    var base = email.substringBefore('@')
                        .replace(Regex("[^A-Za-z0-9_]"), "")

                    if (base.length < 3) {
                        base = "user${uid.take(6)}"
                    }

                    // Do not hide fallback errors.
                    profile = ProfileRepo.createFallback(
                        uid,
                        base.take(24),
                        base.take(24),
                    )
                }

                if (profile == null) {
                    throw IllegalStateException("تعذر تحميل أو إنشاء الملف الشخصي")
                }

                _state.update {
                    it.copy(
                        profile = profile,
                        lastError = null,
                        authLoading = false,
                        loggedIn = true,
                    )
                }

                if (!profile.isBanned) {
                    refreshUnreadCount()
                    refreshUnreadMessages()
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        lastError = e,
                        authLoading = false,
                        loggedIn = true,
                    )
                }
            }
        }
    }

    fun refreshUnreadCount() {
        if (SupabaseClient.currentUserId == null) return
        viewModelScope.launch {
            try {
                val count = NotificationRepo.unreadCount()
                _state.update { it.copy(unreadCount = count) }
            } catch (_: Throwable) {
            }
        }
    }

    fun refreshUnreadMessages() {
        if (SupabaseClient.currentUserId == null) return
        viewModelScope.launch {
            try {
                val count = MessagesRepo.unreadCount()
                _state.update { it.copy(unreadMessagesCount = count) }
            } catch (_: Throwable) {
            }
        }
    }

    fun bumpFeedRefresh() {
        _state.update {
            it.copy(
                feedRefreshSignal = it.feedRefreshSignal + 1,
                storiesRefreshSignal = it.storiesRefreshSignal + 1,
                notificationsRefreshSignal = it.notificationsRefreshSignal + 1,
            )
        }
    }

    fun bumpStoriesRefresh() {
        _state.update { it.copy(storiesRefreshSignal = it.storiesRefreshSignal + 1) }
    }

    fun handleAuthDeepLink(uri: Uri) {
        if (!_state.value.supabaseReady) return
        viewModelScope.launch {
            when (val result = SupabaseClient.handleAuthCallback(uri)) {
                is AuthCallbackResult.SignedIn -> {
                    val lang = _state.value.localeCode
                    val msg = AppStrings.get(
                        lang,
                        if (result.isRecovery) "recoveryLinkReady" else "emailConfirmedSuccess",
                    )
                    _state.update {
                        it.copy(
                            pendingPasswordReset = result.isRecovery,
                            authCallbackMessage = msg,
                            authLoading = true,
                        )
                    }
                    refreshAuth()
                }
                is AuthCallbackResult.Error -> {
                    val lang = _state.value.localeCode
                    val msg = AppStrings.get(lang, "authLinkFailed")
                    _state.update { it.copy(authCallbackMessage = "$msg (${result.message})") }
                }
                AuthCallbackResult.Ignored -> Unit
            }
        }
    }

    fun clearPendingPasswordReset() {
        _state.update { it.copy(pendingPasswordReset = false) }
    }

    fun clearAuthCallbackMessage() {
        _state.update { it.copy(authCallbackMessage = null) }
    }

    fun signOut() {
        viewModelScope.launch {
            SupabaseClient.signOut()
            InteractionCache.reset()
            _state.update {
                it.copy(
                    loggedIn = false,
                    profile = null,
                    lastError = null,
                    unreadCount = 0,
                    unreadMessagesCount = 0,
                    pendingPasswordReset = false,
                )
            }
        }
    }
}
