package com.samyukthayoga.studio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import kotlinx.coroutines.delay
import java.util.Locale

private val AUDIO_SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f)

@Composable
fun InAppAudioPlayerCard(
    title: String,
    subtitle: String = "",
    mediaUrl: String,
    coverImageUrl: String = "",
    durationLabel: String = "",
    autoPlay: Boolean = true,
    onCoverClick: ((String) -> Unit)? = null,
    onPlayingStateChange: ((Boolean) -> Unit)? = null,
    testTagPrefix: String = "inapp_audio",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sourceKind = remember(mediaUrl) {
        InAppMediaUrlUtils.classify(mediaUrl, hintType = "AUDIO")
    }
    var useWebFallback by remember(mediaUrl) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PortalForestDeep.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.38f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        if (mediaUrl.isBlank()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = PortalGoldLight,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "Audio track link not attached yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
            }
        } else if (useWebFallback || InAppMediaUrlUtils.isEmbedSource(sourceKind)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (coverImageUrl.isNotBlank()) {
                        CoverThumbnailBadge(
                            coverImageUrl = coverImageUrl,
                            title = title,
                            onCoverClick = onCoverClick,
                            testTag = "${testTagPrefix}_cover_button"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        InAppLockedSecurityBadge(source = sourceKind)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = title,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = PortalGoldLight.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                val embedHeight = if (sourceKind == ResolvedMediaSource.EMBED_SPOTIFY) 170.dp else 220.dp
                LockedInAppWebView(
                    rawUrl = mediaUrl,
                    darkChrome = true,
                    testTagPrefix = "${testTagPrefix}_webview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(embedHeight)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        } else {
            val uriResolution = remember(context, mediaUrl) {
                InAppExoPlayerFactory.resolvePlayableUri(context, mediaUrl, defaultExtension = "mp3")
            }

            if (uriResolution is PlayableUriResolution.Unavailable) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = PortalGoldLight,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = uriResolution.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val playableUri = (uriResolution as PlayableUriResolution.Ready).uri
                val isHttpSource = remember(playableUri) {
                    val scheme = playableUri.scheme?.lowercase(Locale.ENGLISH)
                    scheme == "http" || scheme == "https"
                }

                var isPlaying by remember { mutableStateOf(false) }
                var isBuffering by remember { mutableStateOf(autoPlay) }
                var loopEnabled by remember { mutableStateOf(false) }
                var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
                var positionMs by remember { mutableLongStateOf(0L) }
                var durationMs by remember { mutableLongStateOf(0L) }
                var isSeeking by remember { mutableStateOf(false) }
                var seekFraction by remember { mutableFloatStateOf(0f) }
                var playbackError by remember { mutableStateOf<String?>(null) }
                var reloadNonce by remember { mutableIntStateOf(0) }

                val exoPlayer = remember(playableUri, reloadNonce) {
                    InAppExoPlayerFactory.build(context).apply {
                        setMediaItem(MediaItem.fromUri(playableUri))
                        prepare()
                        playWhenReady = autoPlay
                    }
                }

                DisposableEffect(exoPlayer, lifecycleOwner) {
                    val listener = object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                            onPlayingStateChange?.invoke(playing)
                        }

                        override fun onPlaybackStateChanged(state: Int) {
                            isBuffering = state == Player.STATE_BUFFERING
                            if (state == Player.STATE_READY) {
                                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                                playbackError = null
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            isBuffering = false
                            isPlaying = false
                            onPlayingStateChange?.invoke(false)
                            playbackError = "Unable to stream this audio directly (${error.errorCodeName})."
                        }
                    }
                    val lifecycleObserver = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) {
                            exoPlayer.pause()
                        }
                    }
                    exoPlayer.addListener(listener)
                    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }

                LaunchedEffect(exoPlayer, isPlaying, isSeeking) {
                    while (true) {
                        if (!isSeeking) {
                            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                            val dur = exoPlayer.duration
                            if (dur > 0L) durationMs = dur
                        }
                        delay(if (isPlaying) 250L else 550L)
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (coverImageUrl.isNotBlank()) {
                        CoverThumbnailBadge(
                            coverImageUrl = coverImageUrl,
                            title = title,
                            onCoverClick = onCoverClick,
                            testTag = "${testTagPrefix}_cover_button"
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PortalForest,
                            border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.45f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = PortalGoldLight,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = listOf(subtitle, durationLabel).filter { it.isNotBlank() }.joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = PortalGoldLight.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            loopEnabled = !loopEnabled
                            exoPlayer.repeatMode =
                                if (loopEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (loopEnabled) PortalGold.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            1.dp,
                            if (loopEnabled) PortalGoldLight else Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("${testTagPrefix}_loop_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = if (loopEnabled) "Loop enabled" else "Enable loop",
                                tint = if (loopEnabled) PortalGoldLight else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (loopEnabled) "Loop On" else "Loop",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (loopEnabled) PortalGoldLight else Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                // Live scrubbing slider + time labels
                Column(modifier = Modifier.fillMaxWidth()) {
                    val sliderValue = when {
                        isSeeking -> seekFraction
                        durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        else -> 0f
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = { f ->
                            isSeeking = true
                            seekFraction = f
                        },
                        onValueChangeFinished = {
                            if (durationMs > 0L) {
                                val target = (seekFraction * durationMs).toLong().coerceIn(0L, durationMs)
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }
                            isSeeking = false
                        },
                        enabled = durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = PortalGoldLight,
                            activeTrackColor = PortalGold,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_seek_slider")
                    )

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatAudioTime(
                                if (isSeeking && durationMs > 0L) (seekFraction * durationMs).toLong() else positionMs
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                        Text(
                            text = if (durationMs > 0L) formatAudioTime(durationMs) else durationLabel.ifBlank { "--:--" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                // Transport controls: -10s, Play/Pause, +10s
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("${testTagPrefix}_rewind_10_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = "Skip back 10 seconds",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Surface(
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                    exoPlayer.seekTo(0L)
                                }
                                exoPlayer.play()
                            }
                        },
                        shape = CircleShape,
                        color = PortalGold,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("${testTagPrefix}_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    color = PortalForestDeep,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                                    tint = PortalForestDeep,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Surface(
                        onClick = {
                            val nextPos = exoPlayer.currentPosition + 10_000L
                            exoPlayer.seekTo(if (durationMs > 0L) nextPos.coerceAtMost(durationMs) else nextPos)
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("${testTagPrefix}_forward_10_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Forward10,
                                contentDescription = "Skip forward 10 seconds",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Speed selector pills: 0.75x, 1x, 1.25x, 1.5x
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "SPEED",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    AUDIO_SPEED_OPTIONS.forEach { speed ->
                        val selected = playbackSpeed == speed
                        val label = when (speed) {
                            1.0f -> "1x"
                            0.75f -> "0.75x"
                            1.25f -> "1.25x"
                            else -> "1.5x"
                        }
                        Surface(
                            onClick = {
                                playbackSpeed = speed
                                exoPlayer.setPlaybackSpeed(speed)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) PortalGold else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) PortalGoldLight else Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("${testTagPrefix}_speed_${label}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) PortalForestDeep else Color.White
                                )
                            }
                        }
                    }
                }

                if (playbackError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = playbackError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        playbackError = null
                                        reloadNonce++
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PortalGold,
                                        contentColor = PortalForestDeep
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Retry", fontWeight = FontWeight.Bold)
                                }
                                if (isHttpSource) {
                                    OutlinedButton(
                                        onClick = { useWebFallback = true },
                                        border = BorderStroke(1.dp, PortalGoldLight),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PortalGoldLight),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Web Player", fontWeight = FontWeight.Bold)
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
private fun CoverThumbnailBadge(
    coverImageUrl: String,
    title: String,
    onCoverClick: ((String) -> Unit)?,
    testTag: String
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PortalForest)
            .then(
                if (onCoverClick != null) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = "Zoom cover photo"
                    ) { onCoverClick(coverImageUrl) }
                } else {
                    Modifier
                }
            )
            .testTag(testTag)
    ) {
        AsyncImage(
            model = remember(context, coverImageUrl) {
                MemberPhotoUtils.buildPhotoImageRequest(
                    context = context,
                    rawPhotoUri = coverImageUrl,
                    sizePx = 256,
                    crossfadeMs = 150
                )
            },
            contentDescription = "$title cover photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (onCoverClick != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Default.ZoomIn,
                    contentDescription = "Zoom cover photo",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

private fun formatAudioTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.ENGLISH, "%d:%02d", mins, secs)
}
