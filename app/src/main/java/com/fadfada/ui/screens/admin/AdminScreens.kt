package com.fadfada.ui.screens.admin

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.core.utils.compactNumber
import com.fadfada.core.utils.timeAgo
import com.fadfada.data.AdminRepo
import com.fadfada.data.AdminStats
import com.fadfada.data.GroupModel
import com.fadfada.data.GroupRepo
import com.fadfada.data.Post
import com.fadfada.data.Profile
import com.fadfada.data.ReportItem
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppAvatar
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.AppTextField
import com.fadfada.ui.components.CategoryChips
import com.fadfada.ui.components.ConfirmDialog
import com.fadfada.ui.components.EmptyState
import com.fadfada.ui.components.ErrorStateView
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.LoadingState
import com.fadfada.ui.components.SectionTitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    isSuperAdmin: Boolean,
    onBack: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenPosts: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenReports: () -> Unit,
) {
    BackHandler(onBack = onBack)
    if (!isAdmin) {
        AppBackdrop {
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                IconButton(onClick = onBack) {
                    Icon(AppIcons.Back, contentDescription = tr("back"), modifier = Modifier.size(22.dp))
                }
                EmptyState(title = tr("noAccess"), icon = AppIcons.Shield, modifier = Modifier.weight(1f))
            }
        }
        return
    }

    val scope = rememberCoroutineScope()
    var stats by remember { mutableStateOf<AdminStats?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load() {
        loading = true
        error = null
        try {
            stats = AdminRepo.stats()
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("adminPanel"),
                onBack = onBack,
            )

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } }, modifier = Modifier.weight(1f))
                else -> {
                    val s = stats ?: AdminStats()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        SectionTitle(tr("dashboard"))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminStatCard(
                                label = tr("totalUsers"),
                                value = compactNumber(s.users),
                                icon = AppIcons.Groups,
                                accent = AppColors.Violet,
                                modifier = Modifier.weight(1f),
                            )
                            AdminStatCard(
                                label = tr("totalPosts"),
                                value = compactNumber(s.posts),
                                icon = AppIcons.Article,
                                accent = AppColors.Blue,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminStatCard(
                                label = tr("totalGroups"),
                                value = compactNumber(s.groups),
                                icon = AppIcons.Groups,
                                accent = AppColors.Cyan,
                                modifier = Modifier.weight(1f),
                            )
                            AdminStatCard(
                                label = tr("totalReports"),
                                value = compactNumber(s.openReports),
                                icon = AppIcons.Flag,
                                accent = AppColors.Danger,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        AdminNavTile(icon = AppIcons.Groups, title = tr("manageUsers"), onClick = onOpenUsers)
                        Spacer(Modifier.height(8.dp))
                        AdminNavTile(icon = AppIcons.Article, title = tr("managePosts"), onClick = onOpenPosts)
                        Spacer(Modifier.height(8.dp))
                        AdminNavTile(icon = AppIcons.Groups, title = tr("manageGroups"), onClick = onOpenGroups)
                        Spacer(Modifier.height(8.dp))
                        AdminNavTile(
                            icon = AppIcons.Flag,
                            title = tr("manageReports"),
                            badge = if (s.openReports > 0) s.openReports.toString() else null,
                            onClick = onOpenReports,
                        )
                        if (isSuperAdmin) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "${tr("admin")}: ${s.admins} · ${tr("banned")}: ${s.banned}",
                                fontSize = 12.sp,
                                color = pal.textSecondary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val pal = LocalFadfadaPalette.current
    GlassCard(modifier = modifier, radius = 22.dp, elevated = true, padding = PaddingValues(15.dp)) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(value, color = pal.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.Black)
        Text(label, fontSize = 12.sp, color = pal.textSecondary)
    }
}

@Composable
private fun AdminNavTile(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val pal = LocalFadfadaPalette.current
    GlassCard(radius = 20.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(title, color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AppColors.Danger)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(badge, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(6.dp))
            }
            Icon(AppIcons.ChevronRight, contentDescription = null, tint = pal.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun AdminUsersScreen(
    isSuperAdmin: Boolean,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var query by remember { mutableStateOf("") }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var banTarget by remember { mutableStateOf<Profile?>(null) }
    var banReason by remember { mutableStateOf("") }

    suspend fun load(term: String) {
        loading = true
        error = null
        try {
            users = AdminRepo.users(q = term, limit = 60)
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(query) {
        delay(280)
        load(query)
    }

    val pal = LocalFadfadaPalette.current
    banTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { banTarget = null },
            containerColor = pal.dialogSurface,
            titleContentColor = pal.textPrimary,
            textContentColor = pal.textSecondary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("${tr("banUser")} @${target.username}", color = pal.textPrimary, fontWeight = FontWeight.ExtraBold) },
            text = {
                OutlinedTextField(
                    value = banReason,
                    onValueChange = { banReason = it },
                    label = { Text(tr("reportReason"), color = pal.textSecondary) },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = pal.textPrimary,
                        unfocusedTextColor = pal.textPrimary,
                        focusedContainerColor = pal.inputBgFocused,
                        unfocusedContainerColor = pal.inputBg,
                        focusedBorderColor = AppColors.Violet,
                        unfocusedBorderColor = pal.hairline,
                        cursorColor = AppColors.Violet,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val reason = banReason
                    banTarget = null
                    banReason = ""
                    scope.launch {
                        try {
                            AdminRepo.setBan(target.id, true, reason)
                            users = users.map { if (it.id == target.id) it.copy(isBanned = true, bannedReason = reason) else it }
                        } catch (e: Throwable) {
                            Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
                    Text(tr("confirm"), color = AppColors.Danger, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { banTarget = null; banReason = "" }) {
                    Text(tr("cancel"), color = pal.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            AppScreenHeader(
                title = tr("manageUsers"),
                onBack = onBack,
            )

            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                AppTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = tr("searchUsers"),
                    hint = tr("searchHint"),
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(19.dp)) },
                )
            }

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load(query) } }, modifier = Modifier.weight(1f))
                users.isEmpty() -> EmptyState(title = tr("noResults"), icon = AppIcons.Groups, modifier = Modifier.weight(1f))
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(users, key = { it.id }) { u ->
                            var menuOpen by remember { mutableStateOf(false) }
                            GlassCard(radius = 18.dp, padding = PaddingValues(12.dp), onClick = { onOpenProfile(u.id) }) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    AppAvatar(url = u.avatarUrl, name = u.displayName.ifBlank { u.username }, size = 42.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName.ifBlank { u.username }, color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "@${u.username} · ${tr(if (u.isBanned) "banned" else u.role)}",
                                            fontSize = 11.5.sp,
                                            color = if (u.isBanned) AppColors.Danger else pal.textSecondary,
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { menuOpen = true }) {
                                            Icon(AppIcons.MoreVert, contentDescription = tr("edit"), modifier = Modifier.size(20.dp))
                                        }
                                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                            if (u.isBanned) {
                                                DropdownMenuItem(
                                                    text = { Text(tr("unban"), color = AppColors.Success) },
                                                    leadingIcon = { Icon(AppIcons.CheckCircle, contentDescription = null, tint = AppColors.Success, modifier = Modifier.size(19.dp)) },
                                                    onClick = {
                                                        menuOpen = false
                                                        scope.launch {
                                                            try {
                                                                AdminRepo.setBan(u.id, false)
                                                                users = users.map { if (it.id == u.id) it.copy(isBanned = false) else it }
                                                            } catch (e: Throwable) {
                                                                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                )
                                            } else {
                                                DropdownMenuItem(
                                                    text = { Text(tr("banUser"), color = AppColors.Danger) },
                                                    leadingIcon = { Icon(AppIcons.Block, contentDescription = null, tint = AppColors.Danger, modifier = Modifier.size(19.dp)) },
                                                    onClick = { menuOpen = false; banTarget = u },
                                                )
                                            }
                                            if (isSuperAdmin) {
                                                listOf("user", "moderator", "admin").forEach { role ->
                                                    if (role != u.role) {
                                                        DropdownMenuItem(
                                                            text = { Text("${tr("role")}: ${tr(role)}") },
                                                            onClick = {
                                                                menuOpen = false
                                                                scope.launch {
                                                                    try {
                                                                        AdminRepo.setRole(u.id, role)
                                                                        users = users.map { if (it.id == u.id) it.copy(role = role) else it }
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
    }
}

@Composable
fun AdminPostsScreen(
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var deleteTarget by remember { mutableStateOf<Post?>(null) }

    suspend fun load() {
        loading = true
        error = null
        try {
            posts = AdminRepo.allPosts(60)
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    deleteTarget?.let { p ->
        ConfirmDialog(
            title = tr("delete"),
            message = tr("deleteConfirm"),
            destructive = true,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    try {
                        AdminRepo.deletePost(p.id)
                        posts = posts.filterNot { it.id == p.id }
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("managePosts"),
                onBack = onBack,
            )

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } }, modifier = Modifier.weight(1f))
                posts.isEmpty() -> EmptyState(title = tr("empty"), icon = AppIcons.Article, modifier = Modifier.weight(1f))
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(posts, key = { it.id }) { p ->
                            GlassCard(radius = 18.dp, padding = PaddingValues(12.dp), onClick = { onOpenPost(p.id) }) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.content.ifBlank { "[${p.mediaType ?: "media"}]" },
                                            color = pal.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${timeAgo(p.createdAtMillis, ar)}${if (p.isHidden) " · ${tr("hidePost")}" else ""}",
                                            fontSize = 11.sp,
                                            color = if (p.isHidden) AppColors.Warning else pal.textSecondary,
                                        )
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            try {
                                                AdminRepo.hidePost(p.id, !p.isHidden)
                                                posts = posts.map { if (it.id == p.id) it.copy(isHidden = !p.isHidden) else it }
                                            } catch (e: Throwable) {
                                                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }) {
                                        Icon(
                                            imageVector = if (p.isHidden) AppIcons.Eye else AppIcons.Anonymous,
                                            contentDescription = tr(if (p.isHidden) "showPost" else "hidePost"),
                                            tint = if (p.isHidden) AppColors.Success else AppColors.Warning,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    IconButton(onClick = { deleteTarget = p }) {
                                        Icon(AppIcons.Trash, contentDescription = tr("delete"), tint = AppColors.Danger, modifier = Modifier.size(20.dp))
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
fun AdminGroupsScreen(
    onBack: () -> Unit,
    onOpenGroup: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var groups by remember { mutableStateOf<List<GroupModel>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var deleteTarget by remember { mutableStateOf<GroupModel?>(null) }

    suspend fun load() {
        loading = true
        error = null
        try {
            groups = GroupRepo.discover(limit = 60)
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    deleteTarget?.let { g ->
        ConfirmDialog(
            title = tr("deleteGroup"),
            message = g.name,
            destructive = true,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    try {
                        AdminRepo.deleteGroup(g.id)
                        groups = groups.filterNot { it.id == g.id }
                    } catch (e: Throwable) {
                        Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("manageGroups"),
                onBack = onBack,
            )

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load() } }, modifier = Modifier.weight(1f))
                groups.isEmpty() -> EmptyState(title = tr("empty"), icon = AppIcons.Groups, modifier = Modifier.weight(1f))
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(groups, key = { it.id }) { g ->
                            GlassCard(radius = 18.dp, padding = PaddingValues(12.dp), onClick = { onOpenGroup(g.id) }) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(g.name, color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            text = "${compactNumber(g.memberCount)} ${tr("members")}",
                                            fontSize = 11.5.sp,
                                            color = pal.textSecondary,
                                        )
                                    }
                                    IconButton(onClick = { deleteTarget = g }) {
                                        Icon(AppIcons.Trash, contentDescription = tr("deleteGroup"), tint = AppColors.Danger, modifier = Modifier.size(20.dp))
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
fun AdminReportsScreen(
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    val t: (String) -> String = { AppStrings.get(lang, it) }

    val statuses = listOf("open", "resolved", "dismissed")
    var tab by remember { mutableIntStateOf(0) }
    var reports by remember { mutableStateOf<List<ReportItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<Throwable?>(null) }

    suspend fun load(status: String) {
        loading = true
        error = null
        try {
            reports = AdminRepo.reports(status = status)
        } catch (e: Throwable) {
            error = e
        } finally {
            loading = false
        }
    }

    LaunchedEffect(tab) { load(statuses[tab]) }

    AppBackdrop {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val pal = LocalFadfadaPalette.current
            AppScreenHeader(
                title = tr("manageReports"),
                onBack = onBack,
            )

            CategoryChips(
                labels = listOf(tr("openReportsTab"), tr("resolve"), tr("dismiss")),
                selected = tab,
                onSelect = { tab = it },
            )
            Spacer(Modifier.height(8.dp))

            when {
                loading -> LoadingState(modifier = Modifier.weight(1f))
                error != null -> ErrorStateView(error = error!!, onRetry = { scope.launch { load(statuses[tab]) } }, modifier = Modifier.weight(1f))
                reports.isEmpty() -> EmptyState(title = tr("empty"), icon = AppIcons.Flag, modifier = Modifier.weight(1f))
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(reports, key = { it.id }) { r ->
                            GlassCard(
                                radius = 18.dp,
                                padding = PaddingValues(14.dp),
                                onClick = {
                                    when (r.targetType) {
                                        "post" -> onOpenPost(r.targetId)
                                        "user" -> onOpenProfile(r.targetId)
                                    }
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "${r.targetType.uppercase()} · ${r.reason}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        color = AppColors.Danger,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = timeAgo(r.createdAtMillis, ar),
                                        fontSize = 11.sp,
                                        color = pal.textTertiary,
                                    )
                                }
                                if (r.details.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(r.details, color = pal.textPrimary, fontSize = 13.sp)
                                }
                                if (!r.reporterUsername.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("@${r.reporterUsername}", fontSize = 11.5.sp, color = pal.textSecondary)
                                }
                                if (tab == 0) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = {
                                            scope.launch {
                                                try {
                                                    AdminRepo.resolveReport(r.id, "resolved")
                                                    reports = reports.filterNot { it.id == r.id }
                                                } catch (e: Throwable) {
                                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }) {
                                            Icon(AppIcons.CheckCircle, contentDescription = null, tint = AppColors.Success, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("resolve"), color = AppColors.Success, fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(onClick = {
                                            scope.launch {
                                                try {
                                                    AdminRepo.resolveReport(r.id, "dismissed")
                                                    reports = reports.filterNot { it.id == r.id }
                                                } catch (e: Throwable) {
                                                    Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }) {
                                            Icon(AppIcons.Close, contentDescription = null, tint = pal.textSecondary, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("dismiss"), color = pal.textSecondary)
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
