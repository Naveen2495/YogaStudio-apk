package com.samyukthayoga.studio.ui.screens.mindfulness

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.components.InAppArticleAndPdfReaderDialog
import com.samyukthayoga.studio.ui.components.InAppAudioPlayerCard
import com.samyukthayoga.studio.ui.components.InAppFullscreenVideoDialog
import com.samyukthayoga.studio.ui.components.ZoomableImageViewerDialog
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import java.util.Locale

@Composable
fun MindfulnessAudioPlayerDialog(
    item: MindfulnessLibraryItem,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bgBrush = remember {
        Brush.verticalGradient(listOf(PortalForestDeep, PortalForest, Color(0xFF0D1D17)))
    }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var zoomedCoverUrl by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler(onBack = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .safeDrawingPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PortalGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = item.category.uppercase(Locale.ENGLISH),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        color = PortalGoldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mindfulness_audio_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Close audio player", tint = Color.White)
                    }
                }
            }

            val infiniteTransition = rememberInfiniteTransition(label = "mindfulness_audio_ripple")
            val pulse by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "ripple_phase"
            )

            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(180.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = size.minDimension / 2f
                            for (i in 0..2) {
                                val phase = ((pulse + i * 0.33f) % 1f)
                                val radius = if (isAudioPlaying) {
                                    maxRadius * (0.48f + 0.50f * phase)
                                } else {
                                    maxRadius * (0.58f + i * 0.14f)
                                }
                                val alpha = if (isAudioPlaying) (1f - phase) * 0.36f else 0.14f - i * 0.03f
                                drawCircle(
                                    color = PortalGold.copy(alpha = alpha.coerceAtLeast(0.03f)),
                                    radius = radius,
                                    center = center,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(124.dp)
                                .clip(CircleShape)
                                .background(PortalForest)
                                .then(
                                    if (item.thumbnailUrl.isNotBlank()) {
                                        Modifier.clickable(
                                            role = Role.Button,
                                            onClickLabel = "Pinch and zoom cover photo"
                                        ) { zoomedCoverUrl = item.thumbnailUrl }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("mindfulness_audio_cover_zoom")
                        ) {
                            if (item.thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = remember(context, item.thumbnailUrl) {
                                        MemberPhotoUtils.buildPhotoImageRequest(
                                            context = context,
                                            rawPhotoUri = item.thumbnailUrl,
                                            sizePx = 640,
                                            crossfadeMs = 150
                                        )
                                    },
                                    contentDescription = "${item.title} cover photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 6.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ZoomIn,
                                    contentDescription = "Zoom cover photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SelfImprovement,
                                    contentDescription = null,
                                    tint = PortalGoldLight,
                                    modifier = Modifier.size(54.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (item.sanskritTag.isNotBlank()) {
                    Text(
                        text = item.sanskritTag.uppercase(Locale.ENGLISH),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.6.sp,
                        color = PortalGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = item.title,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                val metaLine = listOf(item.instructor, item.durationLabel)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (metaLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PortalGoldLight.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                InAppAudioPlayerCard(
                    title = item.title,
                    subtitle = item.instructor.ifBlank { item.category },
                    mediaUrl = item.mediaUrl,
                    coverImageUrl = item.thumbnailUrl,
                    durationLabel = item.durationLabel,
                    autoPlay = true,
                    onCoverClick = { url -> zoomedCoverUrl = url },
                    onPlayingStateChange = { playing -> isAudioPlaying = playing },
                    testTagPrefix = "mindfulness_audio_dialog"
                )

                if (item.postureCue.isNotBlank() || item.readableBody.isNotBlank()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            if (item.postureCue.isNotBlank()) {
                                Text(
                                    text = "POSTURE · ${item.postureCue}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PortalGoldLight
                                )
                            }
                            if (item.readableBody.isNotBlank()) {
                                Text(
                                    text = item.readableBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    val coverUrl = zoomedCoverUrl
    if (coverUrl != null) {
        ZoomableImageViewerDialog(
            imageUrl = coverUrl,
            title = item.title,
            description = item.subtitle.ifBlank { item.description },
            category = item.category,
            onDismiss = { zoomedCoverUrl = null },
            testTagPrefix = "mindfulness_audio_cover"
        )
    }
}

@Composable
fun MindfulnessVideoPlayerDialog(
    item: MindfulnessLibraryItem,
    onDismiss: () -> Unit
) {
    InAppFullscreenVideoDialog(
        mediaUrl = item.mediaUrl,
        autoPlay = true,
        onDismiss = onDismiss,
        testTagPrefix = "mindfulness_video"
    )
}

@Composable
fun MindfulnessImageViewerDialog(
    item: MindfulnessLibraryItem,
    onDismiss: () -> Unit
) {
    ZoomableImageViewerDialog(
        imageUrl = item.mediaUrl.ifBlank { item.thumbnailUrl },
        title = item.title,
        description = item.description.ifBlank { item.subtitle },
        category = item.category,
        onDismiss = onDismiss,
        testTagPrefix = "mindfulness_image"
    )
}

@Composable
fun MindfulnessScriptReaderDialog(
    item: MindfulnessLibraryItem,
    onDismiss: () -> Unit
) {
    val meta = listOf(item.instructor, item.durationLabel, item.uploadedDateLabel)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    InAppArticleAndPdfReaderDialog(
        id = item.id,
        title = item.title,
        subtitle = item.subtitle,
        category = item.category,
        bodyText = item.readableBody,
        secondaryNotes = if (item.guidanceScript.isNotBlank()) item.description else "",
        mediaUrl = item.mediaUrl,
        coverImageUrl = item.thumbnailUrl,
        metaLine = meta,
        postureCue = item.postureCue,
        enableReadAloud = true,
        onDismiss = onDismiss,
        testTagPrefix = "mindfulness_reader"
    )
}
