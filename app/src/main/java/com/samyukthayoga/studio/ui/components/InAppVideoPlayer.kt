package com.samyukthayoga.studio.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import kotlinx.coroutines.delay
import java.util.Locale

private const val FULLSCREEN_HUD_HIDE_DELAY_MS = 3_000L

private fun Context.findHostActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/**
 * Fullscreen-only in-app video player dialog used across Study and Mindfulness pages.
 * - Opens automatically in fullscreen and begins playback immediately.
 * - Shows only the screen orientation toggle (Portrait/Landscape) and Close button.
 * - Auto-hides both overlay buttons after 3 seconds and reveals them again when the screen is tapped.
 */
@OptIn(UnstableApi::class)
@Composable
fun InAppFullscreenVideoDialog(
    mediaUrl: String,
    autoPlay: Boolean = true,
    onDismiss: () -> Unit,
    testTagPrefix: String = "video_dialog"
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    val sourceKind = remember(mediaUrl) {
        InAppMediaUrlUtils.classify(mediaUrl, hintType = "VIDEO")
    }

    var isLandscape by remember(mediaUrl) { mutableStateOf(false) }
    var useWebFallback by remember(mediaUrl) { mutableStateOf(false) }
    var overlayButtonsVisible by remember(mediaUrl) { mutableStateOf(true) }
    var interactionTick by remember(mediaUrl) { mutableIntStateOf(0) }
    var playerViewRef by remember(mediaUrl) { mutableStateOf<PlayerView?>(null) }

    val isWebEmbed = useWebFallback ||
        InAppMediaUrlUtils.isEmbedSource(sourceKind) ||
        sourceKind == ResolvedMediaSource.WEB_ARTICLE

    // Apply requested screen orientation without tearing down playback
    DisposableEffect(activity, isLandscape) {
        if (activity != null) {
            activity.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose { }
    }

    // Restore default orientation when exiting video player
    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val targetWindow = (dialogView.parent as? DialogWindowProvider)?.window ?: activity?.window
            if (targetWindow != null) {
                runCatching {
                    val controller = WindowCompat.getInsetsController(targetWindow, dialogView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            onDispose {
                if (targetWindow != null) {
                    runCatching {
                        WindowCompat.getInsetsController(targetWindow, dialogView)
                            .show(WindowInsetsCompat.Type.systemBars())
                    }
                }
            }
        }

        BackHandler(onBack = onDismiss)

        val lifecycleOwner = LocalLifecycleOwner.current
        var playerError by remember(mediaUrl) { mutableStateOf<String?>(null) }
        var reloadNonce by remember(mediaUrl) { mutableIntStateOf(0) }

        val uriResolution = remember(context, mediaUrl, isWebEmbed) {
            if (isWebEmbed) null
            else InAppExoPlayerFactory.resolvePlayableUri(context, mediaUrl, defaultExtension = "mp4")
        }

        val playableUri = (uriResolution as? PlayableUriResolution.Ready)?.uri
        val isHttpSource = remember(playableUri) {
            val scheme = playableUri?.scheme?.lowercase(Locale.ENGLISH)
            scheme == "http" || scheme == "https"
        }

        val hasBlockingError = mediaUrl.isBlank() ||
            (!isWebEmbed && uriResolution is PlayableUriResolution.Unavailable) ||
            playerError != null

        // Auto-hide orientation & close buttons after 3 seconds of inactivity
        LaunchedEffect(overlayButtonsVisible, interactionTick, hasBlockingError) {
            if (!hasBlockingError && overlayButtonsVisible) {
                delay(FULLSCREEN_HUD_HIDE_DELAY_MS)
                overlayButtonsVisible = false
                if (!isWebEmbed) {
                    playerViewRef?.hideController()
                }
            }
        }

        val exoPlayer = remember(playableUri, reloadNonce) {
            playableUri?.let { uri ->
                InAppExoPlayerFactory.build(context).apply {
                    setMediaItem(MediaItem.fromUri(uri))
                    prepare()
                    playWhenReady = autoPlay
                }
            }
        }

        if (exoPlayer != null) {
            DisposableEffect(exoPlayer, lifecycleOwner) {
                val listener = object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        playerError = "Unable to stream this video directly (${error.errorCodeName})."
                    }
                }
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                        exoPlayer.pause()
                    }
                }
                exoPlayer.addListener(listener)
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    exoPlayer.removeListener(listener)
                    exoPlayer.release()
                }
            }
        }

        val tapToRevealInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = tapToRevealInteraction,
                    indication = null
                ) {
                    overlayButtonsVisible = true
                    interactionTick++
                    if (!isWebEmbed) {
                        playerViewRef?.showController()
                    }
                }
        ) {
            when {
                mediaUrl.isBlank() -> {
                    EmptyVideoPlaceholder("Video source URL is not available yet.")
                }
                isWebEmbed -> {
                    LockedInAppWebView(
                        rawUrl = mediaUrl,
                        darkChrome = true,
                        autoPlayVideo = autoPlay,
                        onRequestExpandFullscreen = null,
                        onScreenTouch = {
                            overlayButtonsVisible = true
                            interactionTick++
                        },
                        testTagPrefix = "${testTagPrefix}_embed",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                uriResolution is PlayableUriResolution.Unavailable -> {
                    EmptyVideoPlaceholder(uriResolution.reason)
                }
                playerError != null -> {
                    ExoPlayerErrorFallback(
                        errorText = playerError.orEmpty(),
                        showWebFallback = isHttpSource,
                        onRetry = {
                            playerError = null
                            reloadNonce++
                        },
                        onWebFallback = { useWebFallback = true }
                    )
                }
                exoPlayer != null -> {
                    AndroidView(
                        factory = { ctx ->
                            InAppExoPlayerFactory.inflateTexturePlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                                controllerAutoShow = true
                                controllerShowTimeoutMs = FULLSCREEN_HUD_HIDE_DELAY_MS.toInt()
                                setControllerVisibilityListener(
                                    PlayerView.ControllerVisibilityListener { visibility ->
                                        val isVisible = visibility == View.VISIBLE
                                        overlayButtonsVisible = isVisible
                                        if (isVisible) {
                                            interactionTick++
                                        }
                                    }
                                )
                                playerViewRef = this
                            }
                        },
                        update = { view ->
                            playerViewRef = view
                            if (view.player !== exoPlayer) {
                                view.player = exoPlayer
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            AnimatedVisibility(
                visible = overlayButtonsVisible || hasBlockingError,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Color.Black.copy(alpha = 0.2f),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                isLandscape = !isLandscape
                                overlayButtonsVisible = true
                                interactionTick++
                                if (!isWebEmbed) {
                                    playerViewRef?.showController()
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("${testTagPrefix}_orientation_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ScreenRotation,
                                    contentDescription = if (isLandscape) "Switch to portrait" else "Switch to landscape",
                                    tint = PortalGoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isLandscape) "Portrait" else "Landscape",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("${testTagPrefix}_close_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close video",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVideoPlaceholder(message: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(PortalForestDeep)
            .padding(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayCircleOutline,
                contentDescription = null,
                tint = PortalGoldLight,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ExoPlayerErrorFallback(
    errorText: String,
    showWebFallback: Boolean,
    onRetry: () -> Unit,
    onWebFallback: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(PortalForestDeep)
            .padding(16.dp)
    ) {
        Text(
            text = errorText,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PortalGold,
                    contentColor = PortalForestDeep
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry Video", fontWeight = FontWeight.Bold)
            }
            if (showWebFallback) {
                OutlinedButton(
                    onClick = onWebFallback,
                    border = BorderStroke(1.dp, PortalGoldLight),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PortalGoldLight),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Web Player", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
