package com.samyukthayoga.studio.ui.components

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class InAppMediaUrlUtilsTest {

    @Test
    fun classifyAndConvertEmbeds_workForYouTubeVimeoSoundCloudSpotifyAndDrive() {
        val ytUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertThat(InAppMediaUrlUtils.classify(ytUrl, "VIDEO")).isEqualTo(ResolvedMediaSource.EMBED_YOUTUBE)
        assertThat(InAppMediaUrlUtils.toEmbedUrl(ytUrl))
            .isEqualTo("https://www.youtube.com/embed/dQw4w9WgXcQ?playsinline=1&rel=0&modestbranding=1")

        val ytShort = "https://youtu.be/abc123XYZ00"
        assertThat(InAppMediaUrlUtils.toEmbedUrl(ytShort))
            .isEqualTo("https://www.youtube.com/embed/abc123XYZ00?playsinline=1&rel=0&modestbranding=1")

        val vimeo = "https://vimeo.com/76979871"
        assertThat(InAppMediaUrlUtils.classify(vimeo, "VIDEO")).isEqualTo(ResolvedMediaSource.EMBED_VIMEO)
        assertThat(InAppMediaUrlUtils.toEmbedUrl(vimeo))
            .isEqualTo("https://player.vimeo.com/video/76979871?dnt=1")

        val soundCloud = "https://soundcloud.com/samyuktha/morning-chant"
        assertThat(InAppMediaUrlUtils.classify(soundCloud, "AUDIO")).isEqualTo(ResolvedMediaSource.EMBED_SOUNDCLOUD)
        assertThat(InAppMediaUrlUtils.toEmbedUrl(soundCloud)).contains("https://w.soundcloud.com/player/?url=")

        val spotify = "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT?si=abc"
        assertThat(InAppMediaUrlUtils.classify(spotify, "AUDIO")).isEqualTo(ResolvedMediaSource.EMBED_SPOTIFY)
        assertThat(InAppMediaUrlUtils.toEmbedUrl(spotify))
            .isEqualTo("https://open.spotify.com/embed/track/4cOdK2wGLETKBW3PvgPWqT?utm_source=generator")

        val driveFile = "https://drive.google.com/file/d/1A2B3C4D5E6F7G8H/view?usp=sharing"
        assertThat(InAppMediaUrlUtils.classify(driveFile, "ARTICLE")).isEqualTo(ResolvedMediaSource.EMBED_GOOGLE_DRIVE)
        assertThat(InAppMediaUrlUtils.toEmbedUrl(driveFile))
            .isEqualTo("https://drive.google.com/file/d/1A2B3C4D5E6F7G8H/preview")

        val docsUrl = "https://docs.google.com/document/d/1A2B3C4D5E6F7G8H/edit"
        assertThat(InAppMediaUrlUtils.classify(docsUrl, "ARTICLE")).isEqualTo(ResolvedMediaSource.EMBED_GOOGLE_DRIVE)
        assertThat(InAppMediaUrlUtils.toEmbedUrl(docsUrl))
            .isEqualTo("https://docs.google.com/document/d/1A2B3C4D5E6F7G8H/preview")
    }

    @Test
    fun classify_detectsDirectAudioVideoPdfImageAndBlocksUnsafeSchemes() {
        assertThat(InAppMediaUrlUtils.classify("https://cdn.example.com/breath.mp3", "AUDIO"))
            .isEqualTo(ResolvedMediaSource.DIRECT_AUDIO)
        assertThat(InAppMediaUrlUtils.classify("https://cdn.example.com/asana.mp4", "VIDEO"))
            .isEqualTo(ResolvedMediaSource.DIRECT_VIDEO)
        assertThat(InAppMediaUrlUtils.classify("https://cdn.example.com/manual.pdf?token=1", "ARTICLE"))
            .isEqualTo(ResolvedMediaSource.PDF_DOCUMENT)
        assertThat(InAppMediaUrlUtils.classify("https://cdn.example.com/chart.png", "IMAGE"))
            .isEqualTo(ResolvedMediaSource.IMAGE)

        assertThat(InAppMediaUrlUtils.isSafeWebNavigation("intent://watch#Intent;end", "https://www.youtube.com/embed/abc"))
            .isFalse()
        assertThat(InAppMediaUrlUtils.isSafeWebNavigation("vnd.youtube://abc", "https://www.youtube.com/embed/abc"))
            .isFalse()
        assertThat(InAppMediaUrlUtils.isSafeWebNavigation("https://open.spotify.com/embed/track/123", "https://open.spotify.com/embed/track/123"))
            .isTrue()
        assertThat(InAppMediaUrlUtils.isSafeWebNavigation("https://evil.example.org/phish", "https://www.youtube.com/embed/abc"))
            .isFalse()
    }

    @Test
    fun classify_decodesFirebaseStoragePathsDataUrisAndVimeoHash() {
        val fbVideo = "https://firebasestorage.googleapis.com/v0/b/demo.appspot.com/o/study%2Fasana%2Fflow.mp4?alt=media&token=123"
        assertThat(InAppMediaUrlUtils.classify(fbVideo, "")).isEqualTo(ResolvedMediaSource.DIRECT_VIDEO)

        val fbPdf = "https://firebasestorage.googleapis.com/v0/b/demo.appspot.com/o/study%2Fguide.pdf?alt=media"
        assertThat(InAppMediaUrlUtils.classify(fbPdf, "")).isEqualTo(ResolvedMediaSource.PDF_DOCUMENT)

        val fbAudio = "https://firebasestorage.googleapis.com/v0/b/demo.appspot.com/o/audio%2Fom%20chant.m4a?alt=media"
        assertThat(InAppMediaUrlUtils.classify(fbAudio, "")).isEqualTo(ResolvedMediaSource.DIRECT_AUDIO)

        assertThat(InAppMediaUrlUtils.classify("data:application/pdf;base64,JVBERi0=", ""))
            .isEqualTo(ResolvedMediaSource.PDF_DOCUMENT)
        assertThat(InAppMediaUrlUtils.classify("data:audio/mpeg;base64,SUQz", ""))
            .isEqualTo(ResolvedMediaSource.DIRECT_AUDIO)
        assertThat(InAppMediaUrlUtils.classify("data:video/mp4;base64,AAAA", ""))
            .isEqualTo(ResolvedMediaSource.DIRECT_VIDEO)

        val unlistedVimeo = "https://vimeo.com/76979871/abcdef1234"
        assertThat(InAppMediaUrlUtils.toEmbedUrl(unlistedVimeo))
            .isEqualTo("https://player.vimeo.com/video/76979871?h=abcdef1234&dnt=1")

        val driveUserContent = "https://drive.usercontent.google.com/download?id=1A2B3C4D5E6F7G8H&export=download"
        assertThat(InAppMediaUrlUtils.classify(driveUserContent, "ARTICLE"))
            .isEqualTo(ResolvedMediaSource.EMBED_GOOGLE_DRIVE)
        assertThat(InAppMediaUrlUtils.toEmbedUrl(driveUserContent))
            .isEqualTo("https://drive.google.com/file/d/1A2B3C4D5E6F7G8H/preview")
    }

    @Test
    fun coverImageNormalization_supportsDriveThumbnailDropboxAndFirebaseStorage() {
        val driveCover = "https://drive.google.com/file/d/1A2B3C4D5E6F7G8H/view?usp=sharing"
        assertThat(com.samyukthayoga.studio.data.util.MemberPhotoUtils.normalizePhotoSource(driveCover))
            .isEqualTo("https://drive.google.com/thumbnail?id=1A2B3C4D5E6F7G8H&sz=w1200")
        assertThat(com.samyukthayoga.studio.data.util.MemberPhotoUtils.normalizeGeneralMediaSource(driveCover, isImageMedia = false))
            .isEqualTo(driveCover)

        val dropboxCover = "https://www.dropbox.com/s/abc123/cover.jpg?dl=0"
        assertThat(com.samyukthayoga.studio.data.util.MemberPhotoUtils.normalizePhotoSource(dropboxCover))
            .isEqualTo("https://www.dropbox.com/s/abc123/cover.jpg?raw=1")

        val gsCover = "gs://demo-bucket.appspot.com/covers/yoga flow.png"
        assertThat(com.samyukthayoga.studio.data.util.MemberPhotoUtils.normalizePhotoSource(gsCover))
            .isEqualTo("https://firebasestorage.googleapis.com/v0/b/demo-bucket.appspot.com/o/covers%2Fyoga%20flow.png?alt=media")
    }
}
