package com.samyukthayoga.studio.ui.screens.studymaterials

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.InAppMediaUrlUtils
import com.samyukthayoga.studio.ui.components.ResolvedMediaSource
import com.samyukthayoga.studio.ui.components.ZoomableImageViewerDialog
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipBorder
import com.samyukthayoga.studio.ui.components.bookTrialFilterChipColors
import com.samyukthayoga.studio.ui.components.bookTrialOutlinedFieldColors
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialCreamDeep
import com.samyukthayoga.studio.ui.theme.BookTrialHeroGlow
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.CormorantGaramondFontFamily
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalForestCardEnd
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import com.samyukthayoga.studio.ui.theme.SageDeep

private val StudyHeroBrush = Brush.linearGradient(listOf(BookTrialHeroGlow, BookTrialCream, BookTrialCreamDeep))
private val StudyVideoCardBgBrush = Brush.verticalGradient(listOf(PortalForestDeep, PortalForest, PortalForestCardEnd))
private val StudyChipShape = RoundedCornerShape(14.dp)
private val StudyFieldShape = RoundedCornerShape(14.dp)
private val StudyCardShape = RoundedCornerShape(20.dp)
private val StudyEmptyCardShape = RoundedCornerShape(22.dp)
private val StudyPillShape = RoundedCornerShape(999.dp)
private val StudyBtnShape = RoundedCornerShape(12.dp)
private val StudyBorderStroke = BorderStroke(1.dp, BookTrialBorder)
private val StudyVideoBorderStroke = BorderStroke(1.dp, PortalGold.copy(alpha = 0.42f))
private val StudyBtnBorder = BorderStroke(1.dp, BookTrialClay)
private val StudyPlayBorder = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f))
private val StudyVideoThumbBrush = Brush.linearGradient(colors = listOf(BookTrialInk, BookTrialClayDark))
private val StudyAudioThumbBrush = Brush.linearGradient(colors = listOf(PortalForestDeep, PortalForest))
private val StudyGuideThumbBrush = Brush.linearGradient(colors = listOf(BookTrialCreamDeep, BookTrialClaySoft))
private val StudyArticleThumbBrush = Brush.linearGradient(colors = listOf(Color(0xFF3E2218), Color(0xFF6B3A26)))
private val StudyZoomBadgeBg = Color.Black.copy(alpha = 0.55f)
private val StudyPlayBadgeBg = Color.White.copy(alpha = 0.22f)
private val StudyDurationBadgeBg = Color.Black.copy(alpha = 0.65f)

private val StudyTypeFilterOptions = listOf(
    null to "All Media",
    StudyMediaType.VIDEO to "Videos",
    StudyMediaType.IMAGE to "Images",
    StudyMediaType.AUDIO to "Audio",
    StudyMediaType.ARTICLE to "Articles",
    StudyMediaType.GUIDE to "Guides"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudyMaterialsScreen(
    viewModel: StudyMaterialsViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 3) }
    val listState = rememberLazyListState(prefetchStrategy = prefetchStrategy)

    var activeViewerItem by remember { mutableStateOf<StudyMaterialItem?>(null) }
    var coverZoomItem by remember { mutableStateOf<StudyMaterialItem?>(null) }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    val openMaterialViewer: (StudyMaterialItem) -> Unit = remember {
        { item -> activeViewerItem = item }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BookTrialScreenGradient)
    ) {
        val useTwoColumns = maxWidth >= 700.dp
        val filtered = state.filteredItems
        val rows = remember(filtered, useTwoColumns) {
            if (useTwoColumns) filtered.chunked(2) else emptyList()
        }

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("study_materials_list")
        ) {
            item(key = "study_hero", contentType = "hero") {
                StudyMaterialsHeroHeader(
                    totalCount = state.allItems.size,
                    videoCount = state.videoCount,
                    imageCount = state.imageCount,
                    audioCount = state.audioCount,
                    articleCount = state.articleCount,
                    guideCount = state.guideCount,
                    isLoading = state.isLoading,
                    onRefresh = viewModel::retrySync
                )
            }

            item(key = "study_filters", contentType = "filters") {
                StudyFilterSection(
                    searchQuery = state.searchQuery,
                    selectedType = state.selectedTypeFilter,
                    selectedCategory = state.selectedCategory,
                    categories = state.availableCategories,
                    onSearchChange = viewModel::setSearchQuery,
                    onSelectType = viewModel::setTypeFilter,
                    onSelectCategory = viewModel::setCategoryFilter
                )
            }

            if (filtered.isEmpty()) {
                item(key = "study_empty", contentType = "empty") {
                    StudyEmptyStateCard(
                        hasAnyMaterials = state.allItems.isNotEmpty(),
                        isLoading = state.isLoading,
                        onClearFilters = viewModel::clearFilters,
                        onRefresh = viewModel::retrySync,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else if (useTwoColumns) {
                items(
                    items = rows,
                    key = { row -> row.joinToString("_") { it.id } },
                    contentType = { "study_card_row" }
                ) { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        rowItems.forEach { item ->
                            val onOpen = remember(openMaterialViewer, item) {
                                { openMaterialViewer(item) }
                            }
                            StudyMaterialCard(
                                item = item,
                                onOpen = onOpen,
                                onZoomCover = { coverZoomItem = item },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(
                    items = filtered,
                    key = { it.id },
                    contentType = { "study_card" }
                ) { item ->
                    val onOpen = remember(openMaterialViewer, item) {
                        { openMaterialViewer(item) }
                    }
                    StudyMaterialCard(
                        item = item,
                        onOpen = onOpen,
                        onZoomCover = { coverZoomItem = item },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    val viewingItem = activeViewerItem
    if (viewingItem != null) {
        val detectedSource = remember(viewingItem.id, viewingItem.mediaUrl, viewingItem.mediaType) {
            InAppMediaUrlUtils.classify(viewingItem.mediaUrl, hintType = viewingItem.mediaType.wireValue)
        }
        when {
            viewingItem.mediaType == StudyMediaType.VIDEO ||
                detectedSource == ResolvedMediaSource.EMBED_YOUTUBE ||
                detectedSource == ResolvedMediaSource.EMBED_VIMEO ||
                detectedSource == ResolvedMediaSource.DIRECT_VIDEO -> StudyVideoPlayerDialog(
                item = viewingItem,
                onDismiss = { activeViewerItem = null }
            )
            viewingItem.mediaType == StudyMediaType.AUDIO ||
                detectedSource == ResolvedMediaSource.EMBED_SOUNDCLOUD ||
                detectedSource == ResolvedMediaSource.EMBED_SPOTIFY ||
                detectedSource == ResolvedMediaSource.DIRECT_AUDIO -> StudyAudioPlayerDialog(
                item = viewingItem,
                onDismiss = { activeViewerItem = null }
            )
            detectedSource == ResolvedMediaSource.PDF_DOCUMENT ||
                viewingItem.mediaType == StudyMediaType.ARTICLE ||
                viewingItem.mediaType == StudyMediaType.GUIDE -> StudyGuideReaderDialog(
                item = viewingItem,
                onDismiss = { activeViewerItem = null }
            )
            viewingItem.mediaType == StudyMediaType.IMAGE -> StudyImageViewerDialog(
                item = viewingItem,
                onDismiss = { activeViewerItem = null }
            )
            else -> StudyGuideReaderDialog(
                item = viewingItem,
                onDismiss = { activeViewerItem = null }
            )
        }
    }

    coverZoomItem?.let { item ->
        val url = item.previewImageUrl.ifBlank {
            if (item.mediaType == StudyMediaType.VIDEO) {
                InAppMediaUrlUtils.extractYouTubeId(item.mediaUrl)
                    ?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
                    .orEmpty()
            } else ""
        }
        if (url.isNotBlank()) {
            ZoomableImageViewerDialog(
                imageUrl = url,
                title = item.title,
                description = item.description,
                category = item.category,
                onDismiss = { coverZoomItem = null },
                testTagPrefix = "study_card_cover"
            )
        }
    }
}

@Composable
private fun StudyMaterialsHeroHeader(
    totalCount: Int,
    videoCount: Int,
    imageCount: Int,
    audioCount: Int,
    articleCount: Int,
    guideCount: Int,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudyHeroBrush)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "SAMYUKTHA YOGA · STUDY LIBRARY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                    color = BookTrialClayDark
                )

                Surface(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(999.dp),
                    color = BookTrialCardSurface,
                    border = BorderStroke(1.dp, BookTrialClaySoft),
                    modifier = Modifier.testTag("study_sync_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = BookTrialClay,
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Sync study materials",
                                tint = BookTrialClay,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (isLoading) "Syncing..." else "Sync Studio",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BookTrialClayDark
                        )
                    }
                }
            }

            Text(
                text = "Yoga Study & Practice Materials",
                fontFamily = CormorantGaramondFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                lineHeight = 35.sp,
                color = BookTrialInk,
                modifier = Modifier.testTag("study_page_title")
            )
            Text(
                text = "Access posture alignment tutorials, breathing mechanics, visual anatomy charts, audio tracks, and sequence guides uploaded directly by your studio instructors.",
                style = MaterialTheme.typography.bodyMedium,
                color = BookTrialInkSoft,
                lineHeight = 21.sp
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                StudyStatChip(label = "Total", value = "$totalCount", modifier = Modifier.width(64.dp))
                StudyStatChip(label = "Videos", value = "$videoCount", modifier = Modifier.width(64.dp))
                StudyStatChip(label = "Images", value = "$imageCount", modifier = Modifier.width(64.dp))
                StudyStatChip(label = "Audio", value = "$audioCount", modifier = Modifier.width(64.dp))
                StudyStatChip(label = "Articles", value = "$articleCount", modifier = Modifier.width(66.dp))
                StudyStatChip(label = "Guides", value = "$guideCount", modifier = Modifier.width(64.dp))
            }
        }
        HorizontalDivider(color = BookTrialBorder)
    }
}

@Composable
private fun StudyStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = StudyChipShape,
        color = BookTrialCardSurface,
        border = StudyBorderStroke,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                text = value,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = BookTrialInk
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = BookTrialInkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudyFilterSection(
    searchQuery: String,
    selectedType: StudyMediaType?,
    selectedCategory: String,
    categories: List<String>,
    onSearchChange: (String) -> Unit,
    onSelectType: (StudyMediaType?) -> Unit,
    onSelectCategory: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            shape = StudyFieldShape,
            colors = bookTrialOutlinedFieldColors(),
            placeholder = { Text("Search asanas, videos, audio, guides...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search study materials"
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("study_search_input")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(StudyTypeFilterOptions, key = { it.second }) { (type, label) ->
                val selected = selectedType == type
                FilterChip(
                    selected = selected,
                    onClick = { onSelectType(type) },
                    label = { Text(label) },
                    colors = bookTrialFilterChipColors(),
                    border = bookTrialFilterChipBorder(selected),
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories, key = { it }) { category ->
                val selected = selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category) },
                    colors = bookTrialFilterChipColors(
                        selectedContainerColor = SageDeep,
                        selectedLabelColor = Color.White
                    ),
                    border = bookTrialFilterChipBorder(selected, selectedBorderColor = SageDeep),
                    modifier = Modifier.heightIn(min = 44.dp)
                )
            }
        }
    }
}

@Composable
private fun StudyMaterialCard(
    item: StudyMaterialItem,
    onOpen: () -> Unit,
    onZoomCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedCoverUrl = remember(item.id, item.previewImageUrl, item.mediaUrl, item.mediaType) {
        item.previewImageUrl.ifBlank {
            if (item.mediaType == StudyMediaType.VIDEO) {
                InAppMediaUrlUtils.extractYouTubeId(item.mediaUrl)
                    ?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
                    .orEmpty()
            } else ""
        }
    }
    val coverRequest = remember(context, item.id, resolvedCoverUrl) {
        if (resolvedCoverUrl.isNotBlank()) {
            MemberPhotoUtils.buildPhotoImageRequest(
                context = context,
                rawPhotoUri = resolvedCoverUrl,
                versionKey = item.id,
                sizePx = 720,
                crossfadeMs = 120
            )
        } else null
    }
    var coverLoadFailed by remember(item.id, resolvedCoverUrl) { mutableStateOf(false) }
    val hasVisibleCover = coverRequest != null && !coverLoadFailed
    val isVideo = item.mediaType == StudyMediaType.VIDEO

    Surface(
        onClick = onOpen,
        shape = StudyCardShape,
        color = if (isVideo) PortalForest else BookTrialCardSurface,
        border = if (isVideo) StudyVideoBorderStroke else StudyBorderStroke,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {}
            .testTag("study_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(BookTrialInk)
            ) {
                if (hasVisibleCover) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        onError = { coverLoadFailed = true },
                        onSuccess = { coverLoadFailed = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                when (item.mediaType) {
                    StudyMediaType.IMAGE -> {
                        if (!hasVisibleCover) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(StudyGuideThumbBrush)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "Study image",
                                    tint = BookTrialClayDark,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        if (hasVisibleCover) {
                            Surface(
                                onClick = onZoomCover,
                                shape = CircleShape,
                                color = StudyZoomBadgeBg,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .size(48.dp)
                                    .testTag("study_cover_zoom_${item.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = "Zoom image",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    StudyMediaType.VIDEO -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (!hasVisibleCover) Modifier.background(StudyVideoThumbBrush) else Modifier.background(Color.Black.copy(alpha = 0.22f))
                                )
                        ) {
                            Surface(
                                onClick = onOpen,
                                shape = CircleShape,
                                color = StudyPlayBadgeBg,
                                border = StudyPlayBorder,
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("study_play_button_${item.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = item.mediaType.ctaLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                    StudyMediaType.AUDIO -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (!hasVisibleCover) Modifier.background(StudyAudioThumbBrush) else Modifier.background(Color.Black.copy(alpha = 0.22f))
                                )
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PortalGold.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.65f)),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Headphones,
                                        contentDescription = item.mediaType.ctaLabel,
                                        tint = PortalGold,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                    StudyMediaType.ARTICLE -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (!hasVisibleCover) Modifier.background(StudyArticleThumbBrush) else Modifier.background(Color.Black.copy(alpha = 0.22f))
                                )
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.55f)),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Article,
                                        contentDescription = "Study article or PDF",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                    StudyMediaType.GUIDE -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (!hasVisibleCover) Modifier.background(StudyGuideThumbBrush) else Modifier.background(Color.Black.copy(alpha = 0.22f))
                                )
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = BookTrialClay.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, BookTrialClay.copy(alpha = 0.5f)),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = "Study guide",
                                        tint = if (!hasVisibleCover) BookTrialClayDark else Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (item.mediaType != StudyMediaType.IMAGE && item.mediaType != StudyMediaType.VIDEO && hasVisibleCover) {
                    Surface(
                        onClick = onZoomCover,
                        shape = CircleShape,
                        color = StudyZoomBadgeBg,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(48.dp)
                            .testTag("study_cover_zoom_${item.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = "Pinch and zoom cover photo",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        val badgeColor = when (item.mediaType) {
                            StudyMediaType.VIDEO -> BookTrialClay
                            StudyMediaType.IMAGE -> SageDeep
                            StudyMediaType.AUDIO -> PortalForest
                            StudyMediaType.ARTICLE -> Color(0xFF6B3A26)
                            StudyMediaType.GUIDE -> BookTrialClayDark
                        }
                        Surface(
                            shape = StudyPillShape,
                            color = badgeColor
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = when (item.mediaType) {
                                        StudyMediaType.VIDEO -> Icons.Default.PlayCircleOutline
                                        StudyMediaType.IMAGE -> Icons.Default.Image
                                        StudyMediaType.AUDIO -> Icons.Default.Headphones
                                        StudyMediaType.ARTICLE -> Icons.Default.Article
                                        StudyMediaType.GUIDE -> Icons.AutoMirrored.Filled.MenuBook
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = item.mediaType.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        if (item.durationLabel.isNotBlank()) {
                            Surface(
                                shape = StudyPillShape,
                                color = StudyDurationBadgeBg
                            ) {
                                Text(
                                    text = item.durationLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isVideo) Modifier.background(StudyVideoCardBgBrush) else Modifier
                    )
            ) {
                if (isVideo) {
                    Spacer(
                        modifier = Modifier
                            .matchParentSize()
                            .drawWithCache {
                                val glowCenter = Offset(size.width * 0.88f, size.height * 0.2f)
                                val glowRadius = size.maxDimension * 0.55f
                                val glowBrush = Brush.radialGradient(
                                    colors = listOf(PortalGold.copy(alpha = 0.22f), Color.Transparent),
                                    center = glowCenter,
                                    radius = glowRadius
                                )
                                val ringStroke = Stroke(width = 1.dp.toPx())
                                val ringColors = listOf(
                                    PortalGold.copy(alpha = 0.085f),
                                    PortalGold.copy(alpha = 0.06f),
                                    PortalGold.copy(alpha = 0.035f)
                                )
                                val baseRadius = size.minDimension * 0.28f
                                onDrawBehind {
                                    drawCircle(
                                        brush = glowBrush,
                                        center = glowCenter,
                                        radius = glowRadius
                                    )
                                    for (i in ringColors.indices) {
                                        drawCircle(
                                            color = ringColors[i],
                                            radius = baseRadius * (i + 1),
                                            center = glowCenter,
                                            style = ringStroke
                                        )
                                    }
                                }
                            }
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isVideo) PortalGoldLight else BookTrialClayDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = item.dateDisplay,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isVideo) PortalGoldLight.copy(alpha = 0.9f) else BookTrialInkMuted
                        )
                    }

                    Text(
                        text = item.title,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        color = if (isVideo) Color.White else BookTrialInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.subtitle.isNotBlank() && !item.subtitle.equals(item.description, ignoreCase = true)) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isVideo) PortalGoldLight else BookTrialClayDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isVideo) Color.White.copy(alpha = 0.86f) else BookTrialInkSoft,
                            lineHeight = 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val metaCaption = remember(item.level, item.author) {
                        listOfNotNull(
                            item.level.takeIf { it.isNotBlank() },
                            item.author.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                    }
                    if (metaCaption.isNotBlank()) {
                        Text(
                            text = metaCaption,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isVideo) PortalGoldLight.copy(alpha = 0.85f) else BookTrialInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyEmptyStateCard(
    hasAnyMaterials: Boolean,
    isLoading: Boolean,
    onClearFilters: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = StudyEmptyCardShape,
        color = BookTrialCardSurface,
        border = StudyBorderStroke,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = if (hasAnyMaterials) Icons.Default.Search else Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = BookTrialClay,
                modifier = Modifier.size(46.dp)
            )
            Text(
                text = if (hasAnyMaterials) "No matching study materials" else "Study Library is Syncing",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = BookTrialInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (hasAnyMaterials) {
                    "Try adjusting your search terms or media filter to find what you are looking for."
                } else {
                    "Your studio instructors can upload video posture guides, visual charts, and audio tracks from the Studio App. Tap below to check for newly published content."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = BookTrialInkSoft,
                textAlign = TextAlign.Center
            )
            if (hasAnyMaterials) {
                OutlinedButton(
                    onClick = onClearFilters,
                    shape = StudyBtnShape,
                    border = StudyBtnBorder,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BookTrialClayDark)
                ) {
                    Text("Clear Filters", fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onRefresh,
                    shape = StudyBtnShape,
                    border = StudyBtnBorder,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BookTrialClayDark)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Sync with Studio", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
