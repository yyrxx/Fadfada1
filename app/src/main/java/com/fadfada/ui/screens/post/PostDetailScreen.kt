package com.fadfada.ui.screens.post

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.fadfada.data.Comment
import com.fadfada.data.CommentRepo
import com.fadfada.data.InteractionCache
import com.fadfada.data.Post
import com.fadfada.data.PostRepo
import com.fadfada.data.SocialRepo
import com.fadfada.data.SupabaseClient
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.ConfirmDialog
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.PostCard
import com.fadfada.ui.components.ReportSheet
import kotlinx.coroutines.launch

@Composable
fun PostDetailScreen(
    postId: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var post by remember { mutableStateOf<Post?>(null) }
    var comments by remember { mutableStateOf<List<Comment>>(emptyList()) }
    var replyTo by remember { mutableStateOf<Comment?>(null) }
    var input by remember { mutableStateOf("") }
    var anonymous by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load() {
        try {
            val p = PostRepo.byId(postId)
            val c = CommentRepo.list(postId)
            InteractionCache.prime(listOf(postId))
            InteractionCache.primeComments(c.map { it.id })
            post = p
            comments = c
            error = null
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(postId) { load() }

    fun sendComment() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        sending = true
        scope.launch {
            try {
                CommentRepo.add(
                    postId = postId,
                    content = text,
                    anonymous = anonymous,
                    parentId = replyTo?.id,
                )
                input = ""
                replyTo = null
                load()
            } catch (e: Throwable) {
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
            } finally {
                sending = false
            }
        }
    }

    val roots = remember(comments) { comments.filter { it.parentId == null } }
    val children = remember(comments) { comments.filter { it.parentId != null }.groupBy { it.parentId!! } }

    AppBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
        ) {
            AppScreenHeader(
                title = tr("comments"),
                onBack = onBack,
            )

            Box(modifier = Modifier.weight(1f)) {
                when {
                    loading -> LoadingState()
                    error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } })
                    post == null -> EmptyState(icon = AppIcons.Trash, title = tr("empty"))
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item(key = "post_header") {
                                PostCard(
                                    post = post!!,
                                    canManage = post!!.authorId == SupabaseClient.currentUserId,
                                    onOpenProfile = onOpenProfile,
                                    onDeleted = onBack,
                                )
                            }
                            item(key = "comments_count") {
                                Text(
                                    text = "${tr("comments")} · ${comments.size}",
                                    color = pal.textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                )
                            }
                            if (roots.isEmpty()) {
                                item(key = "no_comments") {
                                    EmptyState(icon = AppIcons.Comment, title = tr("noCommentsYet"))
                                }
                            } else {
                                roots.forEach { root ->
                                    item(key = "c_${root.id}") {
                                        CommentTile(
                                            comment = root,
                                            small = false,
                                            onReply = { replyTo = root },
                                            onOpenProfile = onOpenProfile,
                                            onChanged = { scope.launch { load() } },
                                        )
                                    }
                                    items(children[root.id].orEmpty(), key = { "r_${it.id}" }) { reply ->
                                        CommentTile(
                                            comment = reply,
                                            small = true,
                                            modifier = Modifier.padding(start = 32.dp),
                                            onReply = { replyTo = root },
                                            onOpenProfile = onOpenProfile,
                                            onChanged = { scope.launch { load() } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (post != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.composerBg)
                        .border(1.dp, pal.hairline)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    if (replyTo != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 4.dp, start = 4.dp),
                        ) {
                            val rName = if (replyTo!!.isAnonymous) tr("anonName") else (replyTo!!.authorDisplayName ?: "")
                            Text(
                                text = "${tr("reply")} · $rName",
                                fontSize = 11.5.sp,
                                color = pal.accentOnTint,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { replyTo = null }) {
                                Icon(AppIcons.Close, contentDescription = tr("cancel"), tint = pal.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { anonymous = !anonymous },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (anonymous) pal.accentSoft else pal.glassFillMuted)
                                    .border(1.dp, if (anonymous) pal.accentBorder else pal.hairline, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    AppIcons.Anonymous,
                                    contentDescription = tr("anonymous"),
                                    tint = if (anonymous) pal.accentOnTint else pal.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it.take(1500) },
                            placeholder = { Text(tr("addComment"), color = pal.textTertiary, fontSize = 13.sp) },
                            maxLines = 4,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f),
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
                                .clickable(enabled = !sending, onClick = ::sendComment),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (sending) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(AppIcons.Send, contentDescription = tr("send"), tint = Color.White, modifier = Modifier.size(18.dp))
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
private fun CommentTile(
    comment: Comment,
    small: Boolean,
    modifier: Modifier = Modifier,
    onReply: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val pal = LocalFadfadaPalette.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var liked by remember(comment.id) { mutableStateOf(InteractionCache.likedComments.contains(comment.id)) }
    var likes by remember(comment.id, comment.likeCount) { mutableIntStateOf(comment.likeCount) }
    var showMenu by remember { mutableStateOf(false) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    val mine = comment.authorId != null && comment.authorId == SupabaseClient.currentUserId
    val name = if (comment.isAnonymous) tr("anonName") else (comment.authorDisplayName ?: "")

    if (showMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            containerColor = pal.sheetSurface,
            contentColor = pal.textPrimary,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (mine) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(pal.dangerSoft)
                            .clickable { showMenu = false; showConfirmDelete = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Trash, contentDescription = null, tint = AppColors.Danger, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(tr("delete"), color = AppColors.Danger, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.glassFillMuted)
                        .border(1.dp, pal.hairline, RoundedCornerShape(16.dp))
                        .clickable { showMenu = false; showReport = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.Flag, contentDescription = null, tint = pal.textPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(tr("report"), color = pal.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showConfirmDelete) {
        ConfirmDialog(
            title = tr("delete"),
            destructive = true,
            onDismiss = { showConfirmDelete = false },
            onConfirm = {
                showConfirmDelete = false
                scope.launch {
                    try {
                        CommentRepo.delete(comment.id)
                        onChanged()
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showReport) {
        ReportSheet(
            onDismiss = { showReport = false },
            onSelectReason = { reason ->
                showReport = false
                scope.launch {
                    try {
                        SocialRepo.report(targetType = "comment", targetId = comment.id, reason = reason)
                        Toast.makeText(context, t("reportSent"), Toast.LENGTH_SHORT).show()
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        radius = 18.dp,
        padding = PaddingValues(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppAvatar(
                url = if (comment.isAnonymous) null else comment.authorAvatarUrl,
                name = name,
                anonymous = comment.isAnonymous,
                size = if (small) 28.dp else 32.dp,
                onClick = if (!comment.isAnonymous && comment.authorId != null) {
                    { onOpenProfile(comment.authorId) }
                } else null,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = name,
                color = pal.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = timeAgo(comment.createdAtMillis, ar),
                fontSize = 10.5.sp,
                color = pal.textTertiary,
            )
            IconButton(onClick = { showMenu = true }) {
                Icon(AppIcons.More, contentDescription = tr("report"), tint = pal.textTertiary, modifier = Modifier.size(18.dp))
            }
        }
        Text(
            text = comment.content,
            color = pal.textPrimary,
            fontSize = 13.4.sp,
            lineHeight = 21.sp,
            modifier = Modifier.padding(end = 6.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        val next = !liked
                        liked = next
                        likes = (likes + if (next) 1 else -1).coerceAtLeast(0)
                        scope.launch {
                            try {
                                CommentRepo.like(comment.id, next)
                                if (next) InteractionCache.likedComments.add(comment.id)
                                else InteractionCache.likedComments.remove(comment.id)
                            } catch (e: Throwable) {
                                liked = !next
                                likes = (likes + if (next) -1 else 1).coerceAtLeast(0)
                                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (liked) AppIcons.HeartFilled else AppIcons.Heart,
                    contentDescription = tr("like"),
                    tint = if (liked) AppColors.Pink else pal.textTertiary,
                    modifier = Modifier.size(15.dp),
                )
                if (likes > 0) {
                    Spacer(Modifier.width(4.dp))
                    Text("$likes", fontSize = 11.sp, color = if (liked) AppColors.Pink else pal.textSecondary)
                }
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onReply)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("reply"), fontSize = 11.2.sp, fontWeight = FontWeight.SemiBold, color = pal.textSecondary)
            }
        }
    }
}
