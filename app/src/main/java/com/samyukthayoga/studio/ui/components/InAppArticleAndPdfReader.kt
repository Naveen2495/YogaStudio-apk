package com.samyukthayoga.studio.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalBorderGold
import com.samyukthayoga.studio.ui.theme.PortalCream
import com.samyukthayoga.studio.ui.theme.PortalEmerald
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import com.samyukthayoga.studio.ui.theme.PortalGoldSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

@Composable
fun InAppArticleAndPdfReaderDialog(
    id: String,
    title: String,
    subtitle: String = "",
    category: String,
    bodyText: String,
    secondaryNotes: String = "",
    mediaUrl: String = "",
    coverImageUrl: String = "",
    metaLine: String = "",
    postureCue: String = "",
    enableReadAloud: Boolean = false,
    onDismiss: () -> Unit,
    testTagPrefix: String = "inapp_reader"
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val urlSource = remember(mediaUrl) {
        InAppMediaUrlUtils.classify(mediaUrl, hintType = "ARTICLE")
    }
    val hasAttachmentUrl = mediaUrl.isNotBlank()
    val hasRichBody = bodyText.isNotBlank() && bodyText.trim() != title.trim()
    val defaultToDocumentTab = hasAttachmentUrl && (
        urlSource == ResolvedMediaSource.PDF_DOCUMENT ||
            urlSource == ResolvedMediaSource.EMBED_GOOGLE_DRIVE ||
            !hasRichBody
        )
    var showDocumentTab by remember(id, mediaUrl) { mutableStateOf(defaultToDocumentTab) }
    var zoomedCoverUrl by remember { mutableStateOf<String?>(null) }

    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    val tts = remember(context, enableReadAloud) {
        if (!enableReadAloud) null else {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    engine?.language = Locale.US
                    engine?.setSpeechRate(0.84f)
                    engine?.setPitch(0.95f)
                    ttsReady = true
                }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    isSpeaking = true
                }

                override fun onDone(utteranceId: String?) {
                    isSpeaking = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isSpeaking = false
                }
            })
            engine
        }
    }

    DisposableEffect(tts, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                tts?.stop()
                isSpeaking = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            tts?.stop()
            tts?.shutdown()
        }
    }

    val speakableText = remember(title, postureCue, bodyText) {
        buildString {
            append(title)
            append(". ")
            if (postureCue.isNotBlank()) {
                append(postureCue)
                append(". ")
            }
            append(bodyText)
        }.trim()
    }

    Dialog(
        onDismissRequest = {
            tts?.stop()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler {
            tts?.stop()
            onDismiss()
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PortalCream)
                .safeDrawingPadding()
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PortalForest)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = category.uppercase(Locale.ENGLISH),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.9.sp,
                        color = PortalGoldLight
                    )
                    Text(
                        text = title,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = {
                        tts?.stop()
                        onDismiss()
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Close reader", tint = Color.White)
                    }
                }
            }

            if (hasAttachmentUrl && (hasRichBody || secondaryNotes.isNotBlank())) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PortalCream)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    ReaderTabChip(
                        label = "Article & Notes",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        selected = !showDocumentTab,
                        onClick = { showDocumentTab = false },
                        testTag = "${testTagPrefix}_tab_article",
                        modifier = Modifier.weight(1f)
                    )
                    ReaderTabChip(
                        label = if (urlSource == ResolvedMediaSource.PDF_DOCUMENT) "PDF Document" else "Attached Resource",
                        icon = Icons.Default.Description,
                        selected = showDocumentTab,
                        onClick = { showDocumentTab = true },
                        testTag = "${testTagPrefix}_tab_document",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (showDocumentTab && hasAttachmentUrl) {
                when (urlSource) {
                    ResolvedMediaSource.IMAGE -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(16.dp)
                        ) {
                            AsyncImage(
                                model = remember(context, mediaUrl) {
                                    MemberPhotoUtils.buildPhotoImageRequest(
                                        context = context,
                                        rawPhotoUri = mediaUrl,
                                        sizePx = 1280,
                                        crossfadeMs = 150
                                    )
                                },
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { zoomedCoverUrl = mediaUrl }
                            )
                        }
                    }
                    ResolvedMediaSource.PDF_DOCUMENT -> {
                        NativePdfDocumentViewer(
                            pdfUrl = mediaUrl,
                            title = title,
                            testTagPrefix = "${testTagPrefix}_pdf",
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(PortalForest)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                InAppLockedSecurityBadge(source = urlSource)
                            }
                            LockedInAppWebView(
                                rawUrl = mediaUrl,
                                darkChrome = false,
                                testTagPrefix = "${testTagPrefix}_doc_webview",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                        .widthIn(max = 680.dp)
                ) {
                    if (coverImageUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Pinch and zoom cover photo"
                                ) { zoomedCoverUrl = coverImageUrl }
                                .testTag("${testTagPrefix}_cover_zoom_button")
                        ) {
                            AsyncImage(
                                model = remember(context, coverImageUrl) {
                                    MemberPhotoUtils.buildPhotoImageRequest(
                                        context = context,
                                        rawPhotoUri = coverImageUrl,
                                        sizePx = 1280,
                                        crossfadeMs = 150
                                    )
                                },
                                contentDescription = "$title cover photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = "Zoom cover photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = title,
                        fontFamily = CormorantGaramondFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        color = BookTrialInk
                    )

                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = PortalEmerald,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 18.sp,
                            color = BookTrialInkSoft
                        )
                    }

                    if (postureCue.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PortalGoldSoft,
                            border = BorderStroke(1.dp, PortalBorderGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SelfImprovement,
                                    contentDescription = null,
                                    tint = PortalForest,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "SUGGESTED POSTURE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PortalForest,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = postureCue,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BookTrialInk
                                    )
                                }
                            }
                        }
                    }

                    if (enableReadAloud && speakableText.isNotBlank()) {
                        Button(
                            onClick = {
                                val engine = tts ?: return@Button
                                if (isSpeaking) {
                                    engine.stop()
                                    isSpeaking = false
                                } else if (ttsReady) {
                                    engine.speak(
                                        speakableText,
                                        TextToSpeech.QUEUE_FLUSH,
                                        null,
                                        "reader_tts_$id"
                                    )
                                }
                            },
                            enabled = ttsReady,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSpeaking) BookTrialClay else PortalForest,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("${testTagPrefix}_tts_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSpeaking) "Stop Voice Guidance" else "Read Aloud with Calm Voice",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (secondaryNotes.isNotBlank()) {
                        Text(
                            text = secondaryNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BookTrialInkSoft,
                            lineHeight = 22.sp
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BookTrialCardSurface,
                        border = BorderStroke(1.dp, PortalBorderGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FormattedArticleBody(
                            rawBody = bodyText.ifBlank { "No reading notes provided for this session." },
                            modifier = Modifier.padding(20.dp)
                        )
                    }

                    if (hasAttachmentUrl) {
                        Button(
                            onClick = { showDocumentTab = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PortalForest),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("${testTagPrefix}_open_doc_tab_button")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (urlSource == ResolvedMediaSource.PDF_DOCUMENT) {
                                    "Open PDF Reader In-App"
                                } else {
                                    "View Attached Document In-App"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    val coverUrlToZoom = zoomedCoverUrl
    if (coverUrlToZoom != null) {
        ZoomableImageViewerDialog(
            imageUrl = coverUrlToZoom,
            title = title,
            description = subtitle.ifBlank { secondaryNotes },
            category = category,
            onDismiss = { zoomedCoverUrl = null },
            testTagPrefix = "${testTagPrefix}_cover_zoom"
        )
    }
}

@Composable
private fun ReaderTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PortalForest else BookTrialCardSurface,
        border = BorderStroke(1.dp, if (selected) PortalForest else BookTrialBorder),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) PortalGoldLight else PortalForest,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else BookTrialInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FormattedArticleBody(
    rawBody: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(rawBody) {
        rawBody.replace("\r\n", "\n")
            .split('\n')
            .map { it.trimEnd() }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        blocks.forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> Spacer(modifier = Modifier.height(2.dp))
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## ").trim(),
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        lineHeight = 25.sp,
                        color = PortalForest
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = trimmed.removePrefix("# ").trim(),
                        fontFamily = CormorantGaramondFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        lineHeight = 29.sp,
                        color = BookTrialInk
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val bulletBody = trimmed.drop(2).trim()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = PortalGold
                        )
                        Text(
                            text = bulletBody,
                            style = MaterialTheme.typography.bodyLarge,
                            color = BookTrialInk,
                            lineHeight = 26.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    Text(
                        text = trimmed,
                        style = MaterialTheme.typography.bodyLarge,
                        color = BookTrialInk,
                        lineHeight = 27.sp
                    )
                }
            }
        }
    }
}

private sealed interface PdfLoadState {
    data object Loading : PdfLoadState
    data class Pages(val bitmaps: List<Bitmap>) : PdfLoadState
    data object WebFallback : PdfLoadState
    data class Error(val message: String) : PdfLoadState
}

@Composable
fun NativePdfDocumentViewer(
    pdfUrl: String,
    title: String,
    testTagPrefix: String = "pdf_viewer",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var reloadNonce by remember { mutableIntStateOf(0) }
    var loadState by remember(pdfUrl, reloadNonce) { mutableStateOf<PdfLoadState>(PdfLoadState.Loading) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(pdfUrl, reloadNonce) {
        loadState = PdfLoadState.Loading
        loadState = loadPdfPages(context, pdfUrl)
    }

    DisposableEffect(loadState) {
        val pages = (loadState as? PdfLoadState.Pages)?.bitmaps
        onDispose {
            pages?.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    when (val state = loadState) {
        PdfLoadState.Loading -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxSize()
                    .background(PortalCream)
                    .padding(24.dp)
            ) {
                CircularProgressIndicator(color = PortalForest, strokeWidth = 3.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Rendering PDF document in-app…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialInkSoft,
                    textAlign = TextAlign.Center
                )
            }
        }

        PdfLoadState.WebFallback -> {
            LockedInAppWebView(
                rawUrl = pdfUrl,
                darkChrome = false,
                testTagPrefix = "${testTagPrefix}_web_fallback",
                modifier = modifier.fillMaxSize()
            )
        }

        is PdfLoadState.Error -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxSize()
                    .background(PortalCream)
                    .padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = BookTrialClay,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BookTrialInk,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { reloadNonce++ },
                    colors = ButtonDefaults.buttonColors(containerColor = PortalForest),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${testTagPrefix}_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry Document", fontWeight = FontWeight.Bold)
                }
            }
        }

        is PdfLoadState.Pages -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFF2B2E2C))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (zoomScale * zoom).coerceIn(1f, 3.2f)
                            zoomScale = newScale
                            panOffset = if (newScale > 1.02f) {
                                Offset(panOffset.x + pan.x, panOffset.y + pan.y)
                            } else {
                                Offset.Zero
                            }
                        }
                    }
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = zoomScale,
                            scaleY = zoomScale,
                            translationX = panOffset.x,
                            translationY = panOffset.y
                        )
                        .testTag("${testTagPrefix}_pages")
                ) {
                    itemsIndexed(state.bitmaps) { index, bitmap ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "$title page ${index + 1}",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Page ${index + 1} of ${state.bitmaps.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BookTrialInkSoft,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (zoomScale > 1.05f) {
                    Surface(
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset PDF zoom", tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Reset Zoom", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

private suspend fun loadPdfPages(context: Context, pdfUrl: String): PdfLoadState = withContext(Dispatchers.IO) {
    runCatching {
        val rawTrimmed = pdfUrl.trim()
        if (MemberPhotoUtils.isUnreadableForeignLocalUri(context, rawTrimmed)) {
            return@withContext PdfLoadState.Error(
                "This PDF points to private device storage from the Studio device. Re-upload it via cloud storage or a shareable link in Studio."
            )
        }

        val normalized = MemberPhotoUtils.normalizeGeneralMediaSource(rawTrimmed, isImageMedia = false)
        val lower = normalized.lowercase(Locale.ENGLISH)
        val pfd: ParcelFileDescriptor = when {
            lower.startsWith("data:application/pdf") && lower.contains(";base64,") -> {
                val commaIdx = normalized.indexOf(',')
                if (commaIdx <= 0 || commaIdx >= normalized.lastIndex) {
                    return@withContext PdfLoadState.Error("Invalid embedded PDF payload.")
                }
                val b64 = normalized.substring(commaIdx + 1).replace("\\s+".toRegex(), "")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                if (bytes.size < 4 || String(bytes.copyOfRange(0, 4)) != "%PDF") {
                    return@withContext PdfLoadState.Error("Embedded document is not a valid PDF.")
                }
                val dir = File(context.cacheDir, "inapp_pdfs").apply { mkdirs() }
                val hash = MessageDigest.getInstance("SHA-256")
                    .digest(normalized.take(2048).toByteArray() + bytes.size.toString().toByteArray())
                    .joinToString("") { "%02x".format(it) }
                    .take(24)
                val cachedFile = File(dir, "$hash.pdf")
                if (!cachedFile.exists() || cachedFile.length() != bytes.size.toLong()) {
                    cachedFile.writeBytes(bytes)
                }
                ParcelFileDescriptor.open(cachedFile, ParcelFileDescriptor.MODE_READ_ONLY)
            }
            lower.startsWith("content://") -> {
                context.contentResolver.openFileDescriptor(Uri.parse(normalized), "r")
                    ?: return@withContext PdfLoadState.Error("Unable to open local PDF document.")
            }
            lower.startsWith("file://") -> {
                val path = Uri.parse(normalized).path ?: return@withContext PdfLoadState.Error("Invalid PDF file path.")
                val localFile = File(path)
                if (!localFile.exists()) {
                    return@withContext PdfLoadState.Error("Local PDF file was not found on this device.")
                }
                ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
            }
            lower.startsWith("http://") || lower.startsWith("https://") -> {
                val dir = File(context.cacheDir, "inapp_pdfs").apply { mkdirs() }
                val hash = MessageDigest.getInstance("SHA-256")
                    .digest(normalized.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                    .take(24)
                val cachedFile = File(dir, "$hash.pdf")
                if (!cachedFile.exists() || cachedFile.length() == 0L) {
                    var currentUrl = normalized
                    var downloaded = false
                    for (hop in 0 until 5) {
                        val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 15_000
                            readTimeout = 25_000
                            instanceFollowRedirects = false
                            setRequestProperty(
                                "User-Agent",
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                            )
                        }
                        try {
                            val code = conn.responseCode
                            if (code in 300..399) {
                                val location = conn.getHeaderField("Location")?.trim().orEmpty()
                                if (location.isBlank()) {
                                    return@withContext PdfLoadState.WebFallback
                                }
                                currentUrl = URL(URL(currentUrl), location).toString()
                                continue
                            }
                            if (code !in 200..299) {
                                return@withContext PdfLoadState.WebFallback
                            }
                            val contentType = conn.contentType.orEmpty().lowercase(Locale.ENGLISH)
                            if (contentType.contains("text/html")) {
                                return@withContext PdfLoadState.WebFallback
                            }
                            conn.inputStream.use { input ->
                                FileOutputStream(cachedFile).use { output ->
                                    input.copyTo(output)
                                }
                            }
                            downloaded = true
                            break
                        } finally {
                            conn.disconnect()
                        }
                    }
                    if (!downloaded) {
                        return@withContext PdfLoadState.WebFallback
                    }
                }
                val header = ByteArray(4)
                val readBytes = cachedFile.inputStream().use { it.read(header) }
                if (readBytes < 4 || String(header) != "%PDF") {
                    cachedFile.delete()
                    return@withContext PdfLoadState.WebFallback
                }
                ParcelFileDescriptor.open(cachedFile, ParcelFileDescriptor.MODE_READ_ONLY)
            }
            else -> return@withContext PdfLoadState.Error("Unsupported document link format.")
        }

        val rendered = mutableListOf<Bitmap>()
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = renderer.pageCount.coerceAtMost(40)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val targetWidth = 1240
                        val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val targetHeight = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        rendered.add(bmp)
                    }
                }
            }
        }

        if (rendered.isEmpty()) {
            PdfLoadState.Error("This PDF document contains no readable pages.")
        } else {
            PdfLoadState.Pages(rendered)
        }
    }.getOrElse { err ->
        PdfLoadState.Error(err.localizedMessage ?: "Unable to render PDF document inside the app.")
    }
}
