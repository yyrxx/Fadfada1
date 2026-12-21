package com.fadfada.ui.screens.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.data.Profile
import com.fadfada.data.SocialRepo
import com.fadfada.data.Story
import com.fadfada.data.StoryRepo
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppIcons

@Composable
fun StoriesBar(
    me: Profile?,
    refreshSignal: Int,
    onCreateStory: () -> Unit,
    onViewStories: (stories: List<Story>, isMine: Boolean) -> Unit,
) {
    var mine by remember { mutableStateOf<List<Story>>(emptyList()) }
    var followedStories by remember { mutableStateOf<List<Story>>(emptyList()) }

    LaunchedEffect(refreshSignal) {
        try {
            val myStories = StoryRepo.mine()
            val allActive = StoryRepo.active()
            val followingIds = try {
                SocialRepo.followingIds().toSet()
            } catch (_: Throwable) {
                emptySet()
            }
            mine = myStories
            // Show only stories of people you follow right next to your story
            followedStories = allActive
                .filter { it.authorId in followingIds }
                .sortedByDescending { it.createdAtMillis }
        } catch (_: Throwable) {
        }
    }

    val grouped = remember(followedStories) {
        followedStories.groupBy { it.authorId }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // My Story
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(72.dp),
        ) {
            Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                AppAvatar(
                    url = me?.avatarUrl,
                    name = me?.displayName,
                    size = 60.dp,
                    ring = mine.isNotEmpty(),
                    onClick = {
                        if (mine.isEmpty()) onCreateStory()
                        else onViewStories(mine, true)
                    },
                )
                // Anchor 48dp accessible hit area outward so the 22dp badge rests cleanly on the outer rim
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 13.dp, y = 13.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCreateStory)
                        .testTag("story_add_badge"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .shadow(4.dp, CircleShape, spotColor = AppColors.Violet.copy(alpha = 0.5f))
                            .clip(CircleShape)
                            .background(AppColors.BrandBrush)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Plus,
                            contentDescription = tr("addStory"),
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("yourStory"),
                fontSize = 11.sp,
                color = com.fadfada.core.theme.LocalFadfadaPalette.current.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }

        // Followed users' stories right next to yours
        grouped.values.forEach { userStories ->
            val first = userStories.first()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onViewStories(userStories, false) },
            ) {
                Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                    AppAvatar(
                        url = first.authorAvatarUrl,
                        name = first.authorDisplayName.ifBlank { first.authorUsername },
                        size = 60.dp,
                        ring = true,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = first.authorDisplayName.ifBlank { first.authorUsername },
                    fontSize = 11.sp,
                    color = com.fadfada.core.theme.LocalFadfadaPalette.current.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
