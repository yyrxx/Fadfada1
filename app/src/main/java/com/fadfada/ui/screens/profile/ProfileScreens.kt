
package com.fadfada.ui.screens.profile

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.isArabic
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.AppValidators
import com.fadfada.core.utils.compactNumber
import com.fadfada.core.utils.fullDate
import com.fadfada.data.AuthRepo
import com.fadfada.data.InteractionCache
import com.fadfada.data.Post
import com.fadfada.data.PostRepo
import com.fadfada.data.Profile
import com.fadfada.data.ProfileRepo
import com.fadfada.data.SocialRepo
import com.fadfada.data.StorageRepo
import com.fadfada.data.SupabaseClient
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.AppTextField
import com.fadfada.ui.components.CategoryChips
import com.fadfada.ui.components.CircleGlassButton
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.PostCard
import com.fadfada.ui.components.PrimaryButton
import com.fadfada.ui.components.ReportSheet
import com.fadfada.ui.components.UserActionsSheet
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun ProfileScreen(
    userId: String?,
    isMe: Boolean,
    isAdmin: Boolean,
    bottomPadding: PaddingValues = PaddingValues(bottom = 110.dp),
    onBack: (() -> Unit)? = null,
    onOpenSettings: () -> Unit = {},
    onOpenEditProfile: () -> Unit = {},
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenFollowList: (userId: String, showFollowers: Boolean) -> Unit,
    onCreatePost: () -> Unit = {},
    onOpenChat: (otherUserId: String, displayName: String, username: String, avatarUrl: String?) -> Unit = { _, _, _, _ -> },
) {
    if (!isMe && onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    val targetId = if (isMe) SupabaseClient.currentUserId else userId
    var profile by remember(targetId) { mutableStateOf<Profile?>(null) }
    var posts by remember(targetId) { mutableStateOf<List<Post>>(emptyList()) }
    var savedPosts by remember(targetId) { mutableStateOf<List<Post>>(emptyList()) }
    // 0 = My posts, 1 = Saved posts (for isMe only)
    var profileTab by remember(targetId) { mutableIntStateOf(0) }
    var savedLoading by remember(targetId) { mutableStateOf(false) }
    var savedError by remember(targetId) { mutableStateOf<Throwable?>(null) }
    var isFollowing by remember(targetId) { mutableStateOf(false) }
    var followStatus by remember(targetId) { mutableStateOf("none") }
    var targetFollowsMe by remember(targetId) { mutableStateOf(false) }
    var isBlocked by remember(targetId) { mutableStateOf(false) }
    var loading by remember(targetId) { mutableStateOf(true) }
    var error by remember(targetId) { mutableStateOf<Throwable?>(null) }
    var showUserActions by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    suspend fun loadPosts(uid: String) {
        val loaded = if (isMe) {
            val regular = PostRepo.feed(authorId = uid, limit = 40)
            val anon = try {
                PostRepo.myAnonymousPosts(40)
            } catch (_: Throwable) {
                emptyList()
            }
            (regular + anon).distinctBy { it.id }.sortedByDescending { it.createdAtMillis }
        } else {
            PostRepo.feed(authorId = uid, limit = 40)
        }
        InteractionCache.prime(loaded.map { it.id })
        posts = loaded
    }

    suspend fun loadSaved() {
        if (!isMe) return
        savedLoading = true
        savedError = null
        try {
            val s = PostRepo.savedPosts(40)
            InteractionCache.saved.addAll(s.map { it.id })
            InteractionCache.prime(s.map { it.id })
            savedPosts = s
        } catch (e: Throwable) {
            savedError = e
        } finally {
            savedLoading = false
        }
    }

    suspend fun loadAll() {
        val uid = targetId ?: return
        loading = true
        error = null
        try {
            val p = ProfileRepo.byId(uid)
            profile = p
            if (!isMe && p != null) {
                isFollowing = SocialRepo.isFollowing(uid)
                followStatus = SocialRepo.followRequestStatus(uid)
                targetFollowsMe = ProfileRepo.followerIds(SupabaseClient.currentUserId ?: "").contains(uid)
                isBlocked = SocialRepo.isBlocked(uid)
            }
            loadPosts(uid)
            if (isMe && profileTab == 1) {
                loadSaved()
            }
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(targetId) { loadAll() }
    LaunchedEffect(profileTab) {
        if (isMe && profileTab == 1) {
            loadSaved()
        }
    }

    val p = profile
    val canMessage = p != null && (!p.isPrivate || isFollowing) && when (p.messagePrivacy) {
        "followers" -> isFollowing
        "following" -> targetFollowsMe
        else -> true
    }
    if (showUserActions && p != null) {
        UserActionsSheet(
            username = p.username,
            isBlocked = isBlocked,
            onDismiss = { showUserActions = false },
            onToggleBlock = {
                showUserActions = false
                scope.launch {
                    try {
                        if (isBlocked) {
                            SocialRepo.unblock(p.id)
                            isBlocked = false
                        } else {
                            SocialRepo.block(p.id)
                            isBlocked = true
                            isFollowing = false
                        }
                        Toast.makeText(context, t("done"), Toast.LENGTH_SHORT).show()
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onReport = {
                showUserActions = false
                showReport = true
            },
        )
    }

    if (showReport && p != null) {
        ReportSheet(
            onDismiss = { showReport = false },
            onSelectReason = { reason ->
                showReport = false
                scope.launch {
                    try {
                        SocialRepo.report(targetType = "user", targetId = p.id, reason = reason)
                        Toast.makeText(context, t("reportSent"), Toast.LENGTH_SHORT).show()
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier.fillMaxSize().let {
                if (!isMe) it.safeDrawingPadding() else it.statusBarsPadding()
            },
        ) {
            when {
                loading -> LoadingState()
                error != null -> ErrorStateView(
                    error = error!!,
                    onRetry = { scope.launch { loadAll() } },
                )
                p == null -> EmptyState(title = tr("empty"), icon = AppIcons.Profile)
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            bottom = bottomPadding.calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "profile_header") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .background(AppColors.BrandWideBrush),
                                ) {
                                    if (!p.coverUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = p.coverUrl,
                                            contentDescription = p.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Black.copy(alpha = 0.22f),
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.42f),
                                                    ),
                                                ),
                                            ),
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (onBack != null) {
                                            CircleGlassButton(
                                                icon = AppIcons.Back,
                                                contentDescription = tr("back"),
                                                onClick = { onBack() },
                                            )
                                        }

                                        Spacer(Modifier.weight(1f))

                                        if (isMe) {
                                            CircleGlassButton(
                                                icon = AppIcons.Settings,
                                                contentDescription = tr("settings"),
                                                onClick = onOpenSettings,
                                                modifier = Modifier.testTag("profile_settings_button"),
                                            )
                                        } else {
                                            CircleGlassButton(
                                                icon = AppIcons.MoreVert,
                                                contentDescription = tr("report"),
                                                onClick = { showUserActions = true },
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .offset(y = (-28).dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.background)
                                                .padding(4.dp),
                                        ) {
                                            AppAvatar(
                                                url = p.avatarUrl,
                                                name = p.displayName.ifBlank { p.username },
                                                size = 76.dp,
                                            )
                                        }

                                        Spacer(Modifier.weight(1f))

                                        if (isMe) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        pal.glassFillElevated,
                                                        RoundedCornerShape(16.dp),
                                                    )
                                                    .border(
                                                        1.dp,
                                                        pal.glassBorderBrush,
                                                        RoundedCornerShape(16.dp),
                                                    )
                                                    .clickable(onClick = onOpenEditProfile)
                                                    .padding(horizontal = 16.dp)
                                                    .testTag("edit_profile_button"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        AppIcons.Edit,
                                                        contentDescription = null,
                                                        tint = pal.textPrimary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        tr("editProfile"),
                                                        color = pal.textPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                    )
                                                }
                                            }
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                if (!p.isPrivate || isFollowing) {
                                                    CircleGlassButton(
                                                        icon = AppIcons.Messages,
                                                        contentDescription = tr("messages"),
                                                        visualSize = 44.dp,
                                                        onClick = {
                                                            onOpenChat(
                                                                p.id,
                                                                p.displayName.ifBlank { p.username },
                                                                p.username,
                                                                p.avatarUrl,
                                                            )
                                                        },
                                                        modifier = Modifier.testTag("profile_message_button"),
                                                    )
                                                }

                                                PrimaryButton(
                                                    enabled = followStatus != "pending",
                                                    label = when {
                                                        isFollowing -> tr("unfollow")
                                                        followStatus == "pending" -> if (ar) "تم إرسال الطلب" else "Requested"
                                                        else -> tr("follow")
                                                    },
                                                    expand = false,
                                                    height = 44.dp,
                                                    onClick = {
                                                        scope.launch {
                                                            try {
                                                                if (isFollowing) {
                                                                    SocialRepo.unfollow(p.id)
                                                                    isFollowing = false
                                                                    profile = p.copy(
                                                                        followersCount = (p.followersCount - 1).coerceAtLeast(0),
                                                                    )
                                                                } else if (followStatus != "pending") {
                                                                    val result = SocialRepo.follow(p.id)
                                                                    if (result == "pending") {
                                                                        followStatus = "pending"
                                                                    } else {
                                                                        isFollowing = true
                                                                        followStatus = "following"
                                                                        profile = p.copy(
                                                                            followersCount = p.followersCount + 1,
                                                                        )
                                                                    }
                                                                }
                                                            } catch (e: Throwable) {
                                                                Toast.makeText(
                                                                    context,
                                                                    describeError(e, t),
                                                                    Toast.LENGTH_SHORT,
                                                                ).show()
                                                            }
                                                        }
                                                    },
                                                    testTag = "follow_user_button",
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.offset(y = (-18).dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = p.displayName.ifBlank { p.username },
                                                color = pal.textPrimary,
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.Black,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                AppIcons.Verified,
                                                contentDescription = null,
                                                tint = AppColors.Blue,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }

                                        Text(
                                            text = "@${p.username}",
                                            fontSize = 13.sp,
                                            color = pal.textSecondary,
                                        )

                                        if (p.bio.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                p.bio,
                                                color = pal.textPrimary,
                                                fontSize = 13.5.sp,
                                                lineHeight = 20.sp,
                                            )
                                        }

                                        Spacer(Modifier.height(8.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                AppIcons.Calendar,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = pal.textTertiary,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "${tr("joinDate")} ${fullDate(p.createdAtMillis)}",
                                                fontSize = 11.5.sp,
                                                color = pal.textTertiary,
                                            )
                                        }

                                        Spacer(Modifier.height(14.dp))

                                        GlassCard(
                                            radius = 22.dp,
                                            elevated = true,
                                            padding = PaddingValues(
                                                vertical = 14.dp,
                                                horizontal = 8.dp,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                StatTile(
                                                    value = compactNumber(p.postsCount),
                                                    label = tr("posts"),
                                                    modifier = Modifier.weight(1f),
                                                )

                                                Box(
                                                    Modifier
                                                        .width(1.dp)
                                                        .height(28.dp)
                                                        .background(pal.hairline),
                                                )

                                                StatTile(
                                                    value = if (isMe || p.showFollowers) {
                                                        compactNumber(p.followersCount)
                                                    } else {
                                                        "—"
                                                    },
                                                    label = tr("followers"),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .let {
                                                            if (isMe || p.showFollowers) {
                                                                it.clickable {
                                                                    onOpenFollowList(p.id, true)
                                                                }
                                                            } else {
                                                                it
                                                            }
                                                        },
                                                )

                                                Box(
                                                    Modifier
                                                        .width(1.dp)
                                                        .height(28.dp)
                                                        .background(pal.hairline),
                                                )

                                                StatTile(
                                                    value = if (isMe || p.showFollowing) {
                                                        compactNumber(p.followingCount)
                                                    } else {
                                                        "—"
                                                    },
                                                    label = tr("following"),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .let {
                                                            if (isMe || p.showFollowing) {
                                                                it.clickable {
                                                                    onOpenFollowList(p.id, false)
                                                                }
                                                            } else {
                                                                it
                                                            }
                                                        },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isMe) {
                            item(key = "profile_tabs") {
                                CategoryChips(
                                    labels = listOf(tr("myPosts"), tr("savedPosts")),
                                    selected = profileTab,
                                    onSelect = { profileTab = it },
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        }

                        if (isMe && profileTab == 1) {
                            when {
                                savedLoading -> item(key = "saved_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp),
                                    ) {
                                        LoadingState()
                                    }
                                }

                                savedError != null -> item(key = "saved_error") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp),
                                    ) {
                                        ErrorStateView(
                                            error = savedError!!,
                                            onRetry = { scope.launch { loadSaved() } },
                                        )
                                    }
                                }

                                savedPosts.isEmpty() -> item(key = "saved_empty") {
                                    EmptyState(
                                        title = tr("noSavedPostsYet"),
                                        icon = AppIcons.Bookmark,
                                    )
                                }

                                else -> items(savedPosts, key = { "saved_${it.id}" }) { post ->
                                    PostCard(
                                        post = post,
                                        canManage = isAdmin || post.authorId == SupabaseClient.currentUserId,
                                        onOpenDetails = { onOpenPost(post.id) },
                                        onOpenProfile = onOpenProfile,
                                        onDeleted = {
                                            savedPosts = savedPosts.filterNot { it.id == post.id }
                                            posts = posts.filterNot { it.id == post.id }
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    )
                                }
                            }
                        } else if (posts.isEmpty()) {
                            item(key = "profile_posts_empty") {
                                EmptyState(
                                    title = tr("noPostsYet"),
                                    icon = AppIcons.Inbox,
                                )
                            }
                        } else {
                            items(posts, key = { it.id }) { post ->
                                PostCard(
                                    post = post,
                                    canManage = isAdmin || isMe,
                                    onOpenDetails = { onOpenPost(post.id) },
                                    onOpenProfile = onOpenProfile,
                                    onDeleted = {
                                        posts = posts.filterNot { it.id == post.id }
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isMe) {
        content()
    } else {
        AppBackdrop { content() }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val pal = LocalFadfadaPalette.current
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            color = pal.textPrimary,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
        )
        Text(
            label,
            fontSize = 11.5.sp,
            color = pal.textSecondary,
        )
    }
}

@Composable
fun EditProfileScreen(
    initialProfile: Profile,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var displayName by remember { mutableStateOf(initialProfile.displayName) }
    var username by remember { mutableStateOf(initialProfile.username) }
    var bio by remember { mutableStateOf(initialProfile.bio) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var usernameError by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) avatarUri = uri
    }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) coverUri = uri
    }

    fun save() {
        val cleanUser = username.trim()
        val uErr = AppValidators.username(cleanUser, t)
        if (uErr != null) {
            usernameError = uErr
            return
        }

        usernameError = null
        busy = true
        scope.launch {
            try {
                if (!cleanUser.equals(initialProfile.username, ignoreCase = true) &&
                    !AuthRepo.isUsernameFree(cleanUser)
                ) {
                    usernameError = t("usernameTaken")
                    return@launch
                }

                val newAvatarUrl = avatarUri?.let {
                    StorageRepo.uploadUri(context, it, "avatars")
                }
                val newCoverUrl = coverUri?.let {
                    StorageRepo.uploadUri(context, it, "covers")
                }

                val patch = buildJsonObject {
                    put("display_name", displayName.trim().ifBlank { cleanUser })
                    put("username", cleanUser)
                    put("bio", bio.trim())
                    if (newAvatarUrl != null) put("avatar_url", newAvatarUrl)
                    if (newCoverUrl != null) put("cover_url", newCoverUrl)
                }

                ProfileRepo.update(patch)
                Toast.makeText(context, t("done"), Toast.LENGTH_SHORT).show()
                onSaved()
            } catch (e: Throwable) {
                Toast.makeText(
                    context,
                    describeError(e, t),
                    Toast.LENGTH_SHORT,
                ).show()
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
                title = tr("editProfile"),
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(AppColors.BrandWideBrush)
                        .clickable {
                            coverPicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val coverModel: Any? = coverUri ?: initialProfile.coverUrl
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = tr("tapToChange"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.CameraPlus,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tr("tapToChange"),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    ),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarUri != null) {
                            AsyncImage(
                                model = avatarUri,
                                contentDescription = tr("tapToChange"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            AppAvatar(
                                url = initialProfile.avatarUrl,
                                name = displayName.ifBlank { username },
                                size = 72.dp,
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Text(
                        text = tr("tapToChange"),
                        fontSize = 13.sp,
                        color = AppColors.Violet,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    ),
                                )
                            }
                            .padding(vertical = 8.dp),
                    )
                }

                Spacer(Modifier.height(18.dp))

                AppTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = tr("displayName"),
                )

                Spacer(Modifier.height(14.dp))

                AppTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        if (usernameError != null) usernameError = null
                    },
                    label = tr("username"),
                    error = usernameError,
                )

                Spacer(Modifier.height(14.dp))

                AppTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = tr("bio"),
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                )

                Spacer(Modifier.height(22.dp))

                PrimaryButton(
                    label = tr("saveChanges"),
                    loading = busy,
                    onClick = ::save,
                    testTag = "save_profile_button",
                )
            }
        }
    }
}

@Composable
fun FollowListScreen(
    userId: String,
    showFollowers: Boolean,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    var profiles by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load() {
        loading = true
        error = null
        try {
            val ids = if (showFollowers) {
                ProfileRepo.followerIds(userId)
            } else {
                ProfileRepo.followingIdsOf(userId)
            }
            val map = ProfileRepo.byIds(ids)
            profiles = ids.mapNotNull { map[it] }
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(userId, showFollowers) { load() }

    AppBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            val pal = LocalFadfadaPalette.current

            AppScreenHeader(
                title = tr(if (showFollowers) "followers" else "following"),
                onBack = onBack,
            )

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))

                error != null -> ErrorStateView(
                    error = error!!,
                    onRetry = { scope.launch { load() } },
                    modifier = Modifier.weight(1f),
                )

                profiles.isEmpty() -> EmptyState(
                    title = tr("empty"),
                    icon = AppIcons.Profile,
                    modifier = Modifier.weight(1f),
                )

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(profiles, key = { it.id }) { u ->
                            GlassCard(
                                radius = 20.dp,
                                padding = PaddingValues(12.dp),
                                onClick = { onOpenProfile(u.id) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    AppAvatar(
                                        url = u.avatarUrl,
                                        name = u.displayName.ifBlank { u.username },
                                        size = 46.dp,
                                    )

                                    Spacer(Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            u.displayName.ifBlank { u.username },
                                            color = pal.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                        )
                                        Text(
                                            "@${u.username}",
                                            fontSize = 11.5.sp,
                                            color = pal.textSecondary,
                                        )
                                    }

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
                }
            }
        }
    }
}
