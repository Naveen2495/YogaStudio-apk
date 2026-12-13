package com.samyukthayoga.studio.ui.screens.mindfulness

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import com.samyukthayoga.studio.ui.components.InAppMediaUrlUtils
import com.samyukthayoga.studio.ui.components.ResolvedMediaSource
import com.samyukthayoga.studio.ui.components.ZoomableImageViewerDialog
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialClaySoft
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialInputSurface
import com.samyukthayoga.studio.ui.theme.BookTrialOlive
import com.samyukthayoga.studio.ui.theme.BookTrialOliveSoft
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import com.samyukthayoga.studio.ui.theme.PortalBorderGold
import com.samyukthayoga.studio.ui.theme.PortalEmerald
import com.samyukthayoga.studio.ui.theme.PortalForest
import com.samyukthayoga.studio.ui.theme.PortalForestCardEnd
import com.samyukthayoga.studio.ui.theme.PortalForestDeep
import com.samyukthayoga.studio.ui.theme.PortalGold
import com.samyukthayoga.studio.ui.theme.PortalGoldLight
import com.samyukthayoga.studio.ui.theme.PortalGoldSoft
import com.samyukthayoga.studio.ui.theme.StatusActive
import java.util.Locale

private val HeroShape = RoundedCornerShape(26.dp)
private val CardShape = RoundedCornerShape(22.dp)
private val SearchShape = RoundedCornerShape(16.dp)
private val PillShape = RoundedCornerShape(999.dp)
private val CtaShape = RoundedCornerShape(14.dp)
private val HeroBorderStroke = BorderStroke(1.dp, PortalGold.copy(alpha = 0.42f))
private val CardBorderStroke = BorderStroke(1.dp, BookTrialBorder)
private val VideoCardBorderStroke = HeroBorderStroke
private val SanctuaryCardBgBrush = Brush.verticalGradient(
    listOf(PortalForestDeep, PortalForest, PortalForestCardEnd)
)
private val CardImageScrimBrush = Brush.verticalGradient(
    listOf(
        Color.Black.copy(alpha = 0.24f),
        Color.Transparent,
        Color.Black.copy(alpha = 0.56f)
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MindfulnessScreen(
    viewModel: MindfulnessViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 3) }
    val listState = rememberLazyListState(prefetchStrategy = prefetchStrategy)

    var activeItem by remember { mutableStateOf<MindfulnessLibraryItem?>(null) }
    var coverZoomItem by remember { mutableStateOf<MindfulnessLibraryItem?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BookTrialCream)
    ) {
        val isWide = maxWidth >= 700.dp
        val rowPairs = remember(uiState.filteredItems, isWide) {
            if (isWide) uiState.filteredItems.chunked(2) else emptyList()
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = if (isWide) 24.dp else 16.dp,
                end = if (isWide) 24.dp else 16.dp,
                top = 14.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .testTag("mindfulness_list")
        ) {
            item(key = "hero", contentType = "hero") {
                MindfulnessHeroBanner(
                    totalCount = uiState.items.size,
                    audioCount = uiState.audioCount,
                    videoCount = uiState.videoCount,
                    imageCount = uiState.imageCount,
                    articleCount = uiState.articleCount,
                    guideCount = uiState.guideCount,
                    isLoading = uiState.isLoading,
                    hasError = uiState.errorMessage != null,
                    onRefresh = viewModel::retrySync,
                    modifier = Modifier.widthIn(max = 980.dp)
                )
            }

            item(key = "filters", contentType = "filters") {
                MindfulnessFilterSection(
                    searchQuery = uiState.searchQuery,
                    selectedType = uiState.selectedType,
                    selectedCategory = uiState.selectedCategory,
                    categories = uiState.availableCategories,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSelectType = viewModel::selectType,
                    onSelectCategory = viewModel::selectCategory,
                    modifier = Modifier.widthIn(max = 980.dp)
                )
            }

            when {
                uiState.isLoading -> {
                    item(key = "loading", contentType = "state") {
                        MindfulnessLoadingCard(modifier = Modifier.widthIn(max = 680.dp))
                    }
                }

                uiState.errorMessage != null -> {
                    item(key = "error", contentType = "state") {
                        MindfulnessErrorCard(
                            message = uiState.errorMessage.orEmpty(),
                            onRetry = viewModel::retrySync,
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                }

                uiState.items.isEmpty() -> {
                    item(key = "empty_studio", contentType = "state") {
                        MindfulnessEmptyLibraryCard(modifier = Modifier.widthIn(max = 680.dp))
                    }
                }

                uiState.filteredItems.isEmpty() -> {
                    item(key = "empty_filtered", contentType = "state") {
                        MindfulnessNoMatchesCard(
                            onClearFilters = viewModel::clearFilters,
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                }

                else -> {
                    item(key = "section_header", contentType = "header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 980.dp)
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (uiState.hasActiveFilters) {
                                    "Showing ${uiState.filteredItems.size} of ${uiState.items.size} sessions"
                                } else {
                                    "Studio Curated Sessions (${uiState.items.size})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = BookTrialInkSoft
                            )
                            if (uiState.hasActiveFilters) {
                                Surface(
                                    onClick = viewModel::clearFilters,
                                    shape = PillShape,
                                    color = BookTrialClaySoft,
                                    modifier = Modifier.testTag("mindfulness_clear_filters_chip")
                                ) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BookTrialClayDark,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isWide) {
                        items(
                            items = rowPairs,
                            key = { pair -> pair.joinToString("_") { it.id } },
                            contentType = { "card_row" }
                        ) { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 980.dp)
                            ) {
                                pair.forEach { item ->
                                    val onOpenFullscreen = remember(item.id) {
                                        { activeItem = item }
                                    }
                                    MindfulnessSessionCard(
                                        item = item,
                                        onOpen = onOpenFullscreen,
                                        onZoomCover = { coverZoomItem = item },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.filteredItems,
                            key = { it.id },
                            contentType = { "session_card" }
                        ) { item ->
                            val onOpenFullscreen = remember(item.id) {
                                { activeItem = item }
                            }
                            MindfulnessSessionCard(
                                item = item,
                                onOpen = onOpenFullscreen,
                                onZoomCover = { coverZoomItem = item },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    activeItem?.let { item ->
        val dismiss = { activeItem = null }
        val detectedSource = remember(item.id, item.mediaUrl, item.mediaType) {
            InAppMediaUrlUtils.classify(item.mediaUrl, hintType = item.mediaType.wireValue)
        }
        when {
            item.mediaType == MindfulnessMediaType.VIDEO ||
                detectedSource == ResolvedMediaSource.EMBED_YOUTUBE ||
                detectedSource == ResolvedMediaSource.EMBED_VIMEO ||
                detectedSource == ResolvedMediaSource.DIRECT_VIDEO -> MindfulnessVideoPlayerDialog(
                item = item,
                onDismiss = dismiss
            )

            item.mediaType == MindfulnessMediaType.AUDIO ||
                detectedSource == ResolvedMediaSource.EMBED_SOUNDCLOUD ||
                detectedSource == ResolvedMediaSource.EMBED_SPOTIFY ||
                detectedSource == ResolvedMediaSource.DIRECT_AUDIO -> MindfulnessAudioPlayerDialog(
                item = item,
                onDismiss = dismiss
            )

            detectedSource == ResolvedMediaSource.PDF_DOCUMENT ||
                item.mediaType == MindfulnessMediaType.ARTICLE ||
                item.mediaType == MindfulnessMediaType.GUIDE -> MindfulnessScriptReaderDialog(
                item = item,
                onDismiss = dismiss
            )

            item.mediaType == MindfulnessMediaType.IMAGE -> MindfulnessImageViewerDialog(
                item = item,
                onDismiss = dismiss
            )

            else -> MindfulnessScriptReaderDialog(
                item = item,
                onDismiss = dismiss
            )
        }
    }

    coverZoomItem?.let { item ->
        val url = item.previewImageUrl.ifBlank {
            if (item.mediaType == MindfulnessMediaType.VIDEO) {
                InAppMediaUrlUtils.extractYouTubeId(item.mediaUrl)
                    ?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
                    .orEmpty()
            } else ""
        }
        if (url.isNotBlank()) {
            ZoomableImageViewerDialog(
                imageUrl = url,
                title = item.title,
                description = item.description.ifBlank { item.subtitle },
                category = item.category,
                onDismiss = { coverZoomItem = null },
                testTagPrefix = "mindfulness_card_cover"
            )
        }
    }
}

@Composable
private fun MindfulnessHeroBanner(
    totalCount: Int,
    audioCount: Int,
    videoCount: Int,
    imageCount: Int,
    articleCount: Int,
    guideCount: Int,
    isLoading: Boolean,
    hasError: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = HeroShape,
        color = PortalForest,
        border = HeroBorderStroke,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {}
    ) {
        Box(modifier = Modifier.background(SanctuaryCardBgBrush)) {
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

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = onRefresh,
                        shape = PillShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("mindfulness_sync_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = PortalGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hasError -> BookTrialClay
                                                else -> StatusActive
                                            }
                                        )
                                )
                            }
                            Text(
                                text = when {
                                    hasError -> "RETRY SYNC"
                                    isLoading -> "SYNCING..."
                                    else -> "SYNC WITH STUDIO"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PortalGoldLight
                            )
                        }
                    }

                    if (!isLoading && totalCount > 0) {
                        Text(
                            text = if (totalCount == 1) "1 Session" else "$totalCount Sessions",
                            style = MaterialTheme.typography.labelMedium,
                            color = PortalGoldLight.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.mindfulness_hero_title),
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.mindfulness_hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        lineHeight = 20.sp
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HeroMetricPill(label = "Audio", count = audioCount, modifier = Modifier.weight(1f))
                    HeroMetricPill(label = "Video", count = videoCount, modifier = Modifier.weight(1f))
                    HeroMetricPill(label = "Image", count = imageCount, modifier = Modifier.weight(1f))
                    HeroMetricPill(label = "Article", count = articleCount, modifier = Modifier.weight(1f))
                    HeroMetricPill(label = "Guides", count = guideCount, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, PortalGold.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PortalGoldLight
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MindfulnessFilterSection(
    searchQuery: String,
    selectedType: MindfulnessMediaType?,
    selectedCategory: String,
    categories: List<String>,
    onSearchChange: (String) -> Unit,
    onSelectType: (MindfulnessMediaType?) -> Unit,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            shape = SearchShape,
            placeholder = {
                Text(
                    text = stringResource(R.string.mindfulness_search_hint),
                    color = BookTrialInkMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search mindfulness sessions",
                    tint = BookTrialInkSoft
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.testTag("mindfulness_search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = BookTrialInkSoft
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = BookTrialInputSurface,
                unfocusedContainerColor = BookTrialInputSurface,
                focusedBorderColor = PortalForest,
                unfocusedBorderColor = BookTrialBorder,
                focusedTextColor = BookTrialInk,
                unfocusedTextColor = BookTrialInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mindfulness_search_input")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            TypeFilterChip(
                label = "All",
                icon = Icons.Default.Spa,
                selected = selectedType == null,
                onClick = { onSelectType(null) },
                testTag = "mindfulness_filter_all"
            )
            MindfulnessMediaType.entries.forEach { type ->
                TypeFilterChip(
                    label = type.filterLabel,
                    icon = iconForMediaType(type),
                    selected = selectedType == type,
                    onClick = { onSelectType(type) },
                    testTag = "mindfulness_filter_${type.wireValue.lowercase(Locale.ENGLISH)}"
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategory == category
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = PillShape,
                    color = if (isSelected) BookTrialClay else BookTrialCardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) BookTrialClay else BookTrialBorder
                    ),
                    modifier = Modifier.testTag("mindfulness_category_${category.lowercase(Locale.ENGLISH).replace(" ", "_")}")
                ) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else BookTrialInkSoft,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeFilterChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = if (selected) PortalForest else BookTrialCardSurface,
        border = BorderStroke(
            1.dp,
            if (selected) PortalForest else PortalBorderGold
        ),
        modifier = Modifier
            .height(40.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) PortalGoldLight else PortalForest,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else BookTrialInk
            )
        }
    }
}

@Composable
private fun MindfulnessSessionCard(
    item: MindfulnessLibraryItem,
    onOpen: () -> Unit,
    onZoomCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = remember(item.mediaType) { cardPaletteFor(item.mediaType) }
    val resolvedCoverUrl = remember(item.id, item.previewImageUrl, item.mediaUrl, item.mediaType) {
        item.previewImageUrl.ifBlank {
            if (item.mediaType == MindfulnessMediaType.VIDEO) {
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
    val isVideo = item.mediaType == MindfulnessMediaType.VIDEO

    Surface(
        onClick = onOpen,
        shape = CardShape,
        color = if (isVideo) PortalForest else BookTrialCardSurface,
        border = if (isVideo) VideoCardBorderStroke else CardBorderStroke,
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {}
            .testTag("mindfulness_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .background(palette.headerBrush)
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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CardImageScrimBrush)
                    )
                } else {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val ringStroke = Stroke(width = 1.4.dp.toPx())
                                val ringColors = listOf(
                                    palette.accent.copy(alpha = 0.125f),
                                    palette.accent.copy(alpha = 0.09f),
                                    palette.accent.copy(alpha = 0.055f)
                                )
                                val baseRadius = size.minDimension * 0.24f
                                onDrawBehind {
                                    for (i in ringColors.indices) {
                                        drawCircle(
                                            color = ringColors[i],
                                            radius = baseRadius * (i + 1),
                                            center = center,
                                            style = ringStroke
                                        )
                                    }
                                }
                            }
                    )
                }

                // Centered frosted media glyph
                Surface(
                    onClick = onOpen,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = if (hasVisibleCover) 0.52f else 0.26f),
                    border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.78f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                        .testTag("mindfulness_play_button_${item.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (item.mediaType) {
                                MindfulnessMediaType.AUDIO -> Icons.Default.Headphones
                                MindfulnessMediaType.VIDEO -> Icons.Default.PlayArrow
                                MindfulnessMediaType.IMAGE -> Icons.Default.Image
                                MindfulnessMediaType.ARTICLE -> Icons.Default.Article
                                MindfulnessMediaType.GUIDE -> Icons.AutoMirrored.Filled.MenuBook
                            },
                            contentDescription = item.mediaType.ctaLabel,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                    // Top-left media badge + top-right duration badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Surface(
                            shape = PillShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = iconForMediaType(item.mediaType),
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = item.mediaType.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White
                                )
                            }
                        }

                        if (item.durationLabel.isNotBlank()) {
                            Surface(
                                shape = PillShape,
                                color = Color.Black.copy(alpha = 0.56f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = PortalGoldLight,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = item.durationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Bottom-right cover photo pinch-to-zoom badge
                    if (item.mediaType != MindfulnessMediaType.VIDEO && hasVisibleCover) {
                        Surface(
                            onClick = onZoomCover,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(48.dp)
                                .testTag("mindfulness_cover_zoom_${item.id}")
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
                }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isVideo) Modifier.background(SanctuaryCardBgBrush) else Modifier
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.category.uppercase(Locale.ENGLISH),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = if (isVideo) PortalGoldLight else palette.eyebrowColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.sanskritTag.isNotBlank()) {
                            Surface(
                                shape = PillShape,
                                color = if (isVideo) Color.White.copy(alpha = 0.14f) else PortalGoldSoft,
                                border = if (isVideo) BorderStroke(1.dp, PortalGold.copy(alpha = 0.45f)) else null
                            ) {
                                Text(
                                    text = item.sanskritTag.uppercase(Locale.ENGLISH),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (isVideo) PortalGoldLight else PortalForest,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = item.title,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        color = if (isVideo) Color.White else BookTrialInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isVideo) Color.White.copy(alpha = 0.86f) else BookTrialInkSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val summary = item.description.ifBlank { item.guidanceScript }
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isVideo) Color.White.copy(alpha = 0.86f) else BookTrialInkSoft,
                            lineHeight = 19.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (item.instructor.isNotBlank() || item.postureCue.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            if (item.instructor.isNotBlank()) {
                                MetaChip(
                                    icon = Icons.Default.Person,
                                    text = item.instructor,
                                    containerColor = if (isVideo) Color.White.copy(alpha = 0.14f) else BookTrialOliveSoft,
                                    contentColor = if (isVideo) PortalGoldLight else PortalForest
                                )
                            }
                            if (item.postureCue.isNotBlank()) {
                                MetaChip(
                                    icon = Icons.Default.SelfImprovement,
                                    text = item.postureCue,
                                    containerColor = if (isVideo) Color.White.copy(alpha = 0.14f) else PortalGoldSoft,
                                    contentColor = if (isVideo) PortalGoldLight else BookTrialInk
                                )
                            }
                        }
                    }

                    if (item.mediaType != MindfulnessMediaType.VIDEO) {
                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = onOpen,
                            shape = CtaShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("mindfulness_open_button_${item.id}")
                        ) {
                            Icon(
                                imageVector = iconForMediaType(item.mediaType),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.mediaType.ctaLabel,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = PillShape,
        color = containerColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MindfulnessLoadingCard(modifier: Modifier = Modifier) {
    Surface(
        shape = CardShape,
        color = BookTrialCardSurface,
        border = BorderStroke(1.dp, BookTrialBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 40.dp)
        ) {
            CircularProgressIndicator(
                color = PortalForest,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = stringResource(R.string.mindfulness_loading_title),
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                color = BookTrialInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.mindfulness_loading_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInkSoft,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MindfulnessErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CardShape,
        color = BookTrialCardSurface,
        border = BorderStroke(1.dp, BookTrialClay.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = BookTrialClay,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "Could not load studio sessions",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                color = BookTrialInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInkSoft,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                shape = CtaShape,
                colors = ButtonDefaults.buttonColors(containerColor = PortalForest),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("mindfulness_retry_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry Sync", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MindfulnessEmptyLibraryCard(modifier: Modifier = Modifier) {
    Surface(
        shape = CardShape,
        color = BookTrialCardSurface,
        border = BorderStroke(1.dp, PortalBorderGold),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 34.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = PortalGoldSoft,
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.SelfImprovement,
                        contentDescription = null,
                        tint = PortalForest,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.mindfulness_empty_title),
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                color = BookTrialInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.mindfulness_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = BookTrialInkSoft,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                MindfulnessMediaType.entries.forEach { type ->
                    MetaChip(
                        icon = iconForMediaType(type),
                        text = type.filterLabel,
                        containerColor = BookTrialOliveSoft,
                        contentColor = PortalForest
                    )
                }
            }
        }
    }
}

@Composable
private fun MindfulnessNoMatchesCard(
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CardShape,
        color = BookTrialCardSurface,
        border = BorderStroke(1.dp, BookTrialBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = "No matching mindfulness sessions",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                color = BookTrialInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Try a different keyword, media type, or practice category.",
                style = MaterialTheme.typography.bodySmall,
                color = BookTrialInkSoft,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onClearFilters,
                shape = CtaShape,
                border = BorderStroke(1.dp, BookTrialClay),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("mindfulness_empty_clear_filters_button")
            ) {
                Text("Clear Filters", color = BookTrialClay, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class MindfulnessCardPalette(
    val headerBrush: Brush,
    val accent: Color,
    val eyebrowColor: Color,
    val ctaColor: Color
)

private fun cardPaletteFor(type: MindfulnessMediaType): MindfulnessCardPalette = when (type) {
    MindfulnessMediaType.AUDIO -> MindfulnessCardPalette(
        headerBrush = Brush.linearGradient(listOf(Color(0xFF122C2A), Color(0xFF1F4E49))),
        accent = PortalGoldLight,
        eyebrowColor = PortalEmerald,
        ctaColor = PortalForest
    )

    MindfulnessMediaType.VIDEO -> MindfulnessCardPalette(
        headerBrush = Brush.linearGradient(listOf(Color(0xFF3A1D12), Color(0xFF6B3220))),
        accent = BookTrialClaySoft,
        eyebrowColor = BookTrialClay,
        ctaColor = BookTrialClay
    )

    MindfulnessMediaType.IMAGE -> MindfulnessCardPalette(
        headerBrush = Brush.linearGradient(listOf(Color(0xFF2E381F), Color(0xFF4F5E34))),
        accent = PortalGoldLight,
        eyebrowColor = BookTrialOlive,
        ctaColor = Color(0xFF4F5E34)
    )

    MindfulnessMediaType.ARTICLE -> MindfulnessCardPalette(
        headerBrush = Brush.linearGradient(listOf(Color(0xFF3E2218), Color(0xFF6B3A26))),
        accent = PortalGoldLight,
        eyebrowColor = BookTrialClayDark,
        ctaColor = BookTrialClayDark
    )

    MindfulnessMediaType.GUIDE -> MindfulnessCardPalette(
        headerBrush = Brush.linearGradient(listOf(Color(0xFF231E3A), Color(0xFF3B335E))),
        accent = PortalGoldLight,
        eyebrowColor = Color(0xFF4C3F78),
        ctaColor = Color(0xFF3B335E)
    )
}

private fun iconForMediaType(type: MindfulnessMediaType): ImageVector = when (type) {
    MindfulnessMediaType.AUDIO -> Icons.Default.Headphones
    MindfulnessMediaType.VIDEO -> Icons.Default.Videocam
    MindfulnessMediaType.IMAGE -> Icons.Default.Image
    MindfulnessMediaType.ARTICLE -> Icons.Default.Article
    MindfulnessMediaType.GUIDE -> Icons.AutoMirrored.Filled.MenuBook
}
