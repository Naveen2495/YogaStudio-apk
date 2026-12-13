package com.samyukthayoga.studio.ui.screens.studymaterials

import androidx.compose.runtime.Immutable
import com.samyukthayoga.studio.data.model.StudyMaterialEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class StudyMediaType(
    val wireValue: String,
    val badgeLabel: String,
    val pluralLabel: String,
    val ctaLabel: String
) {
    VIDEO("VIDEO", "VIDEO", "Videos", "Watch Video"),
    IMAGE("IMAGE", "IMAGE", "Images", "View Image"),
    AUDIO("AUDIO", "AUDIO", "Audio Tracks", "Listen Track"),
    ARTICLE("ARTICLE", "ARTICLE", "Articles & PDFs", "Read Article"),
    GUIDE("GUIDE", "GUIDE", "Study Guides", "Read Guide");

    companion object {
        fun fromRaw(raw: String): StudyMediaType {
            return when (raw.trim().uppercase(Locale.US)) {
                "VIDEO", "MP4", "YOUTUBE", "VIMEO", "CLIP" -> VIDEO
                "IMAGE", "PHOTO", "VISUAL", "CHART", "INFOGRAPHIC", "POSTER" -> IMAGE
                "AUDIO", "SOUND", "VOICE", "TRACK", "MP3", "SOUNDCLOUD", "SPOTIFY" -> AUDIO
                "ARTICLE", "PDF", "DOC", "DOCUMENT", "READING", "ESSAY", "BLOG", "HANDOUT" -> ARTICLE
                "GUIDE", "SCRIPT", "TEXT", "READ", "NOTES" -> GUIDE
                else -> VIDEO
            }
        }
    }
}

enum class StudySourceKind {
    CLOUD_LINK,
    DEVICE_UPLOAD
}

@Immutable
data class StudyMaterialItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val description: String,
    val category: String,
    val mediaType: StudyMediaType,
    val mediaUrl: String,
    val thumbnailUrl: String = "",
    val durationLabel: String,
    val level: String = "",
    val author: String = "",
    val branchId: String = "",
    val sourceKind: StudySourceKind,
    val createdAtEpochMs: Long,
    val dateDisplay: String
) {
    val previewImageUrl: String
        get() = when {
            thumbnailUrl.isNotBlank() -> thumbnailUrl
            mediaType == StudyMediaType.IMAGE && mediaUrl.isNotBlank() -> mediaUrl
            else -> ""
        }
    val isWebVideoPage: Boolean
        get() {
            if (mediaType != StudyMediaType.VIDEO) return false
            val lower = mediaUrl.lowercase(Locale.US)
            if (lower.startsWith("file://") || lower.startsWith("content://")) return false
            if (lower.contains("youtube.com") || lower.contains("youtu.be") || lower.contains("vimeo.com") || lower.contains("drive.google.com") || lower.contains("instagram.com")) {
                return true
            }
            val pathPart = lower.substringBefore("?").substringBefore("#")
            val directExts = listOf(".mp4", ".webm", ".mkv", ".mov", ".m4v", ".3gp", ".m3u8")
            return directExts.none { pathPart.endsWith(it) }
        }

    val isWebAudioPage: Boolean
        get() {
            if (mediaType != StudyMediaType.AUDIO) return false
            val lower = mediaUrl.lowercase(Locale.US)
            return lower.contains("spotify.com") ||
                lower.contains("soundcloud.com") ||
                lower.contains("youtube.com") ||
                lower.contains("youtu.be") ||
                lower.contains("drive.google.com") ||
                lower.contains("music.apple.com")
        }

    val readableBody: String
        get() = description.ifBlank { subtitle }.ifBlank { title }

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
            append(level)
            append(' ')
            append(author)
            append(' ')
            append(mediaType.badgeLabel)
            append(' ')
            append(durationLabel)
        }.lowercase(Locale.US)
}

@Immutable
data class StudyMaterialsUiState(
    val allItems: List<StudyMaterialItem> = emptyList(),
    val filteredItems: List<StudyMaterialItem> = emptyList(),
    val availableCategories: List<String> = listOf(StudyMaterialCatalog.CATEGORY_ALL) + StudyMaterialCatalog.TOPIC_CATEGORIES,
    val videoCount: Int = 0,
    val imageCount: Int = 0,
    val audioCount: Int = 0,
    val articleCount: Int = 0,
    val guideCount: Int = 0,
    val selectedTypeFilter: StudyMediaType? = null,
    val selectedCategory: String = StudyMaterialCatalog.CATEGORY_ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val hasActiveFilters: Boolean
        get() = selectedTypeFilter != null ||
            selectedCategory != StudyMaterialCatalog.CATEGORY_ALL ||
            searchQuery.isNotBlank()
}

object StudyMaterialCatalog {
    const val CATEGORY_ALL = "All Topics"

    val TOPIC_CATEGORIES: List<String> = listOf(
        "Asana Alignment",
        "Pranayama & Breath",
        "Anatomy & Mobility",
        "Meditation & Relaxation",
        "Philosophy & Texts"
    )

    private val DATE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun formatEpochMs(epochMs: Long): String {
        if (epochMs <= 0L) return "Recent"
        return runCatching {
            Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate().format(DATE_FORMATTER)
        }.getOrDefault("Recent")
    }

    fun fromFirestoreEntity(entity: StudyMaterialEntity): StudyMaterialItem {
        val epochMs = entity.createdAt?.toDate()?.time
            ?: entity.updatedAt?.toDate()?.time
            ?: 0L
        return StudyMaterialItem(
            id = entity.id,
            title = entity.title.ifBlank { "Study Material" },
            subtitle = entity.subtitle,
            description = entity.description,
            category = entity.category.ifBlank { TOPIC_CATEGORIES.first() },
            mediaType = StudyMediaType.fromRaw(entity.mediaType),
            mediaUrl = entity.mediaUrl,
            thumbnailUrl = entity.thumbnailUrl,
            durationLabel = entity.durationLabel,
            level = entity.level,
            author = entity.author,
            branchId = entity.branchId,
            sourceKind = if (entity.sourceKind == "DEVICE_UPLOAD") {
                StudySourceKind.DEVICE_UPLOAD
            } else {
                StudySourceKind.CLOUD_LINK
            },
            createdAtEpochMs = epochMs,
            dateDisplay = formatEpochMs(epochMs)
        )
    }

    fun filterItems(
        items: List<StudyMaterialItem>,
        mediaType: StudyMediaType?,
        category: String,
        query: String
    ): List<StudyMaterialItem> {
        val trimmedQuery = query.trim().lowercase(Locale.US)
        return items.filter { item ->
            val typeMatch = mediaType == null || item.mediaType == mediaType
            val catMatch = category == CATEGORY_ALL || item.category.equals(category, ignoreCase = true)
            val queryMatch = trimmedQuery.isEmpty() || item.searchableText.contains(trimmedQuery)
            typeMatch && catMatch && queryMatch
        }
    }

    fun validateHttpsUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.US)
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
            return "Please enter a valid web link starting with https:// or http://"
        }
        return null
    }
}
