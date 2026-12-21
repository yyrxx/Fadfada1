package com.fadfada.ui.screens.groups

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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.compactNumber
import com.fadfada.data.GroupMember
import com.fadfada.data.GroupModel
import com.fadfada.data.GroupRepo
import com.fadfada.data.InteractionCache
import com.fadfada.data.JoinRequest
import com.fadfada.data.Post
import com.fadfada.data.PostRepo
import com.fadfada.data.StorageRepo
import com.fadfada.data.SupabaseClient
import com.fadfada.data.describeError
import com.fadfada.data.describeErrorDetailed
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.AppTextField
import com.fadfada.ui.components.CategoryChips
import com.fadfada.ui.components.CircleGlassButton
import com.fadfada.ui.components.ConfirmDialog
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.PrimaryButton
import com.fadfada.ui.screens.explore.GroupTile
import kotlinx.coroutines.launch

@Composable
fun GroupsScreen(
    bottomPadding: PaddingValues = PaddingValues(bottom = 110.dp),
    onOpenGroup: (String) -> Unit,
    onCreateGroup: () -> Unit,
    onOpenMembers: (groupId: String, canManage: Boolean) -> Unit = { _, _ -> },
    onOpenRequests: (groupId: String) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    // 0 = My Groups, 1 = Discover, 2 = Manage
    var tab by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var mine by remember { mutableStateOf<List<GroupModel>>(emptyList()) }
    var all by remember { mutableStateOf<List<GroupModel>>(emptyList()) }

    suspend fun load() {
        loading = true
        error = null
        try {
            val m = GroupRepo.mine()
            val a = GroupRepo.discover(limit = 40)
            mine = m
            all = a
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    val managed = remember(mine) { mine.filter { it.isAdmin } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        AppScreenHeader(
            title = tr("groups"),
            leading = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(AppColors.BrandWideBrush)
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.GroupsFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
            },
            actions = {
                CircleGlassButton(
                    icon = AppIcons.Plus,
                    contentDescription = tr("createGroup"),
                    visualSize = 40.dp,
                    onClick = onCreateGroup,
                    modifier = Modifier.testTag("create_group_button"),
                )
            },
        )

        CategoryChips(
            labels = listOf(tr("myGroups"), tr("discoverGroupsTab"), tr("manageGroupsTab")),
            selected = tab,
            onSelect = { tab = it },
        )
        Spacer(Modifier.height(10.dp))

        when {
            loading -> LoadingState(modifier = Modifier.weight(1f))
            error != null -> ErrorStateView(
                error = error!!,
                onRetry = { scope.launch { load() } },
                modifier = Modifier.weight(1f),
            )
            else -> {
                val list = when (tab) {
                    0 -> mine
                    1 -> all
                    else -> managed
                }
                if (list.isEmpty()) {
                    EmptyState(
                        title = if (tab == 2) tr("noManagedGroups") else tr("empty"),
                        icon = if (tab == 2) AppIcons.Shield else AppIcons.Groups,
                        actionLabel = if (tab == 0 || tab == 2) tr("createGroup") else null,
                        onAction = if (tab == 0 || tab == 2) onCreateGroup else null,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 2.dp,
                            bottom = bottomPadding.calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(list, key = { it.id }) { g ->
                            if (tab == 2) {
                                GlassCard(
                                    radius = 20.dp,
                                    padding = PaddingValues(12.dp),
                                    onClick = { onOpenGroup(g.id) },
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(pal.accentSoft),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    AppIcons.Shield,
                                                    contentDescription = null,
                                                    tint = pal.accentOnTint,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = g.name,
                                                    color = pal.textPrimary,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${tr(if (g.myRole == "owner") "owner" else "adminRole")} · ${compactNumber(g.memberCount)} ${tr("members")}",
                                                    fontSize = 11.3.sp,
                                                    color = pal.textSecondary,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .background(pal.glassFillMuted)
                                                    .border(1.dp, pal.hairline, RoundedCornerShape(13.dp))
                                                    .clickable { onOpenMembers(g.id, true) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(tr("members"), color = pal.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            if (g.isPrivate) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .height(40.dp)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(pal.accentSoft)
                                                        .border(1.dp, pal.accentBorder.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                                                        .clickable { onOpenRequests(g.id) },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        tr("joinRequests"),
                                                        color = pal.accentOnTint,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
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
fun CreateGroupScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = uri
    }

    fun submit() {
        val trimmed = name.trim()
        if (trimmed.length < 2) {
            nameError = t("required")
            return
        }
        nameError = null
        busy = true
        scope.launch {
            try {
                val url = avatarUri?.let { StorageRepo.uploadUri(context, it, "groups") }
                val id = GroupRepo.create(
                    name = trimmed,
                    description = desc.trim(),
                    isPrivate = isPrivate,
                    avatarUrl = url,
                )
                onCreated(id)
            } catch (e: Throwable) {
                Toast.makeText(context, describeErrorDetailed(e, t), Toast.LENGTH_LONG).show()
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
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("createGroup"),
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(AppColors.Violet.copy(alpha = 0.28f), AppColors.Blue.copy(alpha = 0.2f)),
                            ),
                        )
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (avatarUri != null) {
                        AsyncImage(
                            model = avatarUri,
                            contentDescription = tr("groupName"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(AppIcons.CameraPlus, contentDescription = tr("addImage"), tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(Modifier.height(18.dp))
                AppTextField(
                    value = name,
                    onValueChange = { name = it.take(60); if (nameError != null) nameError = null },
                    label = tr("groupName"),
                    error = nameError,
                    testTag = "group_name_input",
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = desc,
                    onValueChange = { desc = it.take(400) },
                    label = tr("groupDescription"),
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    testTag = "group_desc_input",
                )
                Spacer(Modifier.height(14.dp))
                GlassCard(radius = 18.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = if (isPrivate) AppIcons.Lock else AppIcons.Globe,
                            contentDescription = null,
                            tint = AppColors.Violet,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(if (isPrivate) "privateGroup" else "publicGroup"),
                                color = pal.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                            )
                        }
                        Switch(
                            checked = isPrivate,
                            onCheckedChange = { isPrivate = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Violet),
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                PrimaryButton(
                    label = tr("createGroup"),
                    loading = busy,
                    onClick = ::submit,
                    testTag = "submit_create_group_button",
                )
            }
        }
    }
}

@Composable
fun GroupDetailScreen(
    groupId: String,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onCreatePostInGroup: (groupId: String, groupName: String) -> Unit,
    onOpenMembers: (groupId: String, canManage: Boolean) -> Unit,
    onOpenRequests: (groupId: String) -> Unit,
    onGroupDeleted: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var group by remember { mutableStateOf<GroupModel?>(null) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showConfirmLeave by remember { mutableStateOf(false) }

    suspend fun load() {
        loading = true
        error = null
        try {
            val g = GroupRepo.byId(groupId)
            val p = if (g != null && (!g.isPrivate || g.isMember || isAdmin)) {
                val loaded = PostRepo.feed(groupId = groupId, limit = 30)
                InteractionCache.prime(loaded.map { it.id })
                loaded
            } else {
                emptyList()
            }
            group = g
            posts = p
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(groupId) { load() }

    if (showConfirmDelete) {
        ConfirmDialog(
            title = tr("deleteGroup"),
            message = tr("deleteConfirm"),
            destructive = true,
            onDismiss = { showConfirmDelete = false },
            onConfirm = {
                showConfirmDelete = false
                scope.launch {
                    try {
                        GroupRepo.delete(groupId)
                        Toast.makeText(context, t("done"), Toast.LENGTH_SHORT).show()
                        onGroupDeleted()
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showConfirmLeave) {
        ConfirmDialog(
            title = tr("leaveGroup"),
            destructive = true,
            onDismiss = { showConfirmLeave = false },
            onConfirm = {
                showConfirmLeave = false
                scope.launch {
                    try {
                        GroupRepo.leave(groupId)
                        load()
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    val g = group
    val pal = LocalFadfadaPalette.current

    AppBackdrop {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(modifier = Modifier.fillMaxSize()) {
                AppScreenHeader(
                    title = g?.name ?: tr("groups"),
                    onBack = onBack,
                    actions = if (g != null && (g.isAdmin || isAdmin)) {
                        {
                            CircleGlassButton(
                                icon = AppIcons.Trash,
                                contentDescription = tr("deleteGroup"),
                                tint = AppColors.Danger,
                                visualSize = 38.dp,
                                onClick = { showConfirmDelete = true },
                            )
                        }
                    } else null,
                )

                when {
                    loading -> LoadingState(modifier = Modifier.weight(1f))
                    error != null -> ErrorStateView(
                        error = error!!,
                        onRetry = { scope.launch { load() } },
                        modifier = Modifier.weight(1f),
                    )
                    g == null -> EmptyState(title = tr("empty"), icon = AppIcons.Groups, modifier = Modifier.weight(1f))
                    else -> {
                        val canViewPosts = !g.isPrivate || g.isMember || isAdmin
                        val canManage = g.isAdmin || isAdmin

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "group_header") {
                                GlassCard(radius = 24.dp, padding = PaddingValues(18.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(AppColors.BrandWideBrush),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (!g.avatarUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = g.avatarUrl,
                                                    contentDescription = g.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Icon(AppIcons.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                            }
                                        }
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(g.name, color = pal.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
                                            Spacer(Modifier.height(2.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    if (g.isPrivate) AppIcons.Lock else AppIcons.Globe,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = pal.textSecondary,
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "${tr(if (g.isPrivate) "privateGroup" else "publicGroup")} · ${compactNumber(g.memberCount)} ${tr("members")}",
                                                    fontSize = 12.sp,
                                                    color = pal.textSecondary,
                                                )
                                            }
                                        }
                                    }

                                    if (g.description.isNotBlank()) {
                                        Spacer(Modifier.height(12.dp))
                                        Text(g.description, color = pal.textPrimary, fontSize = 13.5.sp, lineHeight = 20.sp)
                                    }

                                    Spacer(Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        if (!g.isMember) {
                                            if (g.hasPendingRequest) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(pal.glassFillMuted)
                                                        .border(1.dp, pal.hairline, RoundedCornerShape(16.dp)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(AppIcons.Clock, contentDescription = null, tint = pal.textSecondary, modifier = Modifier.size(17.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(tr("requestPending"), color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                                    }
                                                }
                                            } else {
                                                PrimaryButton(
                                                    label = tr("join"),
                                                    height = 48.dp,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        scope.launch {
                                                            try {
                                                                val res = GroupRepo.join(groupId)
                                                                if (res == "requested") {
                                                                    Toast.makeText(context, t("requestSent"), Toast.LENGTH_SHORT).show()
                                                                }
                                                                load()
                                                            } catch (e: Throwable) {
                                                                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                    testTag = "join_group_button",
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(pal.glassFillMuted)
                                                    .border(1.dp, pal.hairline, RoundedCornerShape(16.dp))
                                                    .clickable { onOpenMembers(groupId, canManage) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(tr("members"), color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                            if (canManage && g.isPrivate) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(pal.accentSoft)
                                                        .border(1.dp, pal.accentBorder.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                                        .clickable { onOpenRequests(groupId) },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(tr("joinRequests"), color = pal.accentOnTint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                }
                                            }
                                            if (g.myRole != "owner") {
                                                IconButton(onClick = { showConfirmLeave = true }) {
                                                    Icon(AppIcons.Logout, contentDescription = tr("leaveGroup"), tint = AppColors.Danger, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!canViewPosts) {
                                item(key = "private_lock") {
                                    EmptyState(
                                        title = tr("privateGroup"),
                                        icon = AppIcons.Lock,
                                    )
                                }
                            } else if (posts.isEmpty()) {
                                item(key = "no_group_posts") {
                                    EmptyState(
                                        title = tr("noPostsYet"),
                                        subtitle = tr("beFirst"),
                                        icon = AppIcons.Inbox,
                                    )
                                }
                            } else {
                                items(posts, key = { it.id }) { post ->
                                    com.fadfada.ui.components.PostCard(
                                        post = post,
                                        canManage = canManage,
                                        onOpenDetails = { onOpenPost(post.id) },
                                        onOpenProfile = onOpenProfile,
                                        onDeleted = { posts = posts.filterNot { it.id == post.id } },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (g != null && g.isMember) {
                FloatingActionButton(
                    onClick = { onCreatePostInGroup(g.id, g.name) },
                    containerColor = AppColors.Violet,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .testTag("group_create_post_fab"),
                ) {
                    Icon(AppIcons.WritePost, contentDescription = tr("newPost"), modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
fun GroupMembersScreen(
    groupId: String,
    canManage: Boolean,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var members by remember { mutableStateOf<List<GroupMember>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load() {
        loading = true
        error = null
        try {
            members = GroupRepo.members(groupId)
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(groupId) { load() }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("members"),
                onBack = onBack,
            )

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } }, modifier = Modifier.weight(1f))
                members.isEmpty() -> EmptyState(title = tr("noMembers"), icon = AppIcons.Groups, modifier = Modifier.weight(1f))
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(members, key = { it.userId }) { m ->
                            var menuOpen by remember { mutableStateOf(false) }
                            val isSelf = m.userId == SupabaseClient.currentUserId
                            val roleLabel = when (m.role) {
                                "owner" -> tr("owner")
                                "admin" -> tr("adminRole")
                                else -> tr("member")
                            }
                            GlassCard(
                                radius = 18.dp,
                                padding = PaddingValues(12.dp),
                                onClick = { onOpenProfile(m.userId) },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    AppAvatar(url = m.avatarUrl, name = m.displayName.ifBlank { m.username }, size = 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.displayName.ifBlank { m.username },
                                            color = pal.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "@${m.username} · $roleLabel",
                                            fontSize = 11.5.sp,
                                            color = if (m.role == "owner" || m.role == "admin") pal.accentOnTint else pal.textSecondary,
                                        )
                                    }
                                    if (canManage && !isSelf && m.role != "owner") {
                                        Box {
                                            IconButton(onClick = { menuOpen = true }) {
                                                Icon(AppIcons.MoreVert, contentDescription = tr("edit"), modifier = Modifier.size(20.dp))
                                            }
                                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                                if (m.role == "member") {
                                                    DropdownMenuItem(
                                                        text = { Text(tr("makeAdmin")) },
                                                        leadingIcon = { Icon(AppIcons.Shield, contentDescription = null, modifier = Modifier.size(19.dp)) },
                                                        onClick = {
                                                            menuOpen = false
                                                            scope.launch {
                                                                try {
                                                                    GroupRepo.promote(groupId, m.userId)
                                                                    load()
                                                                } catch (e: Throwable) {
                                                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                        },
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text(tr("removeMember"), color = AppColors.Danger) },
                                                    leadingIcon = { Icon(AppIcons.UserMinus, contentDescription = null, tint = AppColors.Danger, modifier = Modifier.size(19.dp)) },
                                                    onClick = {
                                                        menuOpen = false
                                                        scope.launch {
                                                            try {
                                                                GroupRepo.removeMember(groupId, m.userId)
                                                                load()
                                                            } catch (e: Throwable) {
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupRequestsScreen(
    groupId: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var requests by remember { mutableStateOf<List<JoinRequest>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load() {
        loading = true
        error = null
        try {
            requests = GroupRepo.requests(groupId)
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(groupId) { load() }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("joinRequests"),
                onBack = onBack,
            )

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } }, modifier = Modifier.weight(1f))
                requests.isEmpty() -> EmptyState(title = tr("empty"), icon = AppIcons.Inbox, modifier = Modifier.weight(1f))
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(requests, key = { it.id }) { req ->
                            GlassCard(radius = 18.dp, padding = PaddingValues(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    AppAvatar(
                                        url = req.avatarUrl,
                                        name = req.displayName.ifBlank { req.username },
                                        size = 44.dp,
                                        onClick = { onOpenProfile(req.userId) },
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.displayName.ifBlank { req.username }, color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("@${req.username}", fontSize = 11.5.sp, color = pal.textSecondary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                scope.launch {
                                                    try {
                                                        GroupRepo.respond(req.id, true)
                                                        requests = requests.filterNot { it.id == req.id }
                                                    } catch (e: Throwable) {
                                                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(AppColors.Success.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(AppIcons.Check, contentDescription = tr("accept"), tint = AppColors.Success, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                scope.launch {
                                                    try {
                                                        GroupRepo.respond(req.id, false)
                                                        requests = requests.filterNot { it.id == req.id }
                                                    } catch (e: Throwable) {
                                                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(AppColors.Danger.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(AppIcons.Close, contentDescription = tr("reject"), tint = AppColors.Danger, modifier = Modifier.size(18.dp))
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
