package com.samyukthayoga.studio.ui.screens.mindfulness

import androidx.compose.runtime.Immutable
import com.samyukthayoga.studio.data.model.MindfulnessMaterialEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class MindfulnessMediaType(
    val wireValue: String,
    val badgeLabel: String,
    val filterLabel: String,
    val ctaLabel: String
) {
    AUDIO(
        wireValue = "AUDIO",
        badgeLabel = "AUDIO",
        filterLabel = "Audio",
        ctaLabel = "Listen Now"
    ),
    VIDEO(
        wireValue = "VIDEO",
        badgeLabel = "VIDEO",
        filterLabel = "Video",
        ctaLabel = "Watch Session"
    ),
    IMAGE(
        wireValue = "IMAGE",
        badgeLabel = "IMAGE",
        filterLabel = "Image",
        ctaLabel = "View Image"
    ),
    ARTICLE(
        wireValue = "ARTICLE",
        badgeLabel = "ARTICLE",
        filterLabel = "Article",
        ctaLabel = "Read Article"
    ),
    GUIDE(
        wireValue = "GUIDE",
        badgeLabel = "GUIDE",
        filterLabel = "Guides",
        ctaLabel = "Read & Listen"
    );

    companion object {
        fun fromWire(raw: String): MindfulnessMediaType {
            return when (raw.trim().uppercase(Locale.ENGLISH)) {
                "AUDIO" -> AUDIO
                "VIDEO" -> VIDEO
                "IMAGE", "PHOTO", "VISUAL", "CHART" -> IMAGE
                "ARTICLE", "PDF", "DOC", "DOCUMENT" -> ARTICLE
                "GUIDE", "SCRIPT" -> GUIDE
                else -> AUDIO
            }
        }
    }
}

@Immutable
data class MindfulnessLibraryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val guidanceScript: String,
    val category: String,
    val mediaType: MindfulnessMediaType,
    val mediaUrl: String,
    val thumbnailUrl: String,
    val durationLabel: String,
    val instructor: String,
    val postureCue: String,
    val sanskritTag: String,
    val level: String = "",
    val sourceKind: String,
    val uploadedDateLabel: String,
    val createdAtSeconds: Long
) {
    val isWebVideoPage: Boolean
        get() {
            val lower = mediaUrl.lowercase(Locale.ENGLISH)
            return lower.contains("youtube.com") ||
                lower.contains("youtu.be") ||
                lower.contains("vimeo.com") ||
                lower.contains("drive.google.com") ||
                lower.contains("instagram.com")
        }

    val isWebAudioPage: Boolean
        get() {
            val lower = mediaUrl.lowercase(Locale.ENGLISH)
            return lower.contains("spotify.com") ||
                lower.contains("soundcloud.com") ||
                lower.contains("youtube.com") ||
                lower.contains("youtu.be") ||
                lower.contains("drive.google.com") ||
                lower.contains("music.apple.com")
        }

    val previewImageUrl: String
        get() = when {
            thumbnailUrl.isNotBlank() -> thumbnailUrl
            mediaType == MindfulnessMediaType.IMAGE && mediaUrl.isNotBlank() -> mediaUrl
            else -> ""
        }

    val readableBody: String
        get() = when {
            guidanceScript.isNotBlank() -> guidanceScript
            description.isNotBlank() -> description
            else -> subtitle
        }

    val searchableText: String
        get() = buildString {
            append(title)
            append(' ')
            append(subtitle)
            append(' ')
            append(description)
            append(' ')
            append(category)
            append(' ')
            append(instructor)
            append(' ')
            append(postureCue)
            append(' ')
            append(sanskritTag)
            append(' ')
            append(level)
            append(' ')
            append(mediaType.filterLabel)
        }.lowercase(Locale.ENGLISH)
}

@Immutable
data class MindfulnessLibraryUiState(
    val items: List<MindfulnessLibraryItem> = emptyList(),
    val filteredItems: List<MindfulnessLibraryItem> = emptyList(),
    val availableCategories: List<String> = MindfulnessLibraryCatalog.DEFAULT_CATEGORIES,
    val selectedType: MindfulnessMediaType? = null,
    val selectedCategory: String = MindfulnessLibraryCatalog.CATEGORY_ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val audioCount: Int = 0,
    val videoCount: Int = 0,
    val imageCount: Int = 0,
    val articleCount: Int = 0,
    val guideCount: Int = 0
) {
    val hasActiveFilters: Boolean
        get() = selectedType != null ||
            selectedCategory != MindfulnessLibraryCatalog.CATEGORY_ALL ||
            searchQuery.isNotBlank()
}

object MindfulnessLibraryCatalog {
    const val CATEGORY_ALL = "All Practices"

    val DEFAULT_CATEGORIES: List<String> = listOf(
        CATEGORY_ALL,
        "Guided Deep Relaxation",
        "Guided Meditation",
        "Guided Shavasana",
        "Sleep & Yoga Nidra",
        "Sound & Chanting",
        "Breath & Stillness"
    )

    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun formatDateLabel(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0L) return ""
        return runCatching {
            Instant.ofEpochSecond(epochSeconds)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(dateFormatter)
        }.getOrDefault("")
    }

    fun fromEntity(entity: MindfulnessMaterialEntity): MindfulnessLibraryItem {
        val tsSeconds = entity.createdAt?.seconds ?: entity.updatedAt?.seconds ?: 0L
        return MindfulnessLibraryItem(
            id = entity.id,
            title = entity.title.ifBlank { "Mindfulness Session" },
            subtitle = entity.subtitle,
            description = entity.description,
            guidanceScript = entity.guidanceScript,
            category = entity.category.ifBlank { "Guided Meditation" },
            mediaType = MindfulnessMediaType.fromWire(entity.mediaType),
            mediaUrl = entity.mediaUrl,
            thumbnailUrl = entity.thumbnailUrl,
            durationLabel = entity.durationLabel,
            instructor = entity.instructor,
            postureCue = entity.postureCue,
            sanskritTag = entity.sanskritTag,
            level = entity.level,
            sourceKind = entity.sourceKind,
            uploadedDateLabel = formatDateLabel(tsSeconds),
            createdAtSeconds = tsSeconds
        )
    }
}
