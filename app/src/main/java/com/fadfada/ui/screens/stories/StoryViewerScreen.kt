package com.fadfada.ui.screens.stories

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.isArabic
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.timeAgo
import com.fadfada.data.Story
import com.fadfada.data.StoryRepo
import com.fadfada.data.StoryViewer
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.ConfirmDialog
import com.fadfada.ui.components.MediaBlock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val reactionEmojis = listOf("❤️", "🔥", "😂", "😮", "😢", "👏")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerScreen(
    stories: List<Story>,
    isMine: Boolean,
    onDeleted: () -> Unit,
    onOpenProfile: (String) -> Unit = {},
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    if (stories.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var index by remember { mutableIntStateOf(0) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var viewers by remember { mutableStateOf<List<StoryViewer>>(emptyList()) }
    var viewersLoading by remember { mutableStateOf(false) }
    var myReaction by remember { mutableStateOf<String?>(null) }
    var burstEmoji by remember { mutableStateOf<String?>(null) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val safeIndex = index.coerceIn(0, stories.lastIndex)
    val story = stories[safeIndex]
    val paused = showViewersSheet || showConfirmDelete

    fun openViewers() {
        if (!isMine) return
        showViewersSheet = true
        viewersLoading = true
        scope.launch {
            try {
                viewers = StoryRepo.viewers(story.id)
            } catch (e: Throwable) {
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
            } finally {
                viewersLoading = false
            }
        }
    }

    LaunchedEffect(safeIndex, story.id) {
        viewers = emptyList()
        myReaction = null
        if (!isMine) {
            try {
                StoryRepo.markViewed(story.id)
            } catch (_: Throwable) {
            }
            myReaction = StoryRepo.myReaction(story.id)
        } else {
            try {
                viewers = StoryRepo.viewers(story.id)
            } catch (_: Throwable) {
            }
        }
    }

    // Auto-advance timer (paused while viewers sheet or delete dialog is open; longer for videos)
    LaunchedEffect(safeIndex, story.id, paused) {
        if (paused) return@LaunchedEffect
        val durationMs = if (story.isVideo) 15_000L else 6_000L
        delay(durationMs)
        if (safeIndex >= stories.lastIndex) {
            onClose()
        } else {
            index = safeIndex + 1
        }
    }

    LaunchedEffect(burstEmoji) {
        if (burstEmoji != null) {
            delay(850)
            burstEmoji = null
        }
    }

    if (showConfirmDelete) {
        ConfirmDialog(
            title = tr("deleteStory"),
            destructive = true,
            onDismiss = { showConfirmDelete = false },
            onConfirm = {
                showConfirmDelete = false
                scope.launch {
                    try {
                        StoryRepo.delete(story.id)
                        onDeleted()
                        onClose()
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showViewersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showViewersSheet = false },
            containerColor = pal.sheetSurface,
            contentColor = pal.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 460.dp)
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.Eye, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${tr("storyViewersTitle")} (${maxOf(story.viewCount, viewers.size)})",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                    )
                }

                when {
                    viewersLoading -> Box(
                        modifier = Modifier.fillMaxWidth().padding(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = AppColors.Violet, strokeWidth = 2.4.dp, modifier = Modifier.size(26.dp))
                    }
                    viewers.isEmpty() -> Box(
                        modifier = Modifier.fillMaxWidth().padding(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr("noViewersYet"), color = pal.textSecondary, fontSize = 13.5.sp)
                    }
                    else -> LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(viewers, key = { it.userId }) { v ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(pal.glassFillMuted)
                                    .border(1.dp, pal.hairline, RoundedCornerShape(16.dp))
                                    .clickable {
                                        showViewersSheet = false
                                        onClose()
                                        onOpenProfile(v.userId)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppAvatar(url = v.avatarUrl, name = v.displayName.ifBlank { v.username }, size = 42.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.displayName.ifBlank { v.username }, color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        text = "@${v.username} · ${timeAgo(v.viewedAtMillis, ar)}",
                                        fontSize = 11.5.sp,
                                        color = pal.textSecondary,
                                    )
                                }
                                if (!v.reaction.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(pal.accentSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(v.reaction, fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isMine, safeIndex) {
                if (isMine) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dragAccum += dragAmount
                        },
                        onDragEnd = {
                            if (dragAccum < -90f) {
                                openViewers()
                            } else if (dragAccum > 160f) {
                                onClose()
                            }
                            dragAccum = 0f
                        },
                    )
                }
            },
    ) {
        // Story Media (uses TextureView + video frame thumbnail while loading, auto-plays without blocking taps!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(safeIndex) {
                    detectTapGestures { offset ->
                        if (offset.x < size.width / 2f) {
                            if (safeIndex == 0) onClose() else index = safeIndex - 1
                        } else {
                            if (safeIndex >= stories.lastIndex) onClose() else index = safeIndex + 1
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            MediaBlock(
                url = story.mediaUrl,
                isVideo = story.isVideo,
                aspectRatio = 9f / 16f,
                radius = 0.dp,
                contentScale = ContentScale.Fit,
                autoPlayVideo = true,
                showController = false,
                paused = paused,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Reaction pop burst animation
        AnimatedVisibility(
            visible = burstEmoji != null,
            enter = fadeIn() + scaleIn(initialScale = 0.4f),
            exit = fadeOut() + scaleOut(targetScale = 1.6f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Text(text = burstEmoji.orEmpty(), fontSize = 86.sp)
        }

        // Top & bottom subtle gradients for readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))),
        )

        // Overlay UI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                stories.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (i <= safeIndex) Color.White else Color.White.copy(alpha = 0.25f)),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppAvatar(
                    url = if (isMine) null else story.authorAvatarUrl,
                    name = if (isMine) tr("yourStory") else story.authorDisplayName.ifBlank { story.authorUsername },
                    size = 36.dp,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMine) tr("yourStory") else story.authorDisplayName.ifBlank { story.authorUsername },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    )
                    Text(
                        text = timeAgo(story.createdAtMillis, ar),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                    )
                }
                if (isMine) {
                    IconButton(onClick = { showConfirmDelete = true }) {
                        Icon(AppIcons.Trash, contentDescription = tr("deleteStory"), tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(AppIcons.Close, contentDescription = tr("back"), tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
            ) {
                if (story.caption.isNotBlank()) {
                    Text(
                        text = story.caption,
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }

                if (isMine) {
                    val count = maxOf(story.viewCount, viewers.size)
                    val reactionsCount = viewers.count { !it.reaction.isNullOrBlank() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                            .clickable { openViewers() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("story_views_button"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Eye, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (reactionsCount > 0) {
                                "$count ${tr("storyViews")} · $reactionsCount ❤️"
                            } else {
                                "$count ${tr("storyViews")}"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            AppIcons.ChevronUp,
                            contentDescription = tr("swipeUpForViews"),
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    // Quick emoji reaction bar for viewers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        reactionEmojis.forEach { emoji ->
                            val selected = myReaction == emoji
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .let {
                                        if (selected) it.background(AppColors.Violet.copy(alpha = 0.45f), CircleShape)
                                        else it
                                    }
                                    .clickable {
                                        myReaction = emoji
                                        burstEmoji = emoji
                                        scope.launch {
                                            try {
                                                StoryRepo.react(story.id, emoji)
                                                Toast.makeText(context, t("reactionSent"), Toast.LENGTH_SHORT).show()
                                            } catch (e: Throwable) {
                                                val msg = e.message.orEmpty()
                                                if (msg.contains("story_reactions", ignoreCase = true) || msg.contains("PGRST205")) {
                                                    Toast.makeText(context, t("storyReactionSetupHint"), Toast.LENGTH_LONG).show()
                                                } else {
                                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(emoji, fontSize = if (selected) 24.sp else 21.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
