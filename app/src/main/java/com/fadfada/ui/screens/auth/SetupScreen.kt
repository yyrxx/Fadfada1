package com.fadfada.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppTextField
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.PrimaryButton

@Composable
fun SetupScreen(onSubmit: (url: String, anonKey: String) -> Unit) {
    var url by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var keyError by remember { mutableStateOf<String?>(null) }
    var generalError by remember { mutableStateOf<String?>(null) }

    val requiredMsg = tr("required")

    fun submit() {
        val cleanUrl = url.trim()
        val cleanKey = key.trim()
        urlError = when {
            cleanUrl.isEmpty() -> requiredMsg
            !cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://") -> "https://… only"
            else -> null
        }
        keyError = if (cleanKey.length < 20) "invalid key" else null
        if (urlError != null || keyError != null) return
        try {
            onSubmit(cleanUrl, cleanKey)
        } catch (e: Throwable) {
            generalError = e.message
        }
    }

    val pal = LocalFadfadaPalette.current
    AppBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 36.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(AppColors.BrandWideBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.BrandMark,
                        contentDescription = tr("appName"),
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "فضفضة · Fadfada",
                    color = pal.textPrimary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("setupTitle"),
                    fontSize = 13.5.sp,
                    color = pal.textSecondary,
                )
                Spacer(Modifier.height(26.dp))
                AppTextField(
                    value = url,
                    onValueChange = { url = it; urlError = null },
                    label = tr("supabaseUrl"),
                    hint = "https://xxxx.supabase.co",
                    error = urlError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    testTag = "setup_url_input",
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = key,
                    onValueChange = { key = it; keyError = null },
                    label = tr("supabaseAnonKey"),
                    hint = "eyJhbGciOi…",
                    error = keyError,
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    testTag = "setup_key_input",
                )
                if (generalError != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(generalError!!, color = AppColors.Danger, fontSize = 12.5.sp)
                }
                Spacer(Modifier.height(22.dp))
                PrimaryButton(
                    label = tr("saveAndContinue"),
                    onClick = ::submit,
                    testTag = "setup_submit_button",
                )
                Spacer(Modifier.height(24.dp))
                GlassCard(radius = 20.dp) {
                    Text(tr("setupStepsTitle"), color = pal.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("setupStepsBody"),
                        fontSize = 12.5.sp,
                        color = pal.textSecondary,
                        lineHeight = 22.sp,
                    )
                }
            }
        }
    }
}
