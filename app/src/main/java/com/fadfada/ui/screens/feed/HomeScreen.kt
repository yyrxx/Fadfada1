package com.fadfada.ui.screens.feed

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.data.InteractionCache
import com.fadfada.data.Post
import com.fadfada.data.PostRepo
import com.fadfada.data.Profile
import com.fadfada.data.Story
import com.fadfada.ui.components.AppIcons
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.PostCard
import com.fadfada.ui.screens.stories.StoriesBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    me: Profile?,
    feedRefreshSignal: Int,
    storiesRefreshSignal: Int,
    unreadCount: Int,
    unreadMessagesCount: Int,
    bottomPadding: PaddingValues = PaddingValues(bottom = 112.dp),
    onOpenNotifications: () -> Unit,
    onOpenMessages: () -> Unit,
    onCreateStory: () -> Unit,
    onViewStories: (List<Story>, Boolean) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val p = LocalFadfadaPalette.current

    // 0 = Public feed, 1 = Following feed
    var feedTab by remember { mutableIntStateOf(0) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    val listState = rememberLazyListState()
    val pageSize = 12

    suspend fun fetchPage(reset: Boolean) {
        val followingOnly = feedTab == 1
        if (reset) {
            error = null
            if (posts.isEmpty()) loading = true else refreshing = true
        } else {
            if (loadingMore || !hasMore) return
            loadingMore = true
        }
        try {
            val offset = if (reset) 0 else posts.size
            val next = PostRepo.feed(
                offset = offset,
                limit = pageSize,
                followingOnly = followingOnly,
            )
            InteractionCache.prime(next.map { it.id })
            posts = if (reset) next else posts + next
            hasMore = next.size >= pageSize
            error = null
        } catch (e: Throwable) {
            if (reset) error = e
        } finally {
            loading = false
            refreshing = false
            loadingMore = false
        }
    }

    LaunchedEffect(feedRefreshSignal, feedTab) {
        if (feedTab >= 0) {
            posts = emptyList()
            fetchPage(reset = true)
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            posts.isNotEmpty() && lastVisible >= posts.size - 1
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && hasMore && !loading && !loadingMore && error == null) {
            fetchPage(reset = false)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // Brand Header with independent Messages & Notifications glass badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(8.dp, RoundedCornerShape(13.dp), spotColor = AppColors.Violet.copy(alpha = 0.5f))
                    .clip(RoundedCornerShape(13.dp))
                    .background(AppColors.BrandWideBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.BrandMark, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = tr("appName"),
                color = p.textPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.3).sp,
            )
            Spacer(Modifier.weight(1f))

            HeaderBadgeIcon(
                icon = AppIcons.Messages,
                contentDescription = tr("messages"),
                badgeCount = unreadMessagesCount,
                testTag = "home_messages_button",
                onClick = onOpenMessages,
            )
            Spacer(Modifier.width(4.dp))
            HeaderBadgeIcon(
                icon = AppIcons.Bell,
                contentDescription = tr("notifications"),
                badgeCount = unreadCount,
                testTag = "home_notifications_button",
                onClick = onOpenNotifications,
            )
        }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { scope.launch { fetchPage(reset = true) } },
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "stories_bar") {
                    StoriesBar(
                        me = me,
                        refreshSignal = storiesRefreshSignal,
                        onCreateStory = onCreateStory,
                        onViewStories = onViewStories,
                    )
                }

                // Refined segmented tabs: Public / Following
                item(key = "feed_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(p.glassFill, RoundedCornerShape(19.dp))
                            .border(1.dp, p.glassBorderBrush, RoundedCornerShape(19.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val labels = listOf(tr("publicFeed"), tr("followingFeed"))
                        labels.forEachIndexed { idx, label ->
                            val selected = feedTab == idx
                            val textColor by animateColorAsState(
                                targetValue = if (selected) Color.White else p.textSecondary,
                                animationSpec = tween(180),
                                label = "feed_tab_text_$idx",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .let {
                                        if (selected) {
                                            it
                                                .background(AppColors.BrandBrush, RoundedCornerShape(15.dp))
                                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(15.dp))
                                        } else {
                                            it
                                        }
                                    }
                                    .clickable {
                                        if (feedTab != idx) feedTab = idx
                                    }
                                    .testTag(if (idx == 0) "home_tab_public" else "home_tab_following"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.2.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = textColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                when {
                    loading -> item(key = "loading") {
                        Box(modifier = Modifier.fillMaxWidth().height(260.dp)) { LoadingState() }
                    }
                    error != null && posts.isEmpty() -> item(key = "error") {
                        ErrorStateView(error = error!!, onRetry = { scope.launch { fetchPage(reset = true) } })
                    }
                    posts.isEmpty() -> item(key = "empty") {
                        EmptyState(
                            icon = AppIcons.Messages,
                            title = tr("noPostsYet"),
                            subtitle = tr("beFirst"),
                        )
                    }
                    else -> {
                        items(posts, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                modifier = Modifier.padding(horizontal = 14.dp),
                                onOpenDetails = { onOpenPost(post.id) },
                                onOpenProfile = onOpenProfile,
                                onDeleted = { scope.launch { fetchPage(reset = true) } },
                            )
                        }
                        if (loadingMore) {
                            item(key = "loading_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = p.accent,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(22.dp),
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

@Composable
private fun HeaderBadgeIcon(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
) {
    val p = LocalFadfadaPalette.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(41.dp)
                .clip(CircleShape)
                .background(p.glassFillElevated)
                .border(1.dp, p.glassBorderBrush, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = p.textPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .clip(CircleShape)
                    .background(AppColors.Danger)
                    .border(1.5.dp, p.bgTop, CircleShape)
                    .padding(horizontal = if (badgeCount > 9) 4.dp else 0.dp)
                    .size(if (badgeCount > 9) 19.dp else 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (badgeCount > 9) {
                    Text(
                        text = "9+",
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}
