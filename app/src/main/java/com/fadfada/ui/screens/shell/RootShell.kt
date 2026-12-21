package com.fadfada.ui.screens.shell

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import com.fadfada.data.Story
import com.fadfada.ui.AppUiState
import com.fadfada.ui.AppViewModel
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.screens.admin.AdminDashboardScreen
import com.fadfada.ui.screens.admin.AdminGroupsScreen
import com.fadfada.ui.screens.admin.AdminPostsScreen
import com.fadfada.ui.screens.admin.AdminReportsScreen
import com.fadfada.ui.screens.admin.AdminUsersScreen
import com.fadfada.ui.screens.explore.ExploreScreen
import com.fadfada.ui.screens.feed.HomeScreen
import com.fadfada.ui.screens.groups.CreateGroupScreen
import com.fadfada.ui.screens.groups.GroupDetailScreen
import com.fadfada.ui.screens.groups.GroupMembersScreen
import com.fadfada.ui.screens.groups.GroupRequestsScreen
import com.fadfada.ui.screens.groups.GroupsScreen
import com.fadfada.ui.screens.messages.ChatScreen
import com.fadfada.ui.screens.messages.MessagesScreen
import com.fadfada.ui.screens.notifications.NotificationsScreen
import com.fadfada.ui.screens.post.CreatePostMode
import com.fadfada.ui.screens.post.CreatePostScreen
import com.fadfada.ui.screens.post.PostDetailScreen
import com.fadfada.ui.screens.profile.EditProfileScreen
import com.fadfada.ui.screens.profile.FollowListScreen
import com.fadfada.ui.screens.profile.ProfileScreen
import com.fadfada.ui.screens.settings.BlockedAccountsScreen
import com.fadfada.ui.screens.settings.ChangePasswordScreen
import com.fadfada.ui.screens.settings.SettingsScreen
import com.fadfada.ui.screens.stories.CreateStoryScreen
import com.fadfada.ui.screens.stories.StoryViewerScreen

private sealed class AppRoute {
    data class CreatePost(
        val groupId: String? = null,
        val groupName: String? = null,
        val mode: CreatePostMode = CreatePostMode.TEXT,
    ) : AppRoute()
    data class PostDetail(val postId: String) : AppRoute()
    data object CreateStory : AppRoute()
    data class StoryViewer(val stories: List<Story>, val isMine: Boolean) : AppRoute()
    data object CreateGroup : AppRoute()
    data class GroupDetail(val groupId: String) : AppRoute()
    data class GroupMembers(val groupId: String, val canManage: Boolean) : AppRoute()
    data class GroupRequests(val groupId: String) : AppRoute()
    data class Profile(val userId: String) : AppRoute()
    data object EditProfile : AppRoute()
    data class FollowList(val userId: String, val showFollowers: Boolean) : AppRoute()
    data object Notifications : AppRoute()
    data object Messages : AppRoute()
    data class Chat(
        val otherUserId: String,
        val displayName: String,
        val username: String,
        val avatarUrl: String?,
    ) : AppRoute()
    data object Settings : AppRoute()
    data object ChangePassword : AppRoute()
    data object BlockedAccounts : AppRoute()
    data object AdminDashboard : AppRoute()
    data object AdminUsers : AppRoute()
    data object AdminPosts : AppRoute()
    data object AdminGroups : AppRoute()
    data object AdminReports : AppRoute()
}

private data class NavTabItem(
    val index: Int,
    val labelKey: String,
    val icon: ImageVector,
    val activeIcon: ImageVector,
    val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RootShell(
    state: AppUiState,
    viewModel: AppViewModel,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateSheet by remember { mutableStateOf(false) }
    val backStack = remember { mutableStateListOf<AppRoute>() }

    fun push(route: AppRoute) {
        backStack.add(route)
    }

    fun pop() {
        if (backStack.isNotEmpty()) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    val topRoute = backStack.lastOrNull()
    if (topRoute != null) {
        when (topRoute) {
            is AppRoute.CreatePost -> CreatePostScreen(
                me = state.profile,
                initialGroupId = topRoute.groupId,
                initialGroupName = topRoute.groupName,
                initialMode = topRoute.mode,
                onBack = ::pop,
                onCreated = {
                    viewModel.bumpFeedRefresh()
                    pop()
                },
            )
            is AppRoute.PostDetail -> PostDetailScreen(
                postId = topRoute.postId,
                onBack = ::pop,
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
            )
            is AppRoute.CreateStory -> CreateStoryScreen(
                onBack = ::pop,
                onCreated = {
                    viewModel.bumpStoriesRefresh()
                    pop()
                },
            )
            is AppRoute.StoryViewer -> StoryViewerScreen(
                stories = topRoute.stories,
                isMine = topRoute.isMine,
                onDeleted = { viewModel.bumpStoriesRefresh() },
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
                onClose = ::pop,
            )
            is AppRoute.CreateGroup -> CreateGroupScreen(
                onBack = ::pop,
                onCreated = { gid ->
                    pop()
                    if (gid.isNotBlank()) {
                        push(AppRoute.GroupDetail(gid))
                    }
                },
            )
            is AppRoute.GroupDetail -> GroupDetailScreen(
                groupId = topRoute.groupId,
                isAdmin = state.isAdmin,
                onBack = ::pop,
                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
                onCreatePostInGroup = { gid, gName -> push(AppRoute.CreatePost(gid, gName)) },
                onOpenMembers = { gid, canManage -> push(AppRoute.GroupMembers(gid, canManage)) },
                onOpenRequests = { gid -> push(AppRoute.GroupRequests(gid)) },
                onGroupDeleted = ::pop,
            )
            is AppRoute.GroupMembers -> GroupMembersScreen(
                groupId = topRoute.groupId,
                canManage = topRoute.canManage,
                onBack = ::pop,
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
            )
            is AppRoute.GroupRequests -> GroupRequestsScreen(
                groupId = topRoute.groupId,
                onBack = ::pop,
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
            )
            is AppRoute.Profile -> ProfileScreen(
                userId = topRoute.userId,
                isMe = topRoute.userId == state.profile?.id,
                isAdmin = state.isAdmin,
                bottomPadding = PaddingValues(bottom = 24.dp),
                onBack = ::pop,
                onOpenSettings = { push(AppRoute.Settings) },
                onOpenEditProfile = { push(AppRoute.EditProfile) },
                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
                onOpenFollowList = { uid, showFollowers -> push(AppRoute.FollowList(uid, showFollowers)) },
                onCreatePost = { showCreateSheet = true },
                onOpenChat = { uid, name, uname, avatar -> push(AppRoute.Chat(uid, name, uname, avatar)) },
            )
            is AppRoute.EditProfile -> {
                val p = state.profile
                if (p != null) {
                    EditProfileScreen(
                        initialProfile = p,
                        onBack = ::pop,
                        onSaved = {
                            viewModel.refreshAuth()
                            pop()
                        },
                    )
                } else {
                    pop()
                }
            }
            is AppRoute.FollowList -> FollowListScreen(
                userId = topRoute.userId,
                showFollowers = topRoute.showFollowers,
                onBack = ::pop,
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
            )
            is AppRoute.Notifications -> NotificationsScreen(
                refreshSignal = state.notificationsRefreshSignal,
                bottomPadding = PaddingValues(bottom = 24.dp),
                onBack = ::pop,
                onUnreadChanged = viewModel::refreshUnreadCount,
                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
                onOpenGroup = { gid -> push(AppRoute.GroupDetail(gid)) },
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
            )
            is AppRoute.Messages -> MessagesScreen(
                onBack = ::pop,
                onUnreadChanged = viewModel::refreshUnreadMessages,
                onOpenChat = { uid, name, uname, avatar -> push(AppRoute.Chat(uid, name, uname, avatar)) },
            )
            is AppRoute.Chat -> ChatScreen(
                otherUserId = topRoute.otherUserId,
                initialDisplayName = topRoute.displayName,
                initialUsername = topRoute.username,
                initialAvatarUrl = topRoute.avatarUrl,
                onBack = ::pop,
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
                onUnreadChanged = viewModel::refreshUnreadMessages,
            )
            is AppRoute.Settings -> SettingsScreen(
                profile = state.profile,
                themePref = state.themePref,
                localeCode = state.localeCode,
                isAdmin = state.isAdmin,
                onSetTheme = viewModel::setTheme,
                onSetLocale = viewModel::setLocale,
                onProfileUpdated = viewModel::refreshAuth,
                onOpenChangePassword = { push(AppRoute.ChangePassword) },
                onOpenBlockedAccounts = { push(AppRoute.BlockedAccounts) },
                onOpenAdminPanel = { push(AppRoute.AdminDashboard) },
                onLogout = {
                    backStack.clear()
                    viewModel.signOut()
                },
                onBack = ::pop,
            )
            is AppRoute.ChangePassword -> ChangePasswordScreen(onBack = ::pop)
            is AppRoute.BlockedAccounts -> BlockedAccountsScreen(onBack = ::pop)
            is AppRoute.AdminDashboard -> AdminDashboardScreen(
                isAdmin = state.isAdmin,
                isSuperAdmin = state.isSuperAdmin,
                onBack = ::pop,
                onOpenUsers = { push(AppRoute.AdminUsers) },
                onOpenPosts = { push(AppRoute.AdminPosts) },
                onOpenGroups = { push(AppRoute.AdminGroups) },
                onOpenReports = { push(AppRoute.AdminReports) },
            )
            is AppRoute.AdminUsers -> AdminUsersScreen(
                isSuperAdmin = state.isSuperAdmin,
                onBack = ::pop,
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
            )
            is AppRoute.AdminPosts -> AdminPostsScreen(
                onBack = ::pop,
                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
            )
            is AppRoute.AdminGroups -> AdminGroupsScreen(
                onBack = ::pop,
                onOpenGroup = { gid -> push(AppRoute.GroupDetail(gid)) },
            )
            is AppRoute.AdminReports -> AdminReportsScreen(
                onBack = ::pop,
                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
            )
        }
        return
    }

    if (showCreateSheet) {
        CreateActionSheet(
            onDismiss = { showCreateSheet = false },
            onSelectMode = { mode ->
                showCreateSheet = false
                push(AppRoute.CreatePost(mode = mode))
            },
        )
    }

    val startItems = listOf(
        NavTabItem(0, "home", AppIcons.Home, AppIcons.HomeFilled, "nav_home"),
        NavTabItem(1, "explore", AppIcons.Explore, AppIcons.ExploreFilled, "nav_explore"),
    )
    val endItems = listOf(
        NavTabItem(2, "groups", AppIcons.Groups, AppIcons.GroupsFilled, "nav_groups"),
        NavTabItem(3, "profile", AppIcons.Profile, AppIcons.ProfileFilled, "nav_profile"),
    )

    AppBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val tabBottomPadding = if (useRail) PaddingValues(bottom = 24.dp) else PaddingValues(bottom = 116.dp)

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        startItems.forEach { item ->
                            NavigationRailItem(
                                selected = selectedTab == item.index,
                                onClick = { selectedTab = item.index },
                                icon = {
                                    Icon(
                                        if (selectedTab == item.index) item.activeIcon else item.icon,
                                        contentDescription = tr(item.labelKey),
                                    )
                                },
                                label = { Text(tr(item.labelKey), fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(AppColors.BrandBrush)
                                .clickable { showCreateSheet = true }
                                .testTag("nav_create_rail"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(AppIcons.Plus, contentDescription = tr("create"), tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        endItems.forEach { item ->
                            NavigationRailItem(
                                selected = selectedTab == item.index,
                                onClick = { selectedTab = item.index },
                                icon = {
                                    Icon(
                                        if (selectedTab == item.index) item.activeIcon else item.icon,
                                        contentDescription = tr(item.labelKey),
                                    )
                                },
                                label = { Text(tr(item.labelKey), fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) +
                                androidx.compose.animation.scaleIn(initialScale = 0.985f, animationSpec = androidx.compose.animation.core.tween(180)))
                                .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
                        },
                        label = "root_tab_transition",
                    ) { tab ->
                        when (tab) {
                            0 -> HomeScreen(
                                me = state.profile,
                                feedRefreshSignal = state.feedRefreshSignal,
                                storiesRefreshSignal = state.storiesRefreshSignal,
                                unreadCount = state.unreadCount,
                                unreadMessagesCount = state.unreadMessagesCount,
                                bottomPadding = tabBottomPadding,
                                onOpenNotifications = {
                                    viewModel.refreshUnreadCount()
                                    push(AppRoute.Notifications)
                                },
                                onOpenMessages = {
                                    viewModel.refreshUnreadMessages()
                                    push(AppRoute.Messages)
                                },
                                onCreateStory = { push(AppRoute.CreateStory) },
                                onViewStories = { stories, mine -> push(AppRoute.StoryViewer(stories, mine)) },
                                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
                                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
                            )
                            1 -> ExploreScreen(
                                isAdmin = state.isAdmin,
                                bottomPadding = tabBottomPadding,
                                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
                                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
                                onOpenGroup = { gid -> push(AppRoute.GroupDetail(gid)) },
                            )
                            2 -> GroupsScreen(
                                bottomPadding = tabBottomPadding,
                                onOpenGroup = { gid -> push(AppRoute.GroupDetail(gid)) },
                                onCreateGroup = { push(AppRoute.CreateGroup) },
                                onOpenMembers = { gid, canManage -> push(AppRoute.GroupMembers(gid, canManage)) },
                                onOpenRequests = { gid -> push(AppRoute.GroupRequests(gid)) },
                            )
                            else -> ProfileScreen(
                                userId = state.profile?.id,
                                isMe = true,
                                isAdmin = state.isAdmin,
                                bottomPadding = tabBottomPadding,
                                onOpenSettings = { push(AppRoute.Settings) },
                                onOpenEditProfile = { push(AppRoute.EditProfile) },
                                onOpenPost = { pid -> push(AppRoute.PostDetail(pid)) },
                                onOpenProfile = { uid -> push(AppRoute.Profile(uid)) },
                                onOpenFollowList = { uid, showFollowers -> push(AppRoute.FollowList(uid, showFollowers)) },
                                onCreatePost = { showCreateSheet = true },
                            )
                        }
                    }

                    if (!useRail) {
                        FloatingGlassNavBar(
                            startItems = startItems,
                            endItems = endItems,
                            selectedIndex = selectedTab,
                            onSelect = { idx -> selectedTab = idx },
                            onCreate = { showCreateSheet = true },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassNavBar(
    startItems: List<NavTabItem>,
    endItems: List<NavTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = com.fadfada.core.theme.LocalFadfadaPalette.current
    val shape = RoundedCornerShape(32.dp)
    val createInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val createPressed by createInteraction.collectIsPressedAsState()
    val createScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (createPressed) 0.9f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ),
        label = "create_fab_scale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
            .shadow(20.dp, shape, ambientColor = p.navShadow, spotColor = p.navShadow)
            .clip(shape)
            .background(p.navBg, shape)
            .border(1.dp, p.glassBorderBrush, shape)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        startItems.forEach { item ->
            NavBarTabButton(
                item = item,
                active = item.index == selectedIndex,
                onClick = { onSelect(item.index) },
                modifier = Modifier.weight(1f),
            )
        }

        // Prominent central Create button
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .scale(createScale)
                .minimumInteractiveComponentSize()
                .size(52.dp)
                .shadow(12.dp, CircleShape, spotColor = AppColors.Violet.copy(alpha = 0.65f))
                .clip(CircleShape)
                .background(AppColors.BrandBrush)
                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .clickable(
                    interactionSource = createInteraction,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    onClick = onCreate,
                )
                .testTag("nav_create_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Plus,
                contentDescription = tr("create"),
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }

        endItems.forEach { item ->
            NavBarTabButton(
                item = item,
                active = item.index == selectedIndex,
                onClick = { onSelect(item.index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NavBarTabButton(
    item: NavTabItem,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = com.fadfada.core.theme.LocalFadfadaPalette.current
    val tint by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) p.accentOnTint else p.textTertiary,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "nav_tint_${item.labelKey}",
    )
    val iconScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (active) 1.1f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ),
        label = "nav_scale_${item.labelKey}",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(item.testTag),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .let {
                    if (active) it.background(p.accentSoft, RoundedCornerShape(18.dp))
                    else it
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = if (active) item.activeIcon else item.icon,
                contentDescription = tr(item.labelKey),
                tint = tint,
                modifier = Modifier
                    .size(22.dp)
                    .scale(iconScale),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr(item.labelKey),
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateActionSheet(
    onDismiss: () -> Unit,
    onSelectMode: (CreatePostMode) -> Unit,
) {
    val p = com.fadfada.core.theme.LocalFadfadaPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = p.sheetSurface,
        contentColor = p.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = tr("create"),
                color = p.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(bottom = 4.dp, start = 2.dp),
            )
            CreateSheetOption(
                icon = AppIcons.WritePost,
                title = tr("createTextPost"),
                subtitle = tr("createTextPostHint"),
                accent = AppColors.Violet,
                testTag = "create_option_text",
                onClick = { onSelectMode(CreatePostMode.TEXT) },
            )
            CreateSheetOption(
                icon = AppIcons.Media,
                title = tr("createMediaPost"),
                subtitle = tr("createMediaPostHint"),
                accent = AppColors.Blue,
                testTag = "create_option_media",
                onClick = { onSelectMode(CreatePostMode.MEDIA) },
            )
            CreateSheetOption(
                icon = AppIcons.Poll,
                title = tr("createPoll"),
                subtitle = tr("createPollHint"),
                accent = AppColors.Pink,
                testTag = "create_option_poll",
                onClick = { onSelectMode(CreatePostMode.POLL) },
            )
            CreateSheetOption(
                icon = AppIcons.Anonymous,
                title = tr("createAnonymousPost"),
                subtitle = tr("createAnonymousPostHint"),
                accent = AppColors.Cyan,
                testTag = "create_option_anonymous",
                onClick = { onSelectMode(CreatePostMode.ANONYMOUS) },
            )
        }
    }
}

@Composable
private fun CreateSheetOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val p = com.fadfada.core.theme.LocalFadfadaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(p.glassFillMuted)
            .border(1.dp, p.hairline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
            Text(
                subtitle,
                fontSize = 12.sp,
                color = p.textSecondary,
            )
        }
        Icon(
            AppIcons.ChevronRight,
            contentDescription = null,
            tint = p.textTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}
