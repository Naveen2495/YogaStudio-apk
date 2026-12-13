package com.samyukthayoga.studio.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import java.util.Locale

@Composable
fun ZoomableImageViewerDialog(
    imageUrl: String,
    title: String,
    description: String = "",
    category: String = "",
    onDismiss: () -> Unit,
    testTagPrefix: String = "zoomable_image"
) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }
    var useWebFallback by remember(imageUrl) { mutableStateOf(false) }

    val normalizedUrl = remember(imageUrl) {
        MemberPhotoUtils.normalizePhotoSource(imageUrl)
    }
    val isForeignUri = remember(context, normalizedUrl) {
        normalizedUrl.isNotBlank() && MemberPhotoUtils.isUnreadableForeignLocalUri(context, normalizedUrl)
    }
    val isHttpSource = remember(normalizedUrl) {
        val lower = normalizedUrl.lowercase(Locale.ENGLISH)
        lower.startsWith("http://") || lower.startsWith("https://")
    }
    val imageRequest = remember(context, normalizedUrl) {
        MemberPhotoUtils.buildPhotoImageRequest(
            context = context,
            rawPhotoUri = normalizedUrl,
            sizePx = 2048,
            crossfadeMs = 150
        )
    }

    fun clampOffset(raw: Offset, currentScale: Float): Offset {
        if (currentScale <= 1f || containerSize.width <= 0 || containerSize.height <= 0) {
            return Offset.Zero
        }
        val maxX = ((currentScale - 1f) * containerSize.width) / 2f
        val maxY = ((currentScale - 1f) * containerSize.height) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .safeDrawingPadding()
                .onSizeChanged { containerSize = it }
        ) {
            when {
                useWebFallback && isHttpSource -> {
                    LockedInAppWebView(
                        rawUrl = imageUrl,
                        darkChrome = true,
                        testTagPrefix = "${testTagPrefix}_web_fallback",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                isForeignUri -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = null,
                            tint = PortalGoldLight,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "This image points to private storage on the Studio device. Re-upload it via cloud storage or a shareable link in Studio.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                imageFailed -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = null,
                            tint = PortalGoldLight,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Unable to load this image directly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        if (isHttpSource) {
                            Button(
                                onClick = { useWebFallback = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PortalGold,
                                    contentColor = PortalForestDeep
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open In-App Viewer", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                imageRequest != null -> {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        onError = { imageFailed = true },
                        onSuccess = { imageFailed = false },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.15f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = newScale
                                    offset = if (newScale > 1.01f) {
                                        clampOffset(Offset(offset.x + pan.x, offset.y + pan.y), newScale)
                                    } else {
                                        Offset.Zero
                                    }
                                }
                            }
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .testTag("${testTagPrefix}_canvas")
                    )
                }
                else -> {
                    Text(
                        text = "Image unavailable",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (scale > 1.05f) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = String.format(Locale.ENGLISH, "%.1fx", scale),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PortalGoldLight,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (scale > 1.05f) {
                        Surface(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("${testTagPrefix}_reset_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset zoom", tint = Color.White)
                            }
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("${testTagPrefix}_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = "Close image viewer", tint = Color.White)
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.76f))
                    .padding(16.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = Color.White
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
                Text(
                    text = "Pinch or double-tap to zoom & pan",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.64f)
                )
            }
        }
    }
}
