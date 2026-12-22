
package com.fadfada.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.AppValidators
import com.fadfada.data.AuthRepo
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.AppTextField
import com.fadfada.ui.components.GhostButton
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.PrimaryButton
import kotlinx.coroutines.launch

@Composable
fun SplashScreen() {
    val pal = LocalFadfadaPalette.current
    AppBackdrop {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .shadow(24.dp, RoundedCornerShape(30.dp), spotColor = AppColors.Violet.copy(alpha = 0.55f))
                        .clip(RoundedCornerShape(30.dp))
                        .background(AppColors.BrandWideBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.BrandMark, contentDescription = null, tint = Color.White, modifier = Modifier.size(46.dp))
                }
                Spacer(Modifier.height(22.dp))
                Text("فضفضة", color = pal.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(6.dp))
                Text(tr("tagline"), fontSize = 13.sp, color = pal.textSecondary)
                Spacer(Modifier.height(30.dp))
                CircularProgressIndicator(
                    color = AppColors.Violet,
                    strokeWidth = 2.6.dp,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
fun ProfileRetryScreen(onRetry: () -> Unit, onSignOut: () -> Unit) {
    val pal = LocalFadfadaPalette.current
    AppBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            GlassCard(
                modifier = Modifier.widthIn(max = 420.dp),
                padding = androidx.compose.foundation.layout.PaddingValues(24.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(pal.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(AppIcons.CloudOff, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(tr("networkError"), textAlign = TextAlign.Center, fontSize = 13.5.sp, color = pal.textSecondary, lineHeight = 20.sp)
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton(label = tr("retry"), onClick = onRetry, expand = false, height = 48.dp)
                    Spacer(Modifier.height(8.dp))
                    GhostButton(label = tr("logout"), onClick = onSignOut, color = pal.textSecondary)
                }
            }
        }
    }
}

@Composable
fun BannedScreen(reason: String?, onSignOut: () -> Unit) {
    val pal = LocalFadfadaPalette.current
    AppBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            GlassCard(
                modifier = Modifier.widthIn(max = 420.dp),
                padding = androidx.compose.foundation.layout.PaddingValues(26.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(pal.dangerSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(AppIcons.ShieldAlert, contentDescription = null, tint = AppColors.Danger, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(tr("youAreBanned"), color = pal.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    if (!reason.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(reason, textAlign = TextAlign.Center, fontSize = 13.5.sp, color = pal.textSecondary, lineHeight = 20.sp)
                    }
                    Spacer(Modifier.height(20.dp))
                    PrimaryButton(label = tr("logout"), onClick = onSignOut, expand = false)
                }
            }
        }
    }
}

@Composable
fun WelcomeScreen(onOpenRegister: () -> Unit, onOpenLogin: () -> Unit) {
    val pal = LocalFadfadaPalette.current
    AppBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .shadow(26.dp, RoundedCornerShape(32.dp), spotColor = AppColors.Violet.copy(alpha = 0.55f))
                        .clip(RoundedCornerShape(32.dp))
                        .background(AppColors.BrandWideBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.BrandMark, contentDescription = tr("appName"), tint = Color.White, modifier = Modifier.size(48.dp))
                }
                Spacer(Modifier.height(22.dp))
                Text("فضفضة", color = pal.textPrimary, fontSize = 38.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("tagline"),
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    color = pal.textSecondary,
                )
                Spacer(Modifier.height(34.dp))
                FeatureRow(AppIcons.Anonymous, tr("featAnonTitle"), tr("featAnonBody"))
                Spacer(Modifier.height(12.dp))
                FeatureRow(AppIcons.Groups, tr("featGroupsTitle"), tr("featGroupsBody"))
                Spacer(Modifier.height(12.dp))
                FeatureRow(AppIcons.Shield, tr("featPrivacyTitle"), tr("featPrivacyBody"))
                Spacer(Modifier.height(30.dp))
                PrimaryButton(
                    label = tr("register"),
                    icon = AppIcons.UserPlus,
                    onClick = onOpenRegister,
                    testTag = "welcome_register_button",
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onOpenLogin,
                    modifier = Modifier.testTag("welcome_login_button"),
                ) {
                    Text(
                        text = "${tr("haveAccount")} ${tr("login")}",
                        color = pal.accentOnTint,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String) {
    val pal = LocalFadfadaPalette.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        radius = 22.dp,
        elevated = true,
        padding = androidx.compose.foundation.layout.PaddingValues(15.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(AppColors.Violet.copy(alpha = 0.28f), AppColors.Blue.copy(alpha = 0.18f)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = pal.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(body, fontSize = 12.sp, color = pal.textSecondary, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onOpenForgot: () -> Unit,
    onOpenRegister: () -> Unit,
) {
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var hidePass by remember { mutableStateOf(true) }
    var emailErr by remember { mutableStateOf<String?>(null) }
    var passErr by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun submit() {
        val t: (String) -> String = { AppStrings.get(lang, it) }
        emailErr = AppValidators.email(email, t)
        passErr = AppValidators.password(password, t)
        if (emailErr != null || passErr != null || busy) return
        busy = true
        error = null
        scope.launch {
            try {
                AuthRepo.signIn(email, password)
                onSignedIn()
            } catch (e: Throwable) {
                error = describeError(e, t)
            } finally {
                busy = false
            }
        }
    }

    val pal = LocalFadfadaPalette.current
    AuthSubScaffold(title = tr("login"), onBack = onBack) {
        Text(tr("welcomeBack"), color = pal.textPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(4.dp))
        Text(tr("tagline"), fontSize = 13.sp, color = pal.textSecondary)
        Spacer(Modifier.height(24.dp))
        AppTextField(
            value = email,
            onValueChange = { email = it; emailErr = null },
            label = tr("email"),
            error = emailErr,
            leadingIcon = { Icon(AppIcons.AtSign, contentDescription = null, modifier = Modifier.size(19.dp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            testTag = "login_email_input",
        )
        Spacer(Modifier.height(14.dp))
        AppTextField(
            value = password,
            onValueChange = { password = it; passErr = null },
            label = tr("password"),
            error = passErr,
            visualTransformation = if (hidePass) PasswordVisualTransformation() else VisualTransformation.None,
            leadingIcon = { Icon(AppIcons.LockOpen, contentDescription = null, modifier = Modifier.size(19.dp)) },
            trailingIcon = {
                IconButton(onClick = { hidePass = !hidePass }) {
                    Icon(
                        imageVector = if (hidePass) AppIcons.Eye else AppIcons.Anonymous,
                        contentDescription = tr("password"),
                        modifier = Modifier.size(19.dp),
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            testTag = "login_password_input",
        )
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = AppColors.Danger, fontSize = 12.5.sp)
        }
        Spacer(Modifier.height(22.dp))
        PrimaryButton(label = tr("login"), loading = busy, onClick = ::submit, testTag = "login_submit_button")
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onOpenForgot) {
                Text(tr("forgotPassword"), fontSize = 12.5.sp, color = pal.accentOnTint, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onOpenRegister) {
                Text("${tr("noAccount")} ${tr("register")}", fontSize = 12.8.sp, color = pal.textSecondary)
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onRegistered: () -> Unit,
    onOpenLogin: () -> Unit,
) {
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var userErr by remember { mutableStateOf<String?>(null) }
    var nameErr by remember { mutableStateOf<String?>(null) }
    var emailErr by remember { mutableStateOf<String?>(null) }
    var passErr by remember { mutableStateOf<String?>(null) }
    var confirmErr by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showConfirmEmailDialog by remember { mutableStateOf(false) }

    fun submit() {
        val t: (String) -> String = { AppStrings.get(lang, it) }
        userErr = AppValidators.username(username, t)
        nameErr = AppValidators.notEmpty(displayName, t)

        // Gmail مسموح فقط عند إنشاء حساب جديد.
        emailErr = AppValidators.gmailEmail(email, t)

        passErr = AppValidators.password(password, t)
        confirmErr = AppValidators.match(confirm, password, t)

        if (listOf(userErr, nameErr, emailErr, passErr, confirmErr).any { it != null } || busy) return

        busy = true
        error = null
        scope.launch {
            try {
                val session = AuthRepo.signUp(
                    email = email.trim().lowercase(),
                    password = password,
                    username = username.trim(),
                    displayName = displayName.trim(),
                    locale = lang,
                )
                if (session == null) {
                    showConfirmEmailDialog = true
                } else {
                    onRegistered()
                }
            } catch (e: Throwable) {
                val friendly = describeError(e, t)
                error = if (friendly == t("errorOccurred") && e.message?.isNotBlank() == true) {
                    "$friendly (${e.message})"
                } else {
                    friendly
                }
            } finally {
                busy = false
            }
        }
    }

    val pal = LocalFadfadaPalette.current
    if (showConfirmEmailDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmEmailDialog = false; onBack() },
            containerColor = pal.dialogSurface,
            titleContentColor = pal.textPrimary,
            textContentColor = pal.textSecondary,
            shape = RoundedCornerShape(24.dp),
            title = { Text(tr("register"), color = pal.textPrimary, fontWeight = FontWeight.ExtraBold) },
            text = { Text(tr("emailUnconfirmed"), color = pal.textSecondary) },
            confirmButton = {
                TextButton(onClick = { showConfirmEmailDialog = false; onOpenLogin() }) {
                    Text(tr("ok"), color = pal.accentOnTint, fontWeight = FontWeight.ExtraBold)
                }
            },
        )
    }

    AuthSubScaffold(title = tr("register"), onBack = onBack) {
        Text(tr("joinFadfada"), color = pal.textPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(4.dp))
        Text(tr("createYourAccount"), fontSize = 13.sp, color = pal.textSecondary)
        Spacer(Modifier.height(22.dp))
        AppTextField(
            value = username,
            onValueChange = { next ->
                username = next.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' }.take(24)
                userErr = null
            },
            label = tr("username"),
            hint = "fadfada_user",
            error = userErr,
            leadingIcon = { Icon(AppIcons.AtSign, contentDescription = null, modifier = Modifier.size(19.dp)) },
            testTag = "register_username_input",
        )
        Spacer(Modifier.height(12.dp))
        AppTextField(
            value = displayName,
            onValueChange = { displayName = it.take(60); nameErr = null },
            label = tr("displayName"),
            error = nameErr,
            leadingIcon = { Icon(AppIcons.Badge, contentDescription = null, modifier = Modifier.size(19.dp)) },
            testTag = "register_displayname_input",
        )
        Spacer(Modifier.height(12.dp))
        AppTextField(
            value = email,
            onValueChange = { email = it; emailErr = null },
            label = tr("email"),
            error = emailErr,
            leadingIcon = { Icon(AppIcons.Mail, contentDescription = null, modifier = Modifier.size(19.dp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            testTag = "register_email_input",
        )
        Spacer(Modifier.height(12.dp))
        AppTextField(
            value = password,
            onValueChange = { password = it; passErr = null },
            label = tr("password"),
            error = passErr,
            visualTransformation = PasswordVisualTransformation(),
            leadingIcon = { Icon(AppIcons.LockOpen, contentDescription = null, modifier = Modifier.size(19.dp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            testTag = "register_password_input",
        )
        Spacer(Modifier.height(12.dp))
        AppTextField(
            value = confirm,
            onValueChange = { confirm = it; confirmErr = null },
            label = tr("confirmPassword"),
            error = confirmErr,
            visualTransformation = PasswordVisualTransformation(),
            leadingIcon = { Icon(AppIcons.Key, contentDescription = null, modifier = Modifier.size(19.dp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            testTag = "register_confirm_input",
        )
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = AppColors.Danger, fontSize = 12.5.sp)
        }
        Spacer(Modifier.height(22.dp))
        PrimaryButton(label = tr("register"), loading = busy, onClick = ::submit, testTag = "register_submit_button")
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onOpenLogin) {
                Text("${tr("haveAccount")} ${tr("login")}", fontSize = 12.8.sp, color = pal.textSecondary)
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit) {
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var emailErr by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }

    fun submit() {
        val t: (String) -> String = { AppStrings.get(lang, it) }
        emailErr = AppValidators.email(email, t)
        if (emailErr != null || busy) return
        busy = true
        error = null
        scope.launch {
            try {
                AuthRepo.resetPassword(email)
                sent = true
            } catch (e: Throwable) {
                error = describeError(e, t)
            } finally {
                busy = false
            }
        }
    }

    val pal = LocalFadfadaPalette.current
    AuthSubScaffold(title = tr("forgotPassword"), onBack = onBack) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(pal.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.MailCheck, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        if (sent) {
            GlassCard(padding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("resetSent"), color = pal.textPrimary, textAlign = TextAlign.Center, fontSize = 14.sp, lineHeight = 21.sp)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(label = tr("ok"), onClick = onBack, expand = false, height = 48.dp)
                }
            }
        } else {
            AppTextField(
                value = email,
                onValueChange = { email = it; emailErr = null },
                label = tr("email"),
                error = emailErr,
                leadingIcon = { Icon(AppIcons.AtSign, contentDescription = null, modifier = Modifier.size(19.dp)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error!!, color = AppColors.Danger, fontSize = 12.5.sp)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(label = tr("send"), loading = busy, onClick = ::submit)
        }
    }
}

@Composable
private fun AuthSubScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    AppBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
        ) {
            AppScreenHeader(
                title = title,
                onBack = onBack,
            )
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    content = content,
                )
            }
        }
    }
}
