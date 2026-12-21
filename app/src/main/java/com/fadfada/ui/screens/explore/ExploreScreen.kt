package com.fadfada.ui.screens.explore

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.compactNumber
import com.fadfada.data.GroupModel
import com.fadfada.data.GroupRepo
import com.fadfada.data.InteractionCache
import com.fadfada.data.Post
import com.fadfada.data.PostRepo
import com.fadfada.data.Profile
import com.fadfada.data.ProfileRepo
import com.fadfada.data.SocialRepo
import com.fadfada.data.SupabaseClient
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.CategoryChips
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.PostCard
import com.fadfada.ui.components.SectionTitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    isAdmin: Boolean,
    bottomPadding: PaddingValues = PaddingValues(bottom = 110.dp),
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
) {
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var query by remember { mutableStateOf("") }
    // 0 = Trending/All, 1 = Posts, 2 = People, 3 = Groups
    var tab by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var suggestedUsers by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var groups by remember { mutableStateOf<List<GroupModel>>(emptyList()) }
    var extractedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    val followingSet = remember { mutableStateListOf<String>() }

    val defaultInterests = remember(lang) {
        if (lang == "ar") {
            listOf("فضفضة", "خواطر", "تقنية", "كتب", "موسيقى", "رياضة", "قصص")
        } else {
            listOf("thoughts", "tech", "books", "music", "sports", "stories", "life")
        }
    }

    suspend fun loadExplore(term: String, activeTab: Int, isRefresh: Boolean = false) {
        if (isRefresh) refreshing = true else loading = true
        error = null
        try {
            val fIds = try { SocialRepo.followingIds() } catch (_: Throwable) { emptyList() }
            followingSet.clear()
            followingSet.addAll(fIds)

            if (term.isEmpty()) {
                when (activeTab) {
                    0 -> {
                        val trPosts = PostRepo.trending(24)
                        val trGroups = GroupRepo.discover(limit = 6)
                        val sugUsers = try { ProfileRepo.suggestions(12) } catch (_: Throwable) { emptyList() }
                        InteractionCache.prime(trPosts.map { it.id })
                        posts = trPosts
                        groups = trGroups
                        suggestedUsers = sugUsers
                        val hashRegex = Regex("#([\\p{L}\\p{N}_]{2,30})")
                        extractedTags = trPosts
                            .flatMap { p -> hashRegex.findAll(p.content).map { it.groupValues[1] } }
                            .groupingBy { it }
                            .eachCount()
                            .entries
                            .sortedByDescending { it.value }
                            .map { it.key }
                            .take(10)
                    }
                    1 -> {
                        val trPosts = PostRepo.trending(30)
                        InteractionCache.prime(trPosts.map { it.id })
                        posts = trPosts
                    }
                    2 -> {
                        users = ProfileRepo.search("", limit = 30)
                    }
                    else -> {
                        groups = GroupRepo.discover(limit = 30)
                    }
                }
            } else {
                when (activeTab) {
                    0, 1 -> {
                        val res = PostRepo.search(term)
                        InteractionCache.prime(res.map { it.id })
                        posts = res
                        if (activeTab == 0) {
                            users = ProfileRepo.search(term, limit = 10)
                            groups = GroupRepo.discover(q = term, limit = 10)
                        }
                    }
                    2 -> users = ProfileRepo.search(term, limit = 30)
                    else -> groups = GroupRepo.discover(q = term, limit = 30)
                }
            }
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(tab) {
        loadExplore(query.trim(), tab)
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        delay(320)
        loadExplore(trimmed, tab)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        AppScreenHeader(
            title = tr("explore"),
            leading = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(AppColors.BrandWideBrush)
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Trending, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
            },
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .testTag("explore_search_input"),
            placeholder = {
                Text(
                    tr("searchHint"),
                    fontSize = 13.5.sp,
                    color = pal.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(AppIcons.Search, contentDescription = tr("explore"), modifier = Modifier.size(19.dp))
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(AppIcons.Close, contentDescription = tr("cancel"), modifier = Modifier.size(18.dp))
                    }
                }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                focusManager.clearFocus()
                scope.launch { loadExplore(query.trim(), tab) }
            }),
            shape = RoundedCornerShape(18.dp),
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

        Spacer(Modifier.height(10.dp))

        CategoryChips(
            labels = listOf(tr("discoverAll"), tr("searchPosts"), tr("discoverPeople"), tr("searchGroups")),
            selected = tab,
            onSelect = { tab = it },
        )
        Spacer(Modifier.height(8.dp))

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { scope.launch { loadExplore(query.trim(), tab, isRefresh = true) } },
            modifier = Modifier.weight(1f),
        ) {
            when {
                loading -> LoadingState()
                error != null -> ErrorStateView(
                    error = error!!,
                    onRetry = { scope.launch { loadExplore(query.trim(), tab) } },
                )
                tab == 0 -> {
                    val trimmed = query.trim()
                    val tagsToShow = (extractedTags + defaultInterests).distinct().take(12)
                    val hasAny = posts.isNotEmpty() || groups.isNotEmpty() || suggestedUsers.isNotEmpty() ||
                        (trimmed.isNotEmpty() && users.isNotEmpty()) || trimmed.isEmpty()
                    if (!hasAny) {
                        EmptyState(
                            title = if (trimmed.isEmpty()) tr("empty") else tr("noResults"),
                            icon = AppIcons.Search,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 4.dp,
                                bottom = bottomPadding.calculateBottomPadding(),
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (trimmed.isEmpty() && tagsToShow.isNotEmpty()) {
                                item(key = "exp_tags_section") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        SectionTitle(tr("tagsAndInterests"))
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(vertical = 2.dp),
                                        ) {
                                            items(tagsToShow, key = { "tag_$it" }) { tag ->
                                                Row(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .height(38.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(pal.chipInactiveBg)
                                                        .border(1.dp, pal.hairline, RoundedCornerShape(14.dp))
                                                        .clickable { query = tag }
                                                        .padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        AppIcons.Tag,
                                                        contentDescription = null,
                                                        tint = pal.accentOnTint,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = tag,
                                                        color = pal.textPrimary,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (trimmed.isEmpty() && suggestedUsers.isNotEmpty()) {
                                item(key = "exp_suggested_users") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        SectionTitle(tr("suggestedUsers"))
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            contentPadding = PaddingValues(vertical = 2.dp),
                                        ) {
                                            items(suggestedUsers, key = { "sug_${it.id}" }) { u ->
                                                val isFollowing = followingSet.contains(u.id)
                                                ExploreSuggestedUserCard(
                                                    user = u,
                                                    isFollowing = isFollowing,
                                                    onOpenProfile = { onOpenProfile(u.id) },
                                                    onToggleFollow = {
                                                        val next = !followingSet.contains(u.id)
                                                        if (next) followingSet.add(u.id) else followingSet.remove(u.id)
                                                        scope.launch {
                                                            try {
                                                                if (next) SocialRepo.follow(u.id) else SocialRepo.unfollow(u.id)
                                                            } catch (e: Throwable) {
                                                                if (next) followingSet.remove(u.id) else followingSet.add(u.id)
                                                                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (trimmed.isNotEmpty() && users.isNotEmpty()) {
                                item(key = "exp_users_title") { SectionTitle(tr("searchUsers")) }
                                items(users, key = { "u_${it.id}" }) { u ->
                                    ExploreUserRow(
                                        user = u,
                                        isFollowing = followingSet.contains(u.id),
                                        onOpenProfile = { onOpenProfile(u.id) },
                                        onToggleFollow = {
                                            val next = !followingSet.contains(u.id)
                                            if (next) followingSet.add(u.id) else followingSet.remove(u.id)
                                            scope.launch {
                                                try {
                                                    if (next) SocialRepo.follow(u.id) else SocialRepo.unfollow(u.id)
                                                } catch (e: Throwable) {
                                                    if (next) followingSet.remove(u.id) else followingSet.add(u.id)
                                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                            if (groups.isNotEmpty()) {
                                item(key = "exp_groups_title") {
                                    SectionTitle(if (trimmed.isEmpty()) tr("suggestedGroups") else tr("searchGroups"))
                                }
                                items(groups, key = { "g_${it.id}" }) { g ->
                                    GroupTile(group = g, onClick = { onOpenGroup(g.id) })
                                }
                            }
                            if (posts.isNotEmpty()) {
                                item(key = "exp_posts_title") {
                                    SectionTitle(if (trimmed.isEmpty()) tr("trendingPosts") else tr("searchPosts"))
                                }
                                items(posts, key = { "p_${it.id}" }) { p ->
                                    PostCard(
                                        post = p,
                                        compact = true,
                                        canManage = isAdmin,
                                        onOpenDetails = { onOpenPost(p.id) },
                                        onOpenProfile = onOpenProfile,
                                        onDeleted = { posts = posts.filterNot { it.id == p.id } },
                                    )
                                }
                            }
                        }
                    }
                }
                tab == 1 -> {
                    if (posts.isEmpty()) {
                        EmptyState(title = tr("noResults"), icon = AppIcons.Search)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 4.dp,
                                bottom = bottomPadding.calculateBottomPadding(),
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(posts, key = { it.id }) { p ->
                                PostCard(
                                    post = p,
                                    compact = true,
                                    canManage = isAdmin,
                                    onOpenDetails = { onOpenPost(p.id) },
                                    onOpenProfile = onOpenProfile,
                                    onDeleted = { posts = posts.filterNot { it.id == p.id } },
                                )
                            }
                        }
                    }
                }
                tab == 2 -> {
                    if (users.isEmpty()) {
                        EmptyState(title = tr("noResults"), icon = AppIcons.Groups)
                    } else {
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
                            items(users, key = { it.id }) { u ->
                                ExploreUserRow(
                                    user = u,
                                    isFollowing = followingSet.contains(u.id),
                                    onOpenProfile = { onOpenProfile(u.id) },
                                    onToggleFollow = {
                                        val next = !followingSet.contains(u.id)
                                        if (next) followingSet.add(u.id) else followingSet.remove(u.id)
                                        scope.launch {
                                            try {
                                                if (next) SocialRepo.follow(u.id) else SocialRepo.unfollow(u.id)
                                            } catch (e: Throwable) {
                                                if (next) followingSet.remove(u.id) else followingSet.add(u.id)
                                                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                else -> {
                    if (groups.isEmpty()) {
                        EmptyState(title = tr("noResults"), icon = AppIcons.Groups)
                    } else {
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
                            items(groups, key = { it.id }) { g ->
                                GroupTile(group = g, onClick = { onOpenGroup(g.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreUserRow(
    user: Profile,
    isFollowing: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit,
) {
    val pal = LocalFadfadaPalette.current
    val isSelf = user.id == SupabaseClient.currentUserId
    GlassCard(
        radius = 20.dp,
        padding = PaddingValues(12.dp),
        onClick = onOpenProfile,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            AppAvatar(url = user.avatarUrl, name = user.displayName.ifBlank { user.username }, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.displayName.ifBlank { user.username },
                    color = pal.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "@${user.username} · ${compactNumber(user.followersCount)} ${tr("followers")}",
                    fontSize = 11.5.sp,
                    color = pal.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!isSelf) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .let {
                            if (isFollowing) {
                                it
                                    .background(pal.glassFillMuted, RoundedCornerShape(12.dp))
                                    .border(1.dp, pal.hairline, RoundedCornerShape(12.dp))
                            } else {
                                it.background(AppColors.BrandBrush, RoundedCornerShape(12.dp))
                            }
                        }
                        .clickable(onClick = onToggleFollow)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr(if (isFollowing) "unfollow" else "follow"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFollowing) pal.textPrimary else Color.White,
                    )
                }
            } else {
                Icon(
                    AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = pal.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ExploreSuggestedUserCard(
    user: Profile,
    isFollowing: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit,
) {
    val pal = LocalFadfadaPalette.current
    GlassCard(
        modifier = Modifier.width(142.dp),
        radius = 22.dp,
        padding = PaddingValues(14.dp),
        onClick = onOpenProfile,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            AppAvatar(
                url = user.avatarUrl,
                name = user.displayName.ifBlank { user.username },
                size = 54.dp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = user.displayName.ifBlank { user.username },
                color = pal.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "@${user.username}",
                fontSize = 11.sp,
                color = pal.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .let {
                        if (isFollowing) {
                            it
                                .background(pal.glassFillMuted, RoundedCornerShape(12.dp))
                                .border(1.dp, pal.hairline, RoundedCornerShape(12.dp))
                        } else {
                            it.background(AppColors.BrandBrush, RoundedCornerShape(12.dp))
                        }
                    }
                    .clickable(onClick = onToggleFollow),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr(if (isFollowing) "unfollow" else "follow"),
                    fontSize = 11.2.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isFollowing) pal.textPrimary else Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun GroupTile(
    group: GroupModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = LocalFadfadaPalette.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        radius = 20.dp,
        padding = PaddingValues(12.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(AppColors.Violet.copy(alpha = 0.35f), AppColors.Blue.copy(alpha = 0.25f)),
                        ),
                    )
                    .border(1.dp, pal.hairline, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (!group.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = group.avatarUrl,
                        contentDescription = group.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(AppIcons.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.name,
                        color = pal.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (group.isPrivate) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            AppIcons.Lock,
                            contentDescription = tr("privateGroup"),
                            tint = pal.textTertiary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                if (group.description.isNotBlank()) {
                    Text(
                        text = group.description,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp,
                        color = pal.textSecondary,
                    )
                }
                Text(
                    text = "${compactNumber(group.memberCount)} ${tr("members")}",
                    fontSize = 11.sp,
                    color = pal.textTertiary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                AppIcons.ChevronRight,
                contentDescription = null,
                tint = pal.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
