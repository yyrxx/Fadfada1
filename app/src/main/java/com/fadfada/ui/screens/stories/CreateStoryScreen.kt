package com.fadfada.ui.screens.stories

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.fadfada.ui.components.AppIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.fadfada.data.StorageRepo
import com.fadfada.data.StoryRepo
import com.fadfada.data.describeError
import com.fadfada.ui.components.AppBackdrop
import com.fadfada.ui.components.AppScreenHeader
import com.fadfada.ui.components.AppTextField
import com.fadfada.ui.components.CircleGlassButton
import com.fadfada.ui.components.GlassCard
import com.fadfada.ui.components.PrimaryButton
import kotlinx.coroutines.launch

@Composable
fun CreateStoryScreen(
    onBack: () -> Unit,
    onCreated: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalLangCode.current
    val scope = rememberCoroutineScope()
    val pal = LocalFadfadaPalette.current
    val t: (String) -> String = { AppStrings.get(lang, it) }

    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var mediaType by remember { mutableStateOf("image") }
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            mediaUri = uri
            mediaType = if (StorageRepo.isVideoUri(context, uri)) "video" else "image"
        }
    }

    fun publish() {
        val uri = mediaUri
        if (uri == null) {
            Toast.makeText(context, t("required"), Toast.LENGTH_SHORT).show()
            return
        }
        if (busy) return
        busy = true
        progress = 0.25f
        scope.launch {
            try {
                val url = StorageRepo.uploadUri(context, uri, "stories")
                progress = 0.75f
                StoryRepo.create(mediaUrl = url, mediaType = mediaType, caption = caption)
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
            AppScreenHeader(
                title = tr("addStory"),
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(9f / 12f),
                    radius = 26.dp,
                    padding = PaddingValues(0.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (mediaUri == null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(AppIcons.Sparkles, contentDescription = null, tint = pal.accentOnTint, modifier = Modifier.size(44.dp))
                                Spacer(Modifier.height(10.dp))
                                Text(tr("expiresIn"), fontSize = 12.5.sp, color = pal.textSecondary)
                                Spacer(Modifier.height(20.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CircleGlassButton(
                                        icon = AppIcons.Image,
                                        contentDescription = tr("addImage"),
                                        onClick = {
                                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                    )
                                    CircleGlassButton(
                                        icon = AppIcons.Video,
                                        contentDescription = tr("addVideo"),
                                        onClick = {
                                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                        },
                                    )
                                }
                            }
                        } else {
                            if (mediaType == "video") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(26.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    com.fadfada.ui.components.VideoThumbnailImage(
                                        uri = mediaUri,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Icon(
                                        AppIcons.Video,
                                        contentDescription = tr("video"),
                                        tint = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(46.dp),
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = mediaUri,
                                    contentDescription = tr("image"),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(26.dp)),
                                )
                            }
                            CircleGlassButton(
                                icon = AppIcons.Close,
                                contentDescription = tr("removeMedia"),
                                visualSize = 36.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                                onClick = { mediaUri = null },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                AppTextField(
                    value = caption,
                    onValueChange = { caption = it.take(140) },
                    label = tr("caption"),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 3,
                )
                if (busy) {
                    Spacer(Modifier.height(14.dp))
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
                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    label = tr("addStory"),
                    loading = busy,
                    onClick = ::publish,
                    testTag = "publish_story_button",
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
