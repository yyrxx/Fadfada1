package com.fadfada.ui.screens.post

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fadfada.core.l10n.AppStrings
import com.fadfada.core.l10n.LocalLangCode
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import com.fadfada.core.theme.LocalFadfadaPalette
import com.fadfada.data.GroupModel
import com.fadfada.data.GroupRepo
import com.fadfada.data.PollCodec
import com.fadfada.data.PostRepo
import com.fadfada.data.Profile
import com.fadfada.data.StorageRepo
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.CircleGlassButton
import com.fadfada.ui.components.GhostButton
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.PrimaryButton
import kotlinx.coroutines.launch

enum class CreatePostMode { TEXT, MEDIA, POLL, ANONYMOUS }

@Composable
fun CreatePostScreen(
    me: Profile?,
    initialGroupId: String? = null,
    initialGroupName: String? = null,
    initialMode: CreatePostMode = CreatePostMode.TEXT,
    onBack: () -> Unit,
    onCreated: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var content by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var mediaType by remember { mutableStateOf<String?>(null) }
    var pollEnabled by remember(initialMode) { mutableStateOf(initialMode == CreatePostMode.POLL) }
    var pollQuestion by remember { mutableStateOf("") }
    val pollOptions = remember { mutableStateListOf("", "") }
    var anonymous by remember(initialMode) {
        mutableStateOf(initialMode == CreatePostMode.ANONYMOUS || me?.anonymousByDefault == true)
    }
    var groupId by remember { mutableStateOf(initialGroupId) }
    var groups by remember { mutableStateOf<List<GroupModel>>(emptyList()) }
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(initialGroupId) {
        if (initialGroupId == null) {
            try {
                groups = GroupRepo.mine()
            } catch (_: Throwable) {
            }
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            mediaUri = uri
            mediaType = if (StorageRepo.isVideoUri(context, uri)) "video" else "image"
        }
    }

    fun publish() {
        val text = content.trim()
        val finalContent = if (pollEnabled) {
            val q = pollQuestion.trim()
            val opts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }
            if (q.isEmpty() || opts.size < 2) {
                Toast.makeText(context, t("pollMinOptions"), Toast.LENGTH_SHORT).show()
                return
            }
            PollCodec.encode(question = q, options = opts, extraText = text)
        } else {
            if (text.isEmpty() && mediaUri == null) {
                Toast.makeText(context, t("required"), Toast.LENGTH_SHORT).show()
                return
            }
            text
        }
        if (busy) return
        busy = true
        progress = if (mediaUri == null) 0.35f else 0.2f
        scope.launch {
            try {
                var mediaUrl: String? = null
                if (mediaUri != null) {
                    mediaUrl = StorageRepo.uploadUri(context, mediaUri!!, "posts")
                    progress = 0.75f
                }
                PostRepo.create(
                    content = finalContent,
                    mediaUrl = mediaUrl,
                    mediaType = if (mediaUri == null) null else mediaType,
                    anonymous = anonymous,
                    groupId = groupId,
                )
                onCreated()
            } catch (e: Throwable) {
                busy = false
                Toast.makeText(context, describeError(e, t), Toast.LENGTH_SHORT).show()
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
            val headerTitle = initialGroupName ?: when (initialMode) {
                CreatePostMode.MEDIA -> tr("createMediaPost")
                CreatePostMode.POLL -> tr("createPoll")
                CreatePostMode.ANONYMOUS -> tr("createAnonymousPost")
                CreatePostMode.TEXT -> tr("newPost")
            }
            AppScreenHeader(
                title = headerTitle,
                onBack = onBack,
                actions = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppColors.BrandBrush)
                            .clickable(enabled = !busy, onClick = ::publish)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr("publish"), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                GlassCard(radius = 22.dp, padding = PaddingValues(14.dp)) {
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it.take(5000) },
                        placeholder = { Text(tr("whatsOnYourMind"), color = pal.textTertiary) },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = pal.textPrimary,
                            unfocusedTextColor = pal.textPrimary,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedPlaceholderColor = pal.textTertiary,
                            unfocusedPlaceholderColor = pal.textTertiary,
                            cursorColor = AppColors.Violet,
                        ),
                    )
                    if (mediaUri != null) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 420.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(pal.mediaBackdrop),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (mediaType == "video") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 420.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    com.fadfada.ui.components.VideoThumbnailImage(
                                        uri = mediaUri,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 160.dp, max = 420.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(Color.Black.copy(alpha = 0.48f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            AppIcons.Play,
                                            contentDescription = tr("video"),
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                            } else {
                                AsyncImage(
                                    model = mediaUri,
                                    contentDescription = tr("image"),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 420.dp),
                                )
                            }
                            CircleGlassButton(
                                icon = AppIcons.Close,
                                contentDescription = tr("removeMedia"),
                                visualSize = 32.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                                onClick = { mediaUri = null; mediaType = null },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleGlassButton(
                            icon = AppIcons.Image,
                            contentDescription = tr("addImage"),
                            enabled = !busy,
                            onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        )
                        Spacer(Modifier.width(8.dp))
                        CircleGlassButton(
                            icon = AppIcons.Video,
                            contentDescription = tr("addVideo"),
                            enabled = !busy,
                            onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        )
                        Spacer(Modifier.width(8.dp))
                        CircleGlassButton(
                            icon = AppIcons.Poll,
                            contentDescription = tr("createPoll"),
                            tint = if (pollEnabled) pal.accentOnTint else pal.textPrimary,
                            enabled = !busy,
                            onClick = { pollEnabled = !pollEnabled },
                        )
                        Spacer(Modifier.weight(1f))
                        if (mediaUri != null) {
                            GhostButton(
                                label = tr("removeMedia"),
                                icon = AppIcons.Trash,
                                color = AppColors.Danger,
                                onClick = { mediaUri = null; mediaType = null },
                            )
                        }
                    }
                }

                if (pollEnabled) {
                    Spacer(Modifier.height(14.dp))
                    GlassCard(radius = 20.dp, padding = PaddingValues(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(AppIcons.Poll, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr("createPoll"),
                                color = pal.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { pollEnabled = false }) {
                                Icon(AppIcons.Close, contentDescription = tr("cancel"), tint = pal.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = pollQuestion,
                            onValueChange = { pollQuestion = it.take(180) },
                            label = { Text(tr("pollQuestion"), color = pal.textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = pal.textPrimary,
                                unfocusedTextColor = pal.textPrimary,
                                focusedContainerColor = pal.inputBgFocused,
                                unfocusedContainerColor = pal.inputBg,
                                focusedBorderColor = AppColors.Violet,
                                unfocusedBorderColor = pal.hairline,
                                focusedLabelColor = pal.accentOnTint,
                                unfocusedLabelColor = pal.textSecondary,
                                cursorColor = AppColors.Violet,
                            ),
                        )
                        Spacer(Modifier.height(10.dp))
                        pollOptions.forEachIndexed { index, value ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                            ) {
                                OutlinedTextField(
                                    value = value,
                                    onValueChange = { pollOptions[index] = it.take(80) },
                                    label = { Text("${tr("pollOption")} ${index + 1}", color = pal.textSecondary) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = pal.textPrimary,
                                        unfocusedTextColor = pal.textPrimary,
                                        focusedContainerColor = pal.inputBgFocused,
                                        unfocusedContainerColor = pal.inputBg,
                                        focusedBorderColor = AppColors.Violet,
                                        unfocusedBorderColor = pal.hairline,
                                        focusedLabelColor = pal.accentOnTint,
                                        unfocusedLabelColor = pal.textSecondary,
                                        cursorColor = AppColors.Violet,
                                    ),
                                )
                                if (pollOptions.size > 2) {
                                    IconButton(onClick = { pollOptions.removeAt(index) }) {
                                        Icon(AppIcons.Close, contentDescription = tr("delete"), tint = pal.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        if (pollOptions.size < 5) {
                            GhostButton(
                                label = tr("addOption"),
                                icon = AppIcons.Plus,
                                color = pal.accentOnTint,
                                onClick = { pollOptions.add("") },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                GlassCard(radius = 20.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(AppIcons.Anonymous, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("anonymous"), color = pal.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(tr("anonymousHint"), fontSize = 11.2.sp, color = pal.textSecondary)
                        }
                        Switch(
                            checked = anonymous,
                            onCheckedChange = { anonymous = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Violet),
                        )
                    }
                }

                if (initialGroupId == null && groups.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    GlassCard(radius = 20.dp, padding = PaddingValues(14.dp)) {
                        Text(tr("postInGroup"), fontSize = 12.sp, color = pal.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        val selectedName = groups.firstOrNull { it.id == groupId }?.name ?: tr("noGroup")
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { groupMenuExpanded = true }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(selectedName, color = pal.textPrimary, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                Icon(AppIcons.ChevronDown, contentDescription = null, tint = pal.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(
                                expanded = groupMenuExpanded,
                                onDismissRequest = { groupMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(tr("noGroup")) },
                                    onClick = { groupId = null; groupMenuExpanded = false },
                                )
                                groups.forEach { g ->
                                    DropdownMenuItem(
                                        text = { Text(g.name) },
                                        onClick = { groupId = g.id; groupMenuExpanded = false },
                                    )
                                }
                            }
                        }
                    }
                }

                if (busy) {
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp)),
                        color = AppColors.Violet,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(tr("pleaseWait"), fontSize = 11.5.sp, color = pal.textSecondary)
                }

                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    label = tr("publish"),
                    icon = AppIcons.Send,
                    loading = busy,
                    onClick = ::publish,
                    testTag = "publish_post_button",
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
