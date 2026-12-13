package com.samyukthayoga.studio.ui.screens.studymaterials

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
fun StudyImageViewerDialog(
    item: StudyMaterialItem,
    onDismiss: () -> Unit
) {
    ZoomableImageViewerDialog(
        imageUrl = item.mediaUrl.ifBlank { item.thumbnailUrl },
        title = item.title,
        description = item.description,
        category = item.category,
        onDismiss = onDismiss,
        testTagPrefix = "study_image"
    )
}

@Composable
fun StudyVideoPlayerDialog(
    item: StudyMaterialItem,
    onDismiss: () -> Unit
) {
    InAppFullscreenVideoDialog(
        mediaUrl = item.mediaUrl,
        autoPlay = true,
        onDismiss = onDismiss,
        testTagPrefix = "study_video"
    )
}

@Composable
fun StudyAudioPlayerDialog(
    item: StudyMaterialItem,
    onDismiss: () -> Unit
) {
    val bgBrush = remember {
        Brush.verticalGradient(listOf(PortalForestDeep, PortalForest, Color(0xFF0F1E19)))
    }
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
                        .testTag("study_audio_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Close audio", tint = Color.White)
                    }
                }
            }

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
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    InAppAudioPlayerCard(
                        title = item.title,
                        subtitle = item.category,
                        mediaUrl = item.mediaUrl,
                        coverImageUrl = item.thumbnailUrl,
                        durationLabel = item.durationLabel,
                        autoPlay = true,
                        onCoverClick = { url -> zoomedCoverUrl = url },
                        testTagPrefix = "study_audio_dialog"
                    )

                    if (item.description.isNotBlank()) {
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
                                Text(
                                    text = "STUDY NOTES & ALIGNMENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PortalGoldLight
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    lineHeight = 22.sp
                                )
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
            description = item.description,
            category = item.category,
            onDismiss = { zoomedCoverUrl = null },
            testTagPrefix = "study_audio_cover"
        )
    }
}

@Composable
fun StudyGuideReaderDialog(
    item: StudyMaterialItem,
    onDismiss: () -> Unit
) {
    val meta = listOf(item.dateDisplay, item.durationLabel)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    InAppArticleAndPdfReaderDialog(
        id = item.id,
        title = item.title,
        subtitle = "",
        category = item.category,
        bodyText = item.readableBody,
        mediaUrl = item.mediaUrl,
        coverImageUrl = item.thumbnailUrl,
        metaLine = meta,
        enableReadAloud = true,
        onDismiss = onDismiss,
        testTagPrefix = "study_reader"
    )
}
