package com.fadfada.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.fadfada.core.utils.compactNumber
import com.fadfada.core.utils.timeAgo
import com.fadfada.data.InteractionCache
import com.fadfada.data.PollCodec
import com.fadfada.data.PollData
import com.fadfada.data.PollRepo
import com.fadfada.data.PollSummary
import com.fadfada.data.Post
import com.fadfada.data.PostRepo
import com.fadfada.data.SocialRepo
import com.fadfada.data.SupabaseClient
import com.fadfada.data.describeError
import com.fadfada.data.describeErrorDetailed
import com.fadfada.data.isTableMissing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCard(
    post: Post,
    modifier: Modifier = Modifier,
    canManage: Boolean = false,
    compact: Boolean = false,
    onOpenDetails: () -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    onDeleted: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val p = LocalFadfadaPalette.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    val cachedLiked = InteractionCache.liked.contains(post.id)
    val cachedSaved = InteractionCache.saved.contains(post.id)
    var liked by remember(post.id) { mutableStateOf(cachedLiked) }
    var saved by remember(post.id) { mutableStateOf(cachedSaved) }
    LaunchedEffect(post.id, cachedLiked) { liked = cachedLiked }
    LaunchedEffect(post.id, cachedSaved) { saved = cachedSaved }
    var likes by remember(post.id, post.likeCount) { mutableIntStateOf(post.likeCount) }
    var likeBusy by remember { mutableStateOf(false) }

    var showMenu by remember { mutableStateOf(false) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    val mine = post.authorId != null && post.authorId == SupabaseClient.currentUserId
    val canDelete = canManage || mine
    val name = if (post.isAnonymous || post.authorDisplayName.isNullOrBlank()) tr("anonName") else post.authorDisplayName

    val likeScale by animateFloatAsState(
        targetValue = if (liked) 1.16f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "like_pop",
    )
    val saveScale by animateFloatAsState(
        targetValue = if (saved) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "save_pop",
    )

    fun copyLink() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("post_link", "https://fadfada.app/p/${post.id}"))
        Toast.makeText(context, t("linkCopied"), Toast.LENGTH_SHORT).show()
    }

    fun toggleLike() {
        if (likeBusy) return
        val next = !liked
        liked = next
        likes = (likes + if (next) 1 else -1).coerceAtLeast(0)
        if (next) InteractionCache.liked.add(post.id) else InteractionCache.liked.remove(post.id)
        likeBusy = true
        scope.launch {
            try {
                SocialRepo.likePost(post.id, next)
            } catch (e: Throwable) {
                liked = !next
                likes = (likes + if (next) -1 else 1).coerceAtLeast(0)
                if (!next) InteractionCache.liked.add(post.id) else InteractionCache.liked.remove(post.id)
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
            } finally {
                likeBusy = false
            }
        }
    }

    fun toggleSave() {
        val next = !saved
        saved = next
        if (next) InteractionCache.saved.add(post.id) else InteractionCache.saved.remove(post.id)
        scope.launch {
            try {
                SocialRepo.savePost(post.id, next)
                Toast.makeText(context, t(if (next) "saved" else "unsaved"), Toast.LENGTH_SHORT).show()
            } catch (e: Throwable) {
                saved = !next
                if (!next) InteractionCache.saved.add(post.id) else InteractionCache.saved.remove(post.id)
                Toast.makeText(context, describeErrorDetailed(e, t), Toast.LENGTH_LONG).show()
            }
        }
    }

    if (showMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            containerColor = p.sheetSurface,
            contentColor = p.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (canDelete) {
                    PostSheetItem(
                        icon = AppIcons.Trash,
                        label = tr("delete"),
                        tint = AppColors.Danger,
                        onClick = { showMenu = false; showConfirmDelete = true },
                    )
                }
                PostSheetItem(
                    icon = AppIcons.Link,
                    label = tr("copyLink"),
                    tint = p.textPrimary,
                    onClick = { showMenu = false; copyLink() },
                )
                PostSheetItem(
                    icon = AppIcons.Flag,
                    label = tr("report"),
                    tint = p.textSecondary,
                    onClick = { showMenu = false; showReport = true },
                )
            }
        }
    }

    if (showConfirmDelete) {
        ConfirmDialog(
            title = tr("delete"),
            message = tr("deleteConfirm"),
            destructive = true,
            onDismiss = { showConfirmDelete = false },
            onConfirm = {
                showConfirmDelete = false
                scope.launch {
                    try {
                        PostRepo.delete(post.id)
                        Toast.makeText(context, t("done"), Toast.LENGTH_SHORT).show()
                        onDeleted?.invoke()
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
                        SocialRepo.report(targetType = "post", targetId = post.id, reason = reason)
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
        radius = 24.dp,
        padding = PaddingValues(start = 15.dp, end = 15.dp, top = 14.dp, bottom = 8.dp),
    ) {
        // Author row
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            AppAvatar(
                url = if (post.isAnonymous) null else post.authorAvatarUrl,
                name = name,
                anonymous = post.isAnonymous,
                size = 44.dp,
                onClick = if (!post.isAnonymous && post.authorId != null) {
                    { onOpenProfile(post.authorId) }
                } else null,
            )
            Spacer(Modifier.width(11.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .let {
                        if (!post.isAnonymous && post.authorId != null) {
                            it.clickable { onOpenProfile(post.authorId) }
                        } else it
                    },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.2.sp,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!post.isAnonymous) {
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            AppIcons.Verified,
                            contentDescription = null,
                            tint = AppColors.Blue,
                            modifier = Modifier.size(15.dp),
                        )
                    } else {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(p.accentSoft)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = tr("anonymous"),
                                color = p.accentOnTint,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = if (post.isAnonymous) {
                        timeAgo(post.createdAtMillis, ar)
                    } else {
                        "@${post.authorUsername ?: ""} · ${timeAgo(post.createdAtMillis, ar)}"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.5.sp,
                    color = p.textTertiary,
                )
            }
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    AppIcons.More,
                    contentDescription = tr("report"),
                    tint = p.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        val parsed = remember(post.content) { PollCodec.parse(post.content) }
        if (parsed.text.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = parsed.text,
                color = p.textPrimary,
                maxLines = if (compact) 6 else 20,
                overflow = TextOverflow.Ellipsis,
                fontSize = 14.5.sp,
                lineHeight = 24.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenDetails),
            )
        }

        if (parsed.poll != null) {
            Spacer(Modifier.height(12.dp))
            PollBlock(postId = post.id, poll = parsed.poll)
        }

        if (post.hasMedia) {
            Spacer(Modifier.height(12.dp))
            MediaBlock(
                url = post.mediaUrl!!,
                isVideo = post.isVideo,
                radius = 20.dp,
                modifier = Modifier.clickable(onClick = onOpenDetails),
            )
        }

        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(p.hairline),
        )
        Spacer(Modifier.height(2.dp))

        // Action bar with subtle animated pills
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val likeColor by animateColorAsState(
                targetValue = if (liked) AppColors.Pink else p.textSecondary,
                animationSpec = tween(180),
                label = "like_color",
            )
            val saveColor by animateColorAsState(
                targetValue = if (saved) p.accentOnTint else p.textSecondary,
                animationSpec = tween(180),
                label = "save_color",
            )

            PostActionChip(
                icon = if (liked) AppIcons.HeartFilled else AppIcons.Heart,
                tint = likeColor,
                label = if (likes > 0) compactNumber(likes) else null,
                contentDescription = tr("like"),
                activeBg = if (liked) AppColors.Pink.copy(alpha = 0.14f) else null,
                iconScale = likeScale,
                onClick = ::toggleLike,
            )
            Spacer(Modifier.width(2.dp))
            PostActionChip(
                icon = AppIcons.Comment,
                tint = p.textSecondary,
                label = if (post.commentCount > 0) compactNumber(post.commentCount) else null,
                contentDescription = tr("comments"),
                onClick = onOpenDetails,
            )
            Spacer(Modifier.width(2.dp))
            PostActionChip(
                icon = if (saved) AppIcons.BookmarkFilled else AppIcons.Bookmark,
                tint = saveColor,
                label = null,
                contentDescription = tr("save"),
                activeBg = if (saved) p.accentSoft else null,
                iconScale = saveScale,
                onClick = ::toggleSave,
            )
            Spacer(Modifier.weight(1f))
            PostActionChip(
                icon = AppIcons.Share,
                tint = p.textSecondary,
                label = null,
                contentDescription = tr("share"),
                onClick = ::copyLink,
            )
        }
    }
}

@Composable
private fun PostSheetItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val p = LocalFadfadaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.glassFillMuted)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PostActionChip(
    icon: ImageVector,
    tint: Color,
    label: String?,
    contentDescription: String,
    activeBg: Color? = null,
    iconScale: Float = 1f,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .let { if (activeBg != null) it.background(activeBg) else it }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(19.dp)
                .scale(iconScale),
        )
        if (label != null) {
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint,
            )
        }
    }
}

@Composable
private fun PollBlock(
    postId: String,
    poll: PollData,
) {
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val p = LocalFadfadaPalette.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var summary by remember(postId) { mutableStateOf(PollSummary()) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(postId) {
        try {
            summary = PollRepo.summary(postId)
        } catch (_: Throwable) {
        }
    }

    fun castVote(index: Int) {
        if (busy) return
        val prev = summary
        val updatedCounts = prev.counts.toMutableMap()
        prev.myOption?.let { oldIdx ->
            val oldVal = (updatedCounts[oldIdx] ?: 1) - 1
            if (oldVal <= 0) updatedCounts.remove(oldIdx) else updatedCounts[oldIdx] = oldVal
        }
        updatedCounts[index] = (updatedCounts[index] ?: 0) + 1
        summary = PollSummary(
            counts = updatedCounts,
            myOption = index,
            totalVotes = updatedCounts.values.sum(),
        )
        busy = true
        scope.launch {
            try {
                PollRepo.vote(postId, index)
            } catch (e: Throwable) {
                summary = prev
                val msg = if (isTableMissing(e)) t("pollVoteSetupHint") else describeError(e, t)
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(p.glassFillMuted)
            .border(1.dp, p.hairline, RoundedCornerShape(18.dp))
            .padding(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(p.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    AppIcons.Poll,
                    contentDescription = null,
                    tint = p.accentOnTint,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = poll.question,
                color = p.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))

        poll.options.forEachIndexed { idx, opt ->
            val votes = summary.counts[idx] ?: 0
            val pct = if (summary.totalVotes > 0) (votes * 100f / summary.totalVotes) else 0f
            val animatedFraction by animateFloatAsState(
                targetValue = (pct / 100f).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 360),
                label = "poll_bar_$idx",
            )
            val selected = summary.myOption == idx
            val showStats = summary.myOption != null || summary.totalVotes > 0
            val borderColor = if (selected) p.accentBorder else p.hairline

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .minimumInteractiveComponentSize()
                    .height(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(if (selected) 1.3.dp else 1.dp, borderColor, RoundedCornerShape(13.dp))
                    .clickable(enabled = !busy) { castVote(idx) },
                contentAlignment = Alignment.CenterStart,
            ) {
                if (showStats && animatedFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction)
                            .background(
                                if (selected) AppColors.Violet.copy(alpha = 0.28f)
                                else p.infoSoft,
                            ),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) {
                        Icon(
                            AppIcons.CheckCircle,
                            contentDescription = null,
                            tint = p.accentOnTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(
                        text = opt,
                        color = p.textPrimary,
                        fontSize = 13.2.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (showStats) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${pct.toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) p.accentOnTint else p.textSecondary,
                        )
                    }
                }
            }
        }

        Text(
            text = "${compactNumber(summary.totalVotes)} ${tr("votes")}",
            fontSize = 11.5.sp,
            color = p.textTertiary,
            fontWeight = FontWeight.Medium,
        )
    }
}
