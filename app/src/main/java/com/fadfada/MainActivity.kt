package com.fadfada

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import android.graphics.Color as AndroidColor
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.fadfada.core.theme.ThemePref
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.theme.FadfadaTheme
import com.fadfada.ui.AppViewModel
import com.fadfada.data.ProfileRepo
import kotlinx.coroutines.launch
import com.fadfada.ui.screens.auth.BannedScreen
import com.fadfada.ui.screens.auth.ForgotPasswordScreen
import com.fadfada.ui.screens.auth.LoginScreen
import com.fadfada.ui.screens.auth.ProfileRetryScreen
import com.fadfada.ui.screens.auth.RegisterScreen
import com.fadfada.ui.screens.auth.SetupScreen
import com.fadfada.ui.screens.auth.SplashScreen
import com.fadfada.ui.screens.auth.WelcomeScreen
import com.fadfada.ui.screens.settings.ChangePasswordScreen
import com.fadfada.ui.screens.shell.RootShell
import kotlinx.coroutines.flow.MutableStateFlow

private enum class AuthRoute { WELCOME, LOGIN, REGISTER, FORGOT }

class MainActivity : ComponentActivity() {
    private val incomingUriFlow = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        incomingUriFlow.value = intent?.data

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AppViewModel(applicationContext) as T
            }
        }

        setContent {
            val appViewModel: AppViewModel = viewModel(factory = factory)
            val state by appViewModel.state.collectAsStateWithLifecycle()
            val pendingUri by incomingUriFlow.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val direction = if (state.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            val isDark = when (state.themePref) {
                ThemePref.DARK -> true
                ThemePref.LIGHT -> false
                ThemePref.SYSTEM -> isSystemInDarkTheme()
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            LaunchedEffect(pendingUri, state.supabaseReady) {
                val uri = pendingUri
                if (uri != null && state.supabaseReady) {
                    incomingUriFlow.value = null
                    appViewModel.handleAuthDeepLink(uri)
                }
            }

            LaunchedEffect(state.authCallbackMessage) {
                val msg = state.authCallbackMessage
                if (!msg.isNullOrBlank()) {
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    appViewModel.clearAuthCallbackMessage()
                }
            }

            CompositionLocalProvider(
                LocalLangCode provides state.localeCode,
                LocalLayoutDirection provides direction,
            ) {
                FadfadaTheme(themePref = state.themePref, isArabic = state.isArabic) {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ) {
                        when {
                            !state.supabaseReady -> SetupScreen(
                            onSubmit = { url, anonKey ->
                                appViewModel.configureSupabase(url, anonKey)
                            },
                        )
                        state.authLoading -> SplashScreen()
                        !state.loggedIn -> {
                            var authRoute by remember { mutableStateOf(AuthRoute.WELCOME) }
                            when (authRoute) {
                                AuthRoute.WELCOME -> WelcomeScreen(
                                    onOpenRegister = { authRoute = AuthRoute.REGISTER },
                                    onOpenLogin = { authRoute = AuthRoute.LOGIN },
                                )
                                AuthRoute.LOGIN -> {
                                    BackHandler { authRoute = AuthRoute.WELCOME }
                                    LoginScreen(
                                        onBack = { authRoute = AuthRoute.WELCOME },
                                        onSignedIn = { appViewModel.refreshAuth() },
                                        onOpenForgot = { authRoute = AuthRoute.FORGOT },
                                        onOpenRegister = { authRoute = AuthRoute.REGISTER },
                                    )
                                }
                                AuthRoute.REGISTER -> {
                                    BackHandler { authRoute = AuthRoute.WELCOME }
                                    RegisterScreen(
                                        onBack = { authRoute = AuthRoute.WELCOME },
                                        onRegistered = { appViewModel.refreshAuth() },
                                        onOpenLogin = { authRoute = AuthRoute.LOGIN },
                                    )
                                }
                                AuthRoute.FORGOT -> {
                                    BackHandler { authRoute = AuthRoute.LOGIN }
                                    ForgotPasswordScreen(onBack = { authRoute = AuthRoute.LOGIN })
                                }
                            }
                        }
                        state.pendingPasswordReset -> ChangePasswordScreen(
                            onBack = { appViewModel.clearPendingPasswordReset() },
                        )
                        state.profile == null -> ProfileRetryScreen(
                            onRetry = { appViewModel.refreshAuth() },
                            onSignOut = { appViewModel.signOut() },
                        )
                        state.isBanned -> BannedScreen(
                            reason = state.profile?.bannedReason,
                            onSignOut = { appViewModel.signOut() },
                        )
                        else -> RootShell(state = state, viewModel = appViewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            try { ProfileRepo.updatePresence(true) } catch (_: Throwable) { }
        }
    }

    override fun onStop() {
        lifecycleScope.launch {
            try { ProfileRepo.updatePresence(false) } catch (_: Throwable) { }
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingUriFlow.value = intent.data
    }
}
