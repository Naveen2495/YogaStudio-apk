package com.samyukthayoga.studio.ui.screens.studymaterials

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class StudyMaterialCatalogTest {

    private val sampleItems = listOf(
        StudyMaterialItem(
            id = "1",
            title = "Sun Salutation Alignment",
            description = "Step-by-step posture alignment sequence",
            category = "Asana Alignment",
            mediaType = StudyMediaType.VIDEO,
            mediaUrl = "https://cdn.example.com/surya-namaskar.mp4",
            durationLabel = "12 min",
            sourceKind = StudySourceKind.CLOUD_LINK,
            createdAtEpochMs = 1_700_000_000_000L,
            dateDisplay = "14 Nov 2023"
        ),
        StudyMaterialItem(
            id = "2",
            title = "Nadi Shodhana Chart",
            description = "Alternate nostril breathing finger mudra guide",
            category = "Pranayama & Breath",
            mediaType = StudyMediaType.IMAGE,
            mediaUrl = "file:///data/user/0/app/files/study_materials/nadi.jpg",
            durationLabel = "",
            sourceKind = StudySourceKind.DEVICE_UPLOAD,
            createdAtEpochMs = 1_700_100_000_000L,
            dateDisplay = "15 Nov 2023"
        ),
        StudyMaterialItem(
            id = "3",
            title = "Pranayama Workshop Talk",
            description = "Recorded lecture on breath retention",
            category = "Pranayama & Breath",
            mediaType = StudyMediaType.VIDEO,
            mediaUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            durationLabel = "18 min",
            sourceKind = StudySourceKind.CLOUD_LINK,
            createdAtEpochMs = 1_700_200_000_000L,
            dateDisplay = "17 Nov 2023"
        )
    )

    @Test
    fun filterItems_filtersByMediaTypeCategoryAndQuery() {
        assertThat(
            StudyMaterialCatalog.filterItems(
                items = sampleItems,
                mediaType = StudyMediaType.VIDEO,
                category = StudyMaterialCatalog.CATEGORY_ALL,
                query = ""
            ).map { it.id }
        ).containsExactly("1", "3").inOrder()

        assertThat(
            StudyMaterialCatalog.filterItems(
                items = sampleItems,
                mediaType = null,
                category = "Pranayama & Breath",
                query = ""
            ).map { it.id }
        ).containsExactly("2", "3").inOrder()

        assertThat(
            StudyMaterialCatalog.filterItems(
                items = sampleItems,
                mediaType = StudyMediaType.IMAGE,
                category = "Pranayama & Breath",
                query = "mudra"
            ).map { it.id }
        ).containsExactly("2")
    }

    @Test
    fun webVideoDetectionAndUrlValidation_workAsExpected() {
        assertThat(sampleItems[0].isWebVideoPage).isFalse() // Direct .mp4 streams in ExoPlayer
        assertThat(sampleItems[1].isWebVideoPage).isFalse() // Image
        assertThat(sampleItems[2].isWebVideoPage).isTrue()  // YouTube page opens in browser

        assertThat(StudyMaterialCatalog.validateHttpsUrl("")).isNull()
        assertThat(StudyMaterialCatalog.validateHttpsUrl("https://samyukthayoga.com/video.mp4")).isNull()
        assertThat(StudyMaterialCatalog.validateHttpsUrl("ftp://bad.example.com")).isNotNull()
        assertThat(StudyMaterialCatalog.validateHttpsUrl("not-a-url")).isNotNull()
    }

    @Test
    fun articleAndImageTypes_parseFilterAndExposeCoverPreview() {
        assertThat(StudyMediaType.fromRaw("ARTICLE")).isEqualTo(StudyMediaType.ARTICLE)
        assertThat(StudyMediaType.fromRaw("pdf")).isEqualTo(StudyMediaType.ARTICLE)
        assertThat(StudyMediaType.fromRaw("IMAGE")).isEqualTo(StudyMediaType.IMAGE)

        val articleItem = StudyMaterialItem(
            id = "art-1",
            title = "Ashtanga Eight Limbs Guide",
            description = "Deep dive into Yama and Niyama.",
            category = "Philosophy & Texts",
            mediaType = StudyMediaType.ARTICLE,
            mediaUrl = "https://cdn.example.com/ashtanga.pdf",
            thumbnailUrl = "https://cdn.example.com/ashtanga-cover.jpg",
            durationLabel = "8 min read",
            sourceKind = StudySourceKind.CLOUD_LINK,
            createdAtEpochMs = 1_700_300_000_000L,
            dateDisplay = "18 Nov 2023"
        )
        assertThat(articleItem.previewImageUrl).isEqualTo("https://cdn.example.com/ashtanga-cover.jpg")
        assertThat(
            StudyMaterialCatalog.filterItems(
                items = sampleItems + articleItem,
                mediaType = StudyMediaType.ARTICLE,
                category = StudyMaterialCatalog.CATEGORY_ALL,
                query = "ashtanga"
            ).map { it.id }
        ).containsExactly("art-1")
    }
}
