
package com.fadfada.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.AppConfig
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.theme.ThemePref
import com.fadfada.core.utils.AppValidators
import com.fadfada.data.AuthRepo
import com.fadfada.data.Profile
import com.fadfada.data.ProfileRepo
import com.fadfada.data.SocialRepo
import com.fadfada.data.str
import com.fadfada.data.SupabaseClient
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.AppTextField
import com.fadfada.ui.components.CategoryChips
import com.fadfada.ui.components.ConfirmDialog
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.PrimaryButton
import com.fadfada.ui.components.SectionTitle
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun SettingsScreen(
    profile: Profile?,
    themePref: ThemePref,
    localeCode: String,
    isAdmin: Boolean,
    onSetTheme: (ThemePref) -> Unit,
    onSetLocale: (String) -> Unit,
    onProfileUpdated: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenBlockedAccounts: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }
    val isArabic = lang == "ar"

    var showFollowers by remember(profile?.id, profile?.showFollowers) { mutableStateOf(profile?.showFollowers ?: true) }
    var showFollowing by remember(profile?.id, profile?.showFollowing) { mutableStateOf(profile?.showFollowing ?: true) }
    var showGroups by remember(profile?.id, profile?.showGroups) { mutableStateOf(profile?.showGroups ?: true) }
    var anonDefault by remember(profile?.id, profile?.anonymousByDefault) { mutableStateOf(profile?.anonymousByDefault ?: false) }
    var isPrivate by remember(profile?.id, profile?.isPrivate) { mutableStateOf(profile?.isPrivate ?: false) }
    var messagePrivacy by remember(profile?.id, profile?.messagePrivacy) { mutableStateOf(profile?.messagePrivacy ?: "everyone") }
    var showOnlineStatus by remember(profile?.id, profile?.showOnlineStatus) { mutableStateOf(profile?.showOnlineStatus ?: true) }
    var lastSeenVisibility by remember(profile?.id, profile?.lastSeenVisibility) { mutableStateOf(profile?.lastSeenVisibility ?: "everyone") }
    var showLogoutDialog by remember { mutableStateOf(false) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeletionOtpDialog by remember { mutableStateOf(false) }
    var deletionOtp by remember { mutableStateOf("") }
    var deletionBusy by remember { mutableStateOf(false) }

    fun updatePrivacy(key: String, value: Boolean, rollback: () -> Unit) {
        scope.launch {
            try {
                ProfileRepo.update(buildJsonObject { put(key, value) })
                onProfileUpdated()
            } catch (e: Throwable) {
                rollback()
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun requestDeletionCode() {
        val email = SupabaseClient.currentUserEmail?.trim()

        if (email.isNullOrBlank()) {
            Toast.makeText(
                context,
                if (isArabic) "تعذر العثور على إيميل الحساب." else "Could not find your account email.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }

        deletionBusy = true
        scope.launch {
            try {
                SupabaseClient.requestAccountDeletionOtp(email)
                showDeleteDialog = false
                deletionOtp = ""
                showDeletionOtpDialog = true

                Toast.makeText(
                    context,
                    if (isArabic) "تم إرسال رمز التحقق إلى إيميلك." else "Verification code sent to your email.",
                    Toast.LENGTH_LONG,
                ).show()
            } catch (e: Throwable) {
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_LONG).show()
            } finally {
                deletionBusy = false
            }
        }
    }

    fun confirmAccountDeletion() {
        val email = SupabaseClient.currentUserEmail?.trim()

        if (email.isNullOrBlank()) {
            Toast.makeText(
                context,
                if (isArabic) "تعذر العثور على إيميل الحساب." else "Could not find your account email.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }

        if (deletionOtp.isBlank()) {
            Toast.makeText(
                context,
                if (isArabic) "أدخل رمز التحقق أولاً." else "Enter the verification code first.",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }

        deletionBusy = true
        scope.launch {
            try {
                SupabaseClient.deleteAccount(email, deletionOtp.trim())

                showDeletionOtpDialog = false
                Toast.makeText(
                    context,
                    if (isArabic) "تم حذف الحساب بنجاح." else "Account deleted successfully.",
                    Toast.LENGTH_LONG,
                ).show()

                onLogout()
            } catch (e: Throwable) {
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_LONG).show()
            } finally {
                deletionBusy = false
            }
        }
    }

    if (showLogoutDialog) {
        ConfirmDialog(
            title = tr("logout"),
            confirmLabel = tr("logout"),
            destructive = true,
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!deletionBusy) showDeleteDialog = false
            },
            title = {
                Text(
                    if (isArabic) "حذف الحساب نهائياً" else "Delete account permanently",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    if (isArabic) {
                        "هذا الإجراء نهائي. سيتم إرسال رمز تحقق إلى إيميل حسابك قبل تنفيذ الحذف. هل أنت متأكد؟"
                    } else {
                        "This action is permanent. A verification code will be sent to your account email before deletion. Are you sure?"
                    },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !deletionBusy,
                    onClick = { requestDeletionCode() },
                ) {
                    if (deletionBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            if (isArabic) "إرسال رمز التحقق" else "Send verification code",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deletionBusy,
                    onClick = { showDeleteDialog = false },
                ) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
        )
    }

    if (showDeletionOtpDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!deletionBusy) showDeletionOtpDialog = false
            },
            title = {
                Text(
                    if (isArabic) "تأكيد حذف الحساب" else "Confirm account deletion",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(
                        if (isArabic) {
                            "أدخل رمز التحقق الذي وصلك على إيميل حسابك. بعد التأكيد سيتم حذف الحساب نهائياً."
                        } else {
                            "Enter the verification code sent to your account email. Your account will be permanently deleted after confirmation."
                        },
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = deletionOtp,
                        onValueChange = {
                            deletionOtp = it.filter { char -> char.isDigit() }.take(10)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !deletionBusy,
                        label = {
                            Text(if (isArabic) "رمز التحقق" else "Verification code")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !deletionBusy && deletionOtp.isNotBlank(),
                    onClick = { confirmAccountDeletion() },
                ) {
                    if (deletionBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            if (isArabic) "حذف نهائياً" else "Delete permanently",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deletionBusy,
                    onClick = { showDeletionOtpDialog = false },
                ) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
        )
    }

    val themeIndex = when (themePref) {
        ThemePref.DARK -> 0
        ThemePref.LIGHT -> 1
        ThemePref.SYSTEM -> 2
    }
    val dividerColor = pal.hairline

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            AppScreenHeader(
                title = tr("settings"),
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                SectionTitle(tr("theme"))
                GlassCard(radius = 20.dp, padding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = when (themePref) {
                                ThemePref.DARK -> AppIcons.Moon
                                ThemePref.LIGHT -> AppIcons.Sun
                                ThemePref.SYSTEM -> AppIcons.AutoTheme
                            },
                            contentDescription = null,
                            tint = pal.accentOnTint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(tr("theme"), color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    CategoryChips(
                        labels = listOf(tr("darkMode"), tr("lightMode"), tr("systemMode")),
                        selected = themeIndex,
                        onSelect = {
                            onSetTheme(
                                when (it) {
                                    0 -> ThemePref.DARK
                                    1 -> ThemePref.LIGHT
                                    else -> ThemePref.SYSTEM
                                },
                            )
                        },
                    )
                }

                Spacer(Modifier.height(8.dp))
                SectionTitle(tr("language"))
                GlassCard(radius = 20.dp, padding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Globe, contentDescription = null, tint = AppColors.Blue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(tr("language"), color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    CategoryChips(
                        labels = listOf(tr("arabic"), tr("english")),
                        selected = if (localeCode == "ar") 0 else 1,
                        onSelect = { idx ->
                            val next = if (idx == 0) "ar" else "en"
                            onSetLocale(next)
                            scope.launch {
                                try {
                                    ProfileRepo.update(buildJsonObject { put("locale", next) })
                                } catch (_: Throwable) {
                                }
                            }
                        },
                    )
                }

                Spacer(Modifier.height(8.dp))
                SectionTitle(tr("privacy"))
                GlassCard(radius = 20.dp, padding = PaddingValues(vertical = 4.dp)) {
                    PrivacyToggleRow(
                        icon = AppIcons.Groups,
                        title = tr("showFollowers"),
                        checked = showFollowers,
                        onCheckedChange = { v ->
                            showFollowers = v
                            updatePrivacy("show_followers", v) { showFollowers = !v }
                        },
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    PrivacyToggleRow(
                        icon = AppIcons.UserPlus,
                        title = tr("showFollowing"),
                        checked = showFollowing,
                        onCheckedChange = { v ->
                            showFollowing = v
                            updatePrivacy("show_following", v) { showFollowing = !v }
                        },
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    PrivacyToggleRow(
                        icon = AppIcons.Groups,
                        title = tr("showGroups"),
                        checked = showGroups,
                        onCheckedChange = { v ->
                            showGroups = v
                            updatePrivacy("show_groups", v) { showGroups = !v }
                        },
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    PrivacyToggleRow(
                        icon = AppIcons.Anonymous,
                        title = tr("defaultAnonymous"),
                        checked = anonDefault,
                        onCheckedChange = { v ->
                            anonDefault = v
                            updatePrivacy("anonymous_by_default", v) { anonDefault = !v }
                        },
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    PrivacyToggleRow(
                        icon = AppIcons.Block,
                        title = if (isArabic) "حساب خاص" else "Private account",
                        checked = isPrivate,
                        onCheckedChange = { v ->
                            val old = isPrivate
                            isPrivate = v
                            scope.launch {
                                try {
                                    ProfileRepo.update(buildJsonObject { put("is_private", v) })
                                    onProfileUpdated()
                                } catch (e: Throwable) {
                                    isPrivate = old
                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (isArabic) "من يستطيع مراسلتي" else "Who can message me",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                    CategoryChips(
                        labels = if (isArabic) listOf("الجميع", "المتابعون فقط", "الأشخاص الذين أتابعهم")
                                 else listOf("Everyone", "Followers only", "People I follow"),
                        selected = when (messagePrivacy) {
                            "followers" -> 1
                            "following" -> 2
                            else -> 0
                        },
                        onSelect = { index ->
                            val next = listOf("everyone", "followers", "following")[index]
                            val old = messagePrivacy
                            messagePrivacy = next
                            scope.launch {
                                try {
                                    ProfileRepo.update(buildJsonObject { put("message_privacy", next) })
                                    onProfileUpdated()
                                } catch (e: Throwable) {
                                    messagePrivacy = old
                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    PrivacyToggleRow(
                        icon = AppIcons.UserPlus,
                        title = if (isArabic) "إظهار حالة متصل الآن" else "Show online status",
                        checked = showOnlineStatus,
                        onCheckedChange = { v ->
                            val old = showOnlineStatus
                            showOnlineStatus = v
                            scope.launch {
                                try {
                                    ProfileRepo.update(buildJsonObject { put("show_online_status", v) })
                                    onProfileUpdated()
                                } catch (e: Throwable) {
                                    showOnlineStatus = old
                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (isArabic) "من يستطيع رؤية آخر ظهورك" else "Who can see your last seen",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                    CategoryChips(
                        labels = if (isArabic) listOf("الجميع", "المتابعون فقط", "لا أحد")
                                 else listOf("Everyone", "Followers only", "Nobody"),
                        selected = when (lastSeenVisibility) {
                            "followers" -> 1
                            "none" -> 2
                            else -> 0
                        },
                        onSelect = { index ->
                            val next = listOf("everyone", "followers", "none")[index]
                            val old = lastSeenVisibility
                            lastSeenVisibility = next
                            scope.launch {
                                try {
                                    ProfileRepo.update(buildJsonObject { put("last_seen_visibility", next) })
                                    onProfileUpdated()
                                } catch (e: Throwable) {
                                    lastSeenVisibility = old
                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                }

                FollowRequestsPanel(
                    isArabic = isArabic,
                    onChanged = onProfileUpdated,
                )

                Spacer(Modifier.height(8.dp))
                SectionTitle(tr("account"))
                GlassCard(radius = 20.dp, padding = PaddingValues(vertical = 4.dp)) {
                    SettingsLinkRow(
                        icon = AppIcons.Key,
                        title = tr("changePassword"),
                        onClick = onOpenChangePassword,
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    SettingsLinkRow(
                        icon = AppIcons.Block,
                        title = tr("blockedAccounts"),
                        onClick = onOpenBlockedAccounts,
                    )
                    if (isAdmin) {
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                        SettingsLinkRow(
                            icon = AppIcons.Shield,
                            title = tr("adminPanel"),
                            tint = AppColors.Violet,
                            onClick = onOpenAdminPanel,
                        )
                    }
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    SettingsLinkRow(
                        icon = AppIcons.Logout,
                        title = if (isArabic) "حذف الحساب نهائياً" else "Delete account permanently",
                        tint = AppColors.Danger,
                        showChevron = false,
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("settings_delete_account_button"),
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                    SettingsLinkRow(
                        icon = AppIcons.Logout,
                        title = tr("logout"),
                        tint = AppColors.Danger,
                        showChevron = false,
                        onClick = { showLogoutDialog = true },
                        modifier = Modifier.testTag("settings_logout_button"),
                    )
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = "${tr("appName")} · v${AppConfig.APP_VERSION}",
                    fontSize = 11.5.sp,
                    color = pal.textTertiary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FollowRequestsPanel(
    isArabic: Boolean,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val t: (String) -> String = { AppStrings.get(lang, it) }
    val scope = rememberCoroutineScope()
    var requests by remember { mutableStateOf<List<String>>(emptyList()) }
    var busyId by remember { mutableStateOf<String?>(null) }

    suspend fun reload() {
        requests = try {
            SocialRepo.pendingFollowRequests().map { it.str("follower_id") }.filter { it.isNotBlank() }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    LaunchedEffect(Unit) { reload() }

    if (requests.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        SectionTitle(if (isArabic) "طلبات المتابعة" else "Follow requests")
        GlassCard(radius = 20.dp, padding = PaddingValues(12.dp)) {
            requests.forEachIndexed { index, followerId ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (isArabic) "طلب متابعة جديد" else "New follow request",
                        color = LocalFadfadaPalette.current.textPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = busyId == null,
                        onClick = {
                            busyId = followerId
                            scope.launch {
                                try {
                                    SocialRepo.respondFollowRequest(followerId, true)
                                    reload()
                                    onChanged()
                                } catch (e: Throwable) {
                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                } finally { busyId = null }
                            }
                        },
                    ) { Text(if (isArabic) "قبول" else "Accept") }
                    TextButton(
                        enabled = busyId == null,
                        onClick = {
                            busyId = followerId
                            scope.launch {
                                try {
                                    SocialRepo.respondFollowRequest(followerId, false)
                                    reload()
                                } catch (e: Throwable) {
                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                } finally { busyId = null }
                            }
                        },
                    ) { Text(if (isArabic) "رفض" else "Decline", color = MaterialTheme.colorScheme.error) }
                }
                if (index != requests.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val pal = LocalFadfadaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (checked) pal.accentSoft else pal.glassFillMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (checked) pal.accentOnTint else pal.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(title, color = pal.textPrimary, fontSize = 13.8.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Violet),
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    showChevron: Boolean = true,
) {
    val pal = LocalFadfadaPalette.current
    val contentColor = tint ?: pal.textPrimary
    val badgeBg = tint?.copy(alpha = 0.14f) ?: pal.glassFillMuted
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = contentColor, modifier = Modifier.weight(1f))
        if (showChevron) {
            Icon(
                AppIcons.ChevronRight,
                contentDescription = null,
                tint = pal.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun ChangePasswordScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var passErr by remember { mutableStateOf<String?>(null) }
    var confirmErr by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun submit() {
        val pErr = AppValidators.password(pass, t)
        val cErr = if (confirm != pass) t("passwordMismatch") else null
        passErr = pErr
        confirmErr = cErr
        if (pErr != null || cErr != null) return
        busy = true
        scope.launch {
            try {
                AuthRepo.changePassword(pass)
                Toast.makeText(context, t("done"), Toast.LENGTH_SHORT).show()
                onBack()
            } catch (e: Throwable) {
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
            } finally {
                busy = false
            }
        }
    }

    AppBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
        ) {
            AppScreenHeader(
                title = tr("changePassword"),
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                AppTextField(
                    value = pass,
                    onValueChange = { pass = it; if (passErr != null) passErr = null },
                    label = tr("newPassword"),
                    error = passErr,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = confirm,
                    onValueChange = { confirm = it; if (confirmErr != null) confirmErr = null },
                    label = tr("confirmPassword"),
                    error = confirmErr,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(Modifier.height(22.dp))
                PrimaryButton(
                    label = tr("saveChanges"),
                    loading = busy,
                    onClick = ::submit,
                )
            }
        }
    }
}

@Composable
fun BlockedAccountsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var blocked by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load() {
        loading = true
        error = null
        try {
            val ids = SocialRepo.blockedIds()
            val map = ProfileRepo.byIds(ids)
            blocked = ids.mapNotNull { map[it] }
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("blockedAccounts"),
                onBack = onBack,
            )

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } }, modifier = Modifier.weight(1f))
                blocked.isEmpty() -> EmptyState(title = tr("empty"), icon = AppIcons.Block, modifier = Modifier.weight(1f))
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(blocked, key = { it.id }) { u ->
                            GlassCard(radius = 20.dp, padding = PaddingValues(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    AppAvatar(url = u.avatarUrl, name = u.displayName.ifBlank { u.username }, size = 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName.ifBlank { u.username }, color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("@${u.username}", fontSize = 11.5.sp, color = pal.textSecondary)
                                    }
                                    TextButton(onClick = {
                                        scope.launch {
                                            try {
                                                SocialRepo.unblock(u.id)
                                                blocked = blocked.filterNot { it.id == u.id }
                                            } catch (e: Throwable) {
                                                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }) {
                                        Text(tr("unblock"), color = AppColors.Success, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
