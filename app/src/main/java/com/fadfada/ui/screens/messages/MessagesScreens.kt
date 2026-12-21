package com.fadfada.ui.screens.messages

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.isArabic
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.timeAgo
import com.fadfada.data.ChatMessage
import com.fadfada.data.ConversationSummary
import com.fadfada.data.MessagesRepo
import com.fadfada.data.Profile
import com.fadfada.data.ProfileRepo
import com.fadfada.data.SupabaseClient
import com.fadfada.data.describeError
import com.fadfada.data.isTableMissing
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.CircleGlassButton
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.PrimaryButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    onBack: () -> Unit,
    onUnreadChanged: () -> Unit,
    onOpenChat: (otherUserId: String, displayName: String, username: String, avatarUrl: String?) -> Unit,
) {
    BackHandler(onBack = onBack)
    val lang = LocalLangCode.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current

    var conversations by remember { mutableStateOf<List<ConversationSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var tableMissing by remember { mutableStateOf(false) }
    var showNewChatSheet by remember { mutableStateOf(false) }

    suspend fun load(isRefresh: Boolean = false) {
        if (isRefresh) refreshing = true else loading = true
        error = null
        tableMissing = false
        try {
            conversations = MessagesRepo.conversations()
            onUnreadChanged()
        } catch (e: Throwable) {
            if (isTableMissing(e)) {
                tableMissing = true
            } else {
                error = e
            }
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(Unit) { load() }

    if (showNewChatSheet) {
        NewMessageSheet(
            onDismiss = { showNewChatSheet = false },
            onSelectUser = { profile ->
                showNewChatSheet = false
                onOpenChat(
                    profile.id,
                    profile.displayName.ifBlank { profile.username },
                    profile.username,
                    profile.avatarUrl,
                )
            },
        )
    }

    AppBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            AppScreenHeader(
                title = tr("messages"),
                onBack = onBack,
                actions = {
                    CircleGlassButton(
                        icon = AppIcons.WritePost,
                        contentDescription = tr("newMessage"),
                        visualSize = 38.dp,
                        onClick = { showNewChatSheet = true },
                        modifier = Modifier.testTag("new_message_button"),
                    )
                },
            )

            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { scope.launch { load(isRefresh = true) } },
                modifier = Modifier.weight(1f),
            ) {
                when {
                    loading -> LoadingState()
                    tableMissing -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassCard(radius = 24.dp, padding = PaddingValues(20.dp)) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        AppIcons.Info,
                                        contentDescription = null,
                                        tint = AppColors.Violet,
                                        modifier = Modifier.size(38.dp),
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = tr("messages"),
                                        color = pal.textPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = tr("messagesSetupHint"),
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        textAlign = TextAlign.Center,
                                        color = pal.textSecondary,
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    PrimaryButton(
                                        label = tr("retry"),
                                        expand = false,
                                        height = 46.dp,
                                        onClick = { scope.launch { load() } },
                                    )
                                }
                            }
                        }
                    }
                    error != null -> ErrorStateView(
                        error = error!!,
                        onRetry = { scope.launch { load() } },
                    )
                    conversations.isEmpty() -> EmptyState(
                        title = tr("noMessagesYet"),
                        subtitle = tr("startConversation"),
                        icon = AppIcons.Messages,
                        actionLabel = tr("newMessage"),
                        onAction = { showNewChatSheet = true },
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(conversations, key = { it.otherUserId }) { conv ->
                            val hasUnread = conv.unreadCount > 0
                            GlassCard(
                                modifier = if (hasUnread) {
                                    Modifier.border(
                                        1.dp,
                                        AppColors.Violet.copy(alpha = 0.55f),
                                        RoundedCornerShape(20.dp),
                                    )
                                } else {
                                    Modifier
                                },
                                radius = 20.dp,
                                padding = PaddingValues(12.dp),
                                onClick = {
                                    onOpenChat(
                                        conv.otherUserId,
                                        conv.displayName.ifBlank { conv.username },
                                        conv.username,
                                        conv.avatarUrl,
                                    )
                                },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    AppAvatar(
                                        url = conv.avatarUrl,
                                        name = conv.displayName.ifBlank { conv.username },
                                        size = 48.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = conv.displayName.ifBlank { "@${conv.username}" },
                                                color = pal.textPrimary,
                                                fontWeight = if (hasUnread) FontWeight.ExtraBold else FontWeight.Bold,
                                                fontSize = 14.2.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = timeAgo(conv.lastTimeMillis, ar),
                                                fontSize = 10.8.sp,
                                                color = if (hasUnread) pal.accentOnTint else pal.textTertiary,
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = conv.lastMessage,
                                                fontSize = 12.6.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (hasUnread) pal.textPrimary else pal.textSecondary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (hasUnread) {
                                                Spacer(Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(AppColors.Violet)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = if (conv.unreadCount > 9) "9+" else "${conv.unreadCount}",
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewMessageSheet(
    onDismiss: () -> Unit,
    onSelectUser: (Profile) -> Unit,
) {
    val pal = LocalFadfadaPalette.current
    var query by remember { mutableStateOf("") }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(query) {
        delay(250)
        loading = true
        try {
            val me = SupabaseClient.currentUserId
            users = ProfileRepo.search(query.trim(), limit = 25).filterNot { it.id == me }
        } catch (_: Throwable) {
            users = emptyList()
        } finally {
            loading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = pal.sheetSurface,
        contentColor = pal.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = tr("newMessage"),
                color = pal.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(tr("searchUsers"), color = pal.textTertiary, fontSize = 13.5.sp) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(19.dp)) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(AppIcons.Close, contentDescription = tr("cancel"), modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = pal.textPrimary,
                    unfocusedTextColor = pal.textPrimary,
                    focusedContainerColor = pal.inputBgFocused,
                    unfocusedContainerColor = pal.inputBg,
                    focusedBorderColor = AppColors.Violet,
                    unfocusedBorderColor = pal.hairline,
                    focusedLeadingIconColor = AppColors.Violet,
                    unfocusedLeadingIconColor = pal.textTertiary,
                    focusedTrailingIconColor = pal.textSecondary,
                    unfocusedTrailingIconColor = pal.textTertiary,
                    focusedPlaceholderColor = pal.textTertiary,
                    unfocusedPlaceholderColor = pal.textTertiary,
                    cursorColor = AppColors.Violet,
                ),
            )
            Spacer(Modifier.height(12.dp))
            when {
                loading -> Box(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(color = AppColors.Violet) }
                users.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(tr("noResults"), color = pal.textSecondary) }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(users, key = { it.id }) { u ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(pal.glassFillMuted)
                                .border(1.dp, pal.hairline, RoundedCornerShape(16.dp))
                                .clickable { onSelectUser(u) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppAvatar(url = u.avatarUrl, name = u.displayName.ifBlank { u.username }, size = 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = u.displayName.ifBlank { u.username },
                                    color = pal.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "@${u.username}",
                                    fontSize = 11.5.sp,
                                    color = pal.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    otherUserId: String,
    initialDisplayName: String,
    initialUsername: String,
    initialAvatarUrl: String?,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onUnreadChanged: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    val meId = SupabaseClient.currentUserId
    var partnerName by remember(otherUserId) { mutableStateOf(initialDisplayName.ifBlank { initialUsername }) }
    var partnerUsername by remember(otherUserId) { mutableStateOf(initialUsername) }
    var partnerAvatar by remember(otherUserId) { mutableStateOf(initialAvatarUrl) }

    var messages by remember(otherUserId) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var loading by remember(otherUserId) { mutableStateOf(true) }
    var refreshing by remember(otherUserId) { mutableStateOf(false) }
    var error by remember(otherUserId) { mutableStateOf<Throwable?>(null) }
    var tableMissing by remember(otherUserId) { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    suspend fun load(isRefresh: Boolean = false) {
        if (isRefresh) refreshing = true else loading = true
        error = null
        tableMissing = false
        try {
            if (partnerName.isBlank() || partnerUsername.isBlank()) {
                ProfileRepo.byId(otherUserId)?.let { p ->
                    partnerName = p.displayName.ifBlank { p.username }
                    partnerUsername = p.username
                    partnerAvatar = p.avatarUrl
                }
            }
            messages = MessagesRepo.thread(otherUserId)
            try {
                MessagesRepo.markRead(otherUserId)
                onUnreadChanged()
            } catch (_: Throwable) {
            }
        } catch (e: Throwable) {
            if (isTableMissing(e)) {
                tableMissing = true
            } else {
                error = e
            }
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(otherUserId) { load() }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        sending = true
        scope.launch {
            try {
                val created = MessagesRepo.send(otherUserId, text)
                input = ""
                if (created != null) {
                    messages = messages + created
                } else {
                    load(isRefresh = true)
                }
            } catch (e: Throwable) {
                if (isTableMissing(e)) {
                    Toast.makeText(context, t("messagesSetupHint"), Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                }
            } finally {
                sending = false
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleGlassButton(
                    icon = AppIcons.Back,
                    contentDescription = tr("back"),
                    visualSize = 38.dp,
                    onClick = onBack,
                )
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenProfile(otherUserId) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppAvatar(url = partnerAvatar, name = partnerName.ifBlank { "?" }, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = partnerName.ifBlank { "@$partnerUsername" },
                            color = pal.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (partnerUsername.isNotBlank()) {
                            Text(
                                text = "@$partnerUsername",
                                fontSize = 11.2.sp,
                                color = pal.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { scope.launch { load(isRefresh = true) } },
                modifier = Modifier.weight(1f),
            ) {
                when {
                    loading -> LoadingState()
                    tableMissing -> Box(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassCard(radius = 22.dp, padding = PaddingValues(18.dp)) {
                            Text(
                                text = tr("messagesSetupHint"),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = pal.textSecondary,
                            )
                        }
                    }
                    error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } })
                    messages.isEmpty() -> EmptyState(
                        title = tr("noMessagesYet"),
                        icon = AppIcons.Messages,
                    )
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = msg.senderId == meId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 280.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = if (isMine) 18.dp else 4.dp,
                                                bottomEnd = if (isMine) 4.dp else 18.dp,
                                            ),
                                        )
                                        .let {
                                            if (isMine) {
                                                it.background(AppColors.BrandBrush)
                                            } else {
                                                it.background(pal.glassFillElevated).border(
                                                    1.dp,
                                                    pal.hairline,
                                                    RoundedCornerShape(
                                                        topStart = 18.dp,
                                                        topEnd = 18.dp,
                                                        bottomStart = 4.dp,
                                                        bottomEnd = 18.dp,
                                                    ),
                                                )
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = msg.content,
                                        color = if (isMine) Color.White else pal.textPrimary,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = timeAgo(msg.createdAtMillis, ar),
                                        fontSize = 10.sp,
                                        color = if (isMine) Color.White.copy(alpha = 0.78f) else pal.textTertiary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!tableMissing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.composerBg)
                        .border(1.dp, pal.hairline)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(2000) },
                        placeholder = { Text(tr("typeMessage"), color = pal.textTertiary, fontSize = 13.5.sp) },
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = pal.textPrimary,
                            unfocusedTextColor = pal.textPrimary,
                            focusedBorderColor = AppColors.Violet,
                            unfocusedBorderColor = pal.hairline,
                            focusedContainerColor = pal.inputBgFocused,
                            unfocusedContainerColor = pal.inputBg,
                            focusedPlaceholderColor = pal.textTertiary,
                            unfocusedPlaceholderColor = pal.textTertiary,
                            cursorColor = AppColors.Violet,
                        ),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AppColors.BrandBrush)
                            .clickable(enabled = !sending, onClick = ::send)
                            .testTag("chat_send_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (sending) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                AppIcons.Send,
                                contentDescription = tr("send"),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
