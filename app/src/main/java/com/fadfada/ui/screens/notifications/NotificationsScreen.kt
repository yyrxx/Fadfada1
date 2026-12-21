package com.fadfada.ui.screens.notifications

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.isArabic
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.timeAgo
import com.fadfada.data.AppNotification
import com.fadfada.data.NotificationRepo
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.CircleGlassButton
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    refreshSignal: Int,
    bottomPadding: PaddingValues = PaddingValues(bottom = 24.dp),
    onBack: (() -> Unit)? = null,
    onUnreadChanged: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var items by remember { mutableStateOf<List<AppNotification>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load(isRefresh: Boolean = false) {
        if (isRefresh) refreshing = true else loading = true
        error = null
        try {
            items = NotificationRepo.list(limit = 50)
            onUnreadChanged()
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(refreshSignal) {
        load(isRefresh = items.isNotEmpty())
    }

    fun badgeFor(type: String): Pair<ImageVector, Color> = when (type) {
        "like" -> AppIcons.HeartFilled to AppColors.Pink
        "comment" -> AppIcons.CommentFilled to AppColors.Blue
        "reply" -> AppIcons.Reply to AppColors.Cyan
        "comment_like" -> AppIcons.HeartFilled to AppColors.Pink
        "follow" -> AppIcons.UserPlus to AppColors.Violet
        "group_request" -> AppIcons.GroupsFilled to AppColors.Warning
        "group_accepted" -> AppIcons.CheckCircle to AppColors.Success
        "group_rejected" -> AppIcons.Close to AppColors.Danger
        else -> AppIcons.BellFilled to AppColors.Violet
    }

    fun labelFor(type: String): String = when (type) {
        "like" -> t("notifLike")
        "comment" -> t("notifComment")
        "reply" -> t("notifReply")
        "comment_like" -> t("notifCommentLike")
        "follow" -> t("notifFollow")
        "group_request" -> t("notifGroupRequest")
        "group_accepted" -> t("notifGroupAccepted")
        "group_rejected" -> t("notifGroupRejected")
        else -> type
    }

    val screenBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .let { if (onBack != null) it.safeDrawingPadding() else it.statusBarsPadding() },
        ) {
            AppScreenHeader(
                title = tr("notifications"),
                onBack = onBack,
                actions = if (items.any { !it.isRead }) {
                    {
                        CircleGlassButton(
                            icon = AppIcons.CheckDouble,
                            contentDescription = tr("markAllRead"),
                            tint = pal.accentOnTint,
                            visualSize = 38.dp,
                            onClick = {
                                scope.launch {
                                    try {
                                        NotificationRepo.markAllRead()
                                        items = items.map { it.copy(isRead = true) }
                                        onUnreadChanged()
                                    } catch (e: Throwable) {
                                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        )
                    }
                } else null,
            )

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { scope.launch { load(isRefresh = true) } },
            modifier = Modifier.weight(1f),
        ) {
            when {
                loading -> LoadingState()
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } })
                items.isEmpty() -> EmptyState(title = tr("noNotifications"), icon = AppIcons.Bell)
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = bottomPadding.calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items, key = { it.id }) { n ->
                            val (icon, color) = badgeFor(n.type)
                            val actorName = n.actorDisplayName?.ifBlank { n.actorUsername ?: "" }?.ifBlank { tr("anonName") } ?: tr("anonName")
                            GlassCard(
                                radius = 20.dp,
                                padding = PaddingValues(12.dp),
                                tint = if (!n.isRead) pal.accentSoft else null,
                                onClick = {
                                    if (!n.isRead) {
                                        items = items.map { if (it.id == n.id) it.copy(isRead = true) else it }
                                        scope.launch {
                                            try {
                                                NotificationRepo.markRead(n.id)
                                                onUnreadChanged()
                                            } catch (_: Throwable) {
                                            }
                                        }
                                    }
                                    when {
                                        !n.postId.isNullOrBlank() -> onOpenPost(n.postId)
                                        !n.groupId.isNullOrBlank() -> onOpenGroup(n.groupId)
                                        !n.actorId.isNullOrBlank() -> onOpenProfile(n.actorId)
                                    }
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Box(modifier = Modifier.size(46.dp)) {
                                        AppAvatar(
                                            url = n.actorAvatarUrl,
                                            name = actorName,
                                            size = 42.dp,
                                            anonymous = n.actorId == null,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(color),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = pal.textPrimary)) {
                                                    append(actorName)
                                                }
                                                append(" ")
                                                withStyle(SpanStyle(color = pal.textSecondary)) {
                                                    append(labelFor(n.type))
                                                }
                                            },
                                            fontSize = 13.5.sp,
                                            lineHeight = 19.sp,
                                        )
                                        Text(
                                            text = timeAgo(n.createdAtMillis, ar),
                                            fontSize = 11.sp,
                                            color = pal.textTertiary,
                                        )
                                    }
                                    if (!n.isRead) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(AppColors.Violet),
                                        )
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

    if (onBack != null) {
        AppBackdrop { screenBody() }
    } else {
        screenBody()
    }
}
