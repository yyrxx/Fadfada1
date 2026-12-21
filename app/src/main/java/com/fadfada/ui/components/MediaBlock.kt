package com.fadfada.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import com.fadfada.R
import com.fadfada.core.l10n.tr
import com.fadfada.core.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Clamps extreme ratios gently so ultra-tall screenshots don't dominate the whole feed
 * while keeping normal portrait (9:16, 4:5, 3:4), square (1:1), and landscape (16:9) uncropped.
 */
private const val MIN_DYNAMIC_RATIO = 0.52f
private const val MAX_DYNAMIC_RATIO = 2.1f
private const val DEFAULT_LOADING_RATIO = 4f / 3f

data class VideoFrameInfo(
    val bitmap: Bitmap?,
    val aspectRatio: Float?,
)

/**
 * In-memory cache of decoded image/video aspect ratios so scrolling back and forth
 * keeps post heights stable with zero flicker.
 */
object MediaRatioCache {
    private val cache = object : LruCache<String, Float>(160) {}

    fun get(key: String): Float? = cache.get(key)

    fun put(key: String, ratio: Float) {
        if (key.isNotBlank() && ratio.isFinite() && ratio > 0.05f) {
            cache.put(key, ratio.coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO))
        }
    }
}

/**
 * In-memory cache of decoded video first-frames plus true rotation-aware aspect ratios
 * so feeds and stories display real video snapshots immediately without cropping or black boxes.
 */
object VideoThumbnailCache {
    private val cache = object : LruCache<String, VideoFrameInfo>(28) {}

    fun getCachedRatio(key: String): Float? = cache.get(key)?.aspectRatio ?: MediaRatioCache.get(key)

    suspend fun loadFrameInfo(context: Context, url: String? = null, uri: Uri? = null): VideoFrameInfo {
        val key = uri?.toString() ?: url ?: return VideoFrameInfo(null, null)
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                if (uri != null) {
                    retriever.setDataSource(context.applicationContext, uri)
                } else if (!url.isNullOrBlank()) {
                    retriever.setDataSource(url, HashMap<String, String>())
                } else {
                    return@withContext VideoFrameInfo(null, null)
                }

                val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toFloatOrNull()
                val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toFloatOrNull()
                val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                val metaRatio = if (rawW != null && rawH != null && rawW > 0f && rawH > 0f) {
                    if (rotation == 90 || rotation == 270) rawH / rawW else rawW / rawH
                } else null

                val frame = retriever.getFrameAtTime(200_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime

                val frameRatio = if (frame != null && frame.width > 0 && frame.height > 0) {
                    frame.width.toFloat() / frame.height.toFloat()
                } else null

                val resolvedRatio = (metaRatio ?: frameRatio)?.coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO)
                if (resolvedRatio != null) {
                    MediaRatioCache.put(key, resolvedRatio)
                }

                val scaled = if (frame != null) {
                    val maxDim = 720
                    if (frame.width > maxDim || frame.height > maxDim) {
                        val ratio = maxDim.toFloat() / maxOf(frame.width, frame.height).toFloat()
                        Bitmap.createScaledBitmap(
                            frame,
                            (frame.width * ratio).toInt().coerceAtLeast(1),
                            (frame.height * ratio).toInt().coerceAtLeast(1),
                            true,
                        ).also { if (it != frame) frame.recycle() }
                    } else {
                        frame
                    }
                } else null

                VideoFrameInfo(bitmap = scaled, aspectRatio = resolvedRatio).also {
                    cache.put(key, it)
                }
            } catch (_: Throwable) {
                VideoFrameInfo(null, null)
            } finally {
                try {
                    retriever.release()
                } catch (_: Throwable) {
                }
            }
        }
    }
}

@Composable
fun VideoThumbnailImage(
    modifier: Modifier = Modifier,
    url: String? = null,
    uri: Uri? = null,
    contentScale: ContentScale = ContentScale.Fit,
    onAspectRatioResolved: ((Float) -> Unit)? = null,
) {
    val context = LocalContext.current
    val key = uri?.toString() ?: url.orEmpty()
    var info by remember(key) { mutableStateOf<VideoFrameInfo?>(null) }
    var loading by remember(key) { mutableStateOf(true) }

    LaunchedEffect(key) {
        loading = true
        val loaded = VideoThumbnailCache.loadFrameInfo(context, url = url, uri = uri)
        info = loaded
        loaded.aspectRatio?.let { onAspectRatioResolved?.invoke(it) }
        loading = false
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(Color(0xFF19132E), Color(0xFF0E0B1A)),
            ),
        ),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = info?.bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = tr("video"),
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (loading) {
            CircularProgressIndicator(
                color = AppColors.Violet.copy(alpha = 0.7f),
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Icon(
                imageVector = AppIcons.Video,
                contentDescription = tr("video"),
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

@Composable
fun MediaBlock(
    url: String,
    isVideo: Boolean,
    modifier: Modifier = Modifier,
    aspectRatio: Float? = null,
    radius: Dp = 18.dp,
    contentScale: ContentScale = ContentScale.Fit,
    autoPlayVideo: Boolean = false,
    showController: Boolean = true,
    paused: Boolean = false,
    onFirstFrameRendered: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(radius)
    if (isVideo) {
        VideoBlock(
            url = url,
            fixedAspectRatio = aspectRatio,
            modifier = modifier
                .fillMaxWidth()
                .clip(shape),
            autoPlay = autoPlayVideo,
            showController = showController,
            contentScale = contentScale,
            paused = paused,
            onFirstFrameRendered = onFirstFrameRendered,
        )
    } else {
        var resolvedRatio by remember(url) { mutableStateOf(aspectRatio ?: MediaRatioCache.get(url)) }
        val activeRatio = (aspectRatio ?: resolvedRatio ?: DEFAULT_LOADING_RATIO)
            .coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO)

        SubcomposeAsyncImage(
            model = url,
            contentDescription = tr("image"),
            contentScale = if (aspectRatio == null) ContentScale.Fit else contentScale,
            onSuccess = { state ->
                if (aspectRatio == null) {
                    val d = state.result.drawable
                    val w = d.intrinsicWidth
                    val h = d.intrinsicHeight
                    if (w > 0 && h > 0) {
                        val r = (w.toFloat() / h.toFloat()).coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO)
                        MediaRatioCache.put(url, r)
                        resolvedRatio = r
                    }
                }
            },
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(activeRatio)
                .clip(shape)
                .background(Color.Black.copy(alpha = 0.14f)),
            loading = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = AppColors.Violet,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
            error = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.BrokenImage,
                        contentDescription = null,
                        tint = AppColors.DarkMuted,
                    )
                }
            },
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoBlock(
    url: String,
    modifier: Modifier = Modifier,
    fixedAspectRatio: Float? = null,
    autoPlay: Boolean = false,
    showController: Boolean = true,
    contentScale: ContentScale = ContentScale.Fit,
    paused: Boolean = false,
    onFirstFrameRendered: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var started by remember(url) { mutableStateOf(autoPlay) }
    var firstFrameReady by remember(url) { mutableStateOf(false) }
    var resolvedRatio by remember(url) {
        mutableStateOf(fixedAspectRatio ?: VideoThumbnailCache.getCachedRatio(url))
    }

    val activeRatio = (fixedAspectRatio ?: resolvedRatio ?: DEFAULT_LOADING_RATIO)
        .coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO)
    val sizedModifier = if (fixedAspectRatio != null) {
        modifier.aspectRatio(fixedAspectRatio)
    } else {
        modifier.aspectRatio(activeRatio)
    }

    if (!started) {
        Box(
            modifier = sizedModifier.clickable { started = true },
            contentAlignment = Alignment.Center,
        ) {
            VideoThumbnailImage(
                url = url,
                contentScale = contentScale,
                onAspectRatioResolved = { r ->
                    if (fixedAspectRatio == null) {
                        resolvedRatio = r.coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f)),
            )
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.Play,
                    contentDescription = tr("video"),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        return
    }

    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = !paused
        }
    }

    LaunchedEffect(paused, player) {
        player.playWhenReady = !paused
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameReady = true
                onFirstFrameRendered?.invoke()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    firstFrameReady = true
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (fixedAspectRatio == null && videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = ((videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height)
                        .coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO)
                    MediaRatioCache.put(url, ratio)
                    resolvedRatio = ratio
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    Box(
        modifier = sizedModifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.view_exo_texture, null, false) as PlayerView).apply {
                    this.player = player
                    this.useController = showController
                    this.resizeMode = if (contentScale == ContentScale.Crop) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                }
            },
            update = { view ->
                view.player = player
                view.useController = showController
                view.resizeMode = if (contentScale == ContentScale.Crop) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
        )
        if (!firstFrameReady) {
            VideoThumbnailImage(
                url = url,
                contentScale = contentScale,
                onAspectRatioResolved = { r ->
                    if (fixedAspectRatio == null) {
                        resolvedRatio = r.coerceIn(MIN_DYNAMIC_RATIO, MAX_DYNAMIC_RATIO)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
