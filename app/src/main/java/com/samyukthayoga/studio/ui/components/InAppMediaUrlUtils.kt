package com.samyukthayoga.studio.ui.components

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class ResolvedMediaSource {
    EMPTY,
    DIRECT_AUDIO,
    DIRECT_VIDEO,
    EMBED_YOUTUBE,
    EMBED_VIMEO,
    EMBED_SOUNDCLOUD,
    EMBED_SPOTIFY,
    EMBED_GOOGLE_DRIVE,
    PDF_DOCUMENT,
    IMAGE,
    WEB_ARTICLE
}

object InAppMediaUrlUtils {

    private val DIRECT_AUDIO_EXTS = listOf(".mp3", ".m4a", ".wav", ".ogg", ".aac", ".flac", ".opus", ".weba")
    private val DIRECT_VIDEO_EXTS = listOf(".mp4", ".webm", ".mkv", ".mov", ".m4v", ".3gp", ".m3u8")
    private val IMAGE_EXTS = listOf(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp", ".heic", ".svg")

    private val ALLOWED_EMBED_HOST_SUFFIXES = listOf(
        "youtube.com",
        "youtube-nocookie.com",
        "youtu.be",
        "ytimg.com",
        "googlevideo.com",
        "ggpht.com",
        "vimeo.com",
        "vimeocdn.com",
        "soundcloud.com",
        "sndcdn.com",
        "spotify.com",
        "spotifycdn.com",
        "scdn.co",
        "drive.google.com",
        "docs.google.com",
        "drive.usercontent.google.com",
        "googleusercontent.com",
        "gstatic.com",
        "googleapis.com",
        "google.com",
        "akamaized.net",
        "cloudfront.net"
    )

    fun classify(url: String, hintType: String = ""): ResolvedMediaSource {
        val clean = url.trim()
        if (clean.isBlank()) return ResolvedMediaSource.EMPTY

        val lower = clean.lowercase(Locale.ENGLISH)
        val rawPathPart = lower.substringBefore("?").substringBefore("#")
        val decodedPathPart = runCatching {
            URLDecoder.decode(rawPathPart, StandardCharsets.UTF_8.name()).lowercase(Locale.ENGLISH)
        }.getOrDefault(rawPathPart)
        val hint = hintType.trim().uppercase(Locale.ENGLISH)

        if (lower.startsWith("data:image/")) return ResolvedMediaSource.IMAGE
        if (lower.startsWith("data:application/pdf")) return ResolvedMediaSource.PDF_DOCUMENT
        if (lower.startsWith("data:audio/")) return ResolvedMediaSource.DIRECT_AUDIO
        if (lower.startsWith("data:video/")) return ResolvedMediaSource.DIRECT_VIDEO

        if (IMAGE_EXTS.any { rawPathPart.endsWith(it) || decodedPathPart.endsWith(it) }) {
            return ResolvedMediaSource.IMAGE
        }

        if (isYouTubeUrl(clean)) return ResolvedMediaSource.EMBED_YOUTUBE
        if (isVimeoUrl(clean)) return ResolvedMediaSource.EMBED_VIMEO
        if (isSoundCloudUrl(clean)) return ResolvedMediaSource.EMBED_SOUNDCLOUD
        if (isSpotifyUrl(clean)) return ResolvedMediaSource.EMBED_SPOTIFY
        if (isGoogleDriveUrl(clean)) return ResolvedMediaSource.EMBED_GOOGLE_DRIVE

        if (isPdfUrl(clean)) return ResolvedMediaSource.PDF_DOCUMENT

        if (DIRECT_AUDIO_EXTS.any { rawPathPart.endsWith(it) || decodedPathPart.endsWith(it) }) {
            return ResolvedMediaSource.DIRECT_AUDIO
        }
        if (DIRECT_VIDEO_EXTS.any { rawPathPart.endsWith(it) || decodedPathPart.endsWith(it) }) {
            return ResolvedMediaSource.DIRECT_VIDEO
        }

        if (lower.startsWith("file://") || lower.startsWith("content://")) {
            return when (hint) {
                "AUDIO" -> ResolvedMediaSource.DIRECT_AUDIO
                "VIDEO" -> ResolvedMediaSource.DIRECT_VIDEO
                "IMAGE" -> ResolvedMediaSource.IMAGE
                "ARTICLE", "PDF" -> ResolvedMediaSource.PDF_DOCUMENT
                else -> ResolvedMediaSource.DIRECT_VIDEO
            }
        }

        return when (hint) {
            "AUDIO" -> ResolvedMediaSource.DIRECT_AUDIO
            "VIDEO" -> ResolvedMediaSource.DIRECT_VIDEO
            "IMAGE" -> ResolvedMediaSource.IMAGE
            "ARTICLE", "GUIDE" -> ResolvedMediaSource.WEB_ARTICLE
            else -> ResolvedMediaSource.WEB_ARTICLE
        }
    }

    fun isYouTubeUrl(url: String): Boolean {
        val host = extractHost(url)
        return host == "youtu.be" ||
            host == "youtube.com" ||
            host.endsWith(".youtube.com") ||
            host == "youtube-nocookie.com" ||
            host.endsWith(".youtube-nocookie.com")
    }

    fun isVimeoUrl(url: String): Boolean {
        val host = extractHost(url)
        return host == "vimeo.com" || host.endsWith(".vimeo.com")
    }

    fun isSoundCloudUrl(url: String): Boolean {
        val host = extractHost(url)
        return host == "soundcloud.com" || host.endsWith(".soundcloud.com")
    }

    fun isSpotifyUrl(url: String): Boolean {
        val host = extractHost(url)
        return host == "spotify.com" || host.endsWith(".spotify.com")
    }

    fun isGoogleDriveUrl(url: String): Boolean {
        val host = extractHost(url)
        return host == "drive.google.com" ||
            host == "docs.google.com" ||
            host == "drive.usercontent.google.com"
    }

    fun isPdfUrl(url: String): Boolean {
        val lower = url.trim().lowercase(Locale.ENGLISH)
        if (lower.startsWith("data:application/pdf")) return true
        val rawPath = lower.substringBefore("?").substringBefore("#")
        val decodedPath = runCatching {
            URLDecoder.decode(rawPath, StandardCharsets.UTF_8.name()).lowercase(Locale.ENGLISH)
        }.getOrDefault(rawPath)
        if (rawPath.endsWith(".pdf") || decodedPath.endsWith(".pdf")) return true
        if (lower.contains(".pdf?") || lower.contains(".pdf#")) return true
        return false
    }

    fun isEmbedSource(source: ResolvedMediaSource): Boolean {
        return source == ResolvedMediaSource.EMBED_YOUTUBE ||
            source == ResolvedMediaSource.EMBED_VIMEO ||
            source == ResolvedMediaSource.EMBED_SOUNDCLOUD ||
            source == ResolvedMediaSource.EMBED_SPOTIFY ||
            source == ResolvedMediaSource.EMBED_GOOGLE_DRIVE
    }

    fun toEmbedUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return ""

        if (isYouTubeUrl(clean)) {
            return buildYouTubeEmbedUrl(clean) ?: clean
        }
        if (isVimeoUrl(clean)) {
            return buildVimeoEmbedUrl(clean) ?: clean
        }
        if (isSoundCloudUrl(clean)) {
            if (clean.lowercase(Locale.ENGLISH).contains("w.soundcloud.com/player")) {
                return clean
            }
            val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
            return "https://w.soundcloud.com/player/?url=$encoded&color=%231B3B36&auto_play=false&hide_related=true&show_comments=false&show_user=true&show_reposts=false&show_teaser=false&visual=true"
        }
        if (isSpotifyUrl(clean)) {
            return buildSpotifyEmbedUrl(clean) ?: clean
        }
        if (isGoogleDriveUrl(clean)) {
            return buildGoogleDrivePreviewUrl(clean) ?: clean
        }
        return clean
    }

    fun extractYouTubeId(url: String): String? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.ENGLISH).orEmpty()
        val pathSegments = uri.path.orEmpty().trim('/').split('/').filter { it.isNotBlank() }

        if (host == "youtu.be" && pathSegments.isNotEmpty()) {
            return sanitizeId(pathSegments.first())
        }

        val queryParams = parseQueryParams(uri.rawQuery)
        queryParams["v"]?.let { v ->
            sanitizeId(v)?.let { return it }
        }

        if (pathSegments.size >= 2) {
            val prefix = pathSegments[0].lowercase(Locale.ENGLISH)
            if (prefix in listOf("embed", "shorts", "live", "v")) {
                return sanitizeId(pathSegments[1])
            }
        }
        return null
    }

    private fun buildYouTubeEmbedUrl(url: String): String? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        val queryParams = parseQueryParams(uri.rawQuery)
        val videoId = extractYouTubeId(url)
        val listId = queryParams["list"]?.takeIf { it.isNotBlank() }
        return when {
            videoId != null -> "https://www.youtube.com/embed/$videoId?playsinline=1&rel=0&modestbranding=1"
            listId != null -> "https://www.youtube.com/embed/videoseries?list=$listId&playsinline=1&rel=0"
            else -> null
        }
    }

    private fun buildVimeoEmbedUrl(url: String): String? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        val segments = uri.path.orEmpty().trim('/').split('/').filter { it.isNotBlank() }
        val numericIdx = segments.indexOfLast { seg -> seg.all { it.isDigit() } }
        if (numericIdx < 0) return null
        val numericId = segments[numericIdx]
        val hashSegment = segments.getOrNull(numericIdx + 1)
            ?.takeIf { it.length >= 6 && it.all { ch -> ch.isLetterOrDigit() } }
            ?: parseQueryParams(uri.rawQuery)["h"]
        return if (!hashSegment.isNullOrBlank()) {
            "https://player.vimeo.com/video/$numericId?h=$hashSegment&dnt=1"
        } else {
            "https://player.vimeo.com/video/$numericId?dnt=1"
        }
    }

    private fun buildSpotifyEmbedUrl(url: String): String? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        val rawSegments = uri.path.orEmpty().trim('/').split('/').filter { it.isNotBlank() }
        val segments = rawSegments.dropWhile { it.startsWith("intl-", ignoreCase = true) }
        if (segments.isEmpty()) return null
        if (segments.first().equals("embed", ignoreCase = true)) {
            return url
        }
        if (segments.size >= 2) {
            val kind = segments[0].lowercase(Locale.ENGLISH)
            val id = sanitizeId(segments[1]) ?: return null
            if (kind in listOf("track", "album", "playlist", "episode", "show", "artist")) {
                return "https://open.spotify.com/embed/$kind/$id?utm_source=generator"
            }
        }
        return null
    }

    private fun buildGoogleDrivePreviewUrl(url: String): String? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.ENGLISH).orEmpty()
        val path = uri.path.orEmpty()
        val segments = path.trim('/').split('/').filter { it.isNotBlank() }
        val query = parseQueryParams(uri.rawQuery)

        if (host == "docs.google.com") {
            val dIndex = segments.indexOf("d")
            if (dIndex > 0 && dIndex + 1 < segments.size) {
                val docKind = segments[dIndex - 1]
                val docId = sanitizeDriveId(segments[dIndex + 1]) ?: return null
                return "https://docs.google.com/$docKind/d/$docId/preview"
            }
        }

        if (host == "drive.google.com" || host == "drive.usercontent.google.com") {
            val foldersIdx = segments.indexOf("folders")
            if (foldersIdx >= 0 && foldersIdx + 1 < segments.size) {
                val folderId = sanitizeDriveId(segments[foldersIdx + 1]) ?: return null
                return "https://drive.google.com/embeddedfolderview?id=$folderId#list"
            }
            val dIdx = segments.indexOf("d")
            if (dIdx >= 0 && dIdx + 1 < segments.size) {
                val fileId = sanitizeDriveId(segments[dIdx + 1]) ?: return null
                return "https://drive.google.com/file/d/$fileId/preview"
            }
            query["id"]?.let { qId ->
                sanitizeDriveId(qId)?.let { fileId ->
                    return "https://drive.google.com/file/d/$fileId/preview"
                }
            }
        }
        return null
    }

    fun isSafeWebNavigation(targetUrl: String, initialRootUrl: String): Boolean {
        val clean = targetUrl.trim()
        val lower = clean.lowercase(Locale.ENGLISH)
        if (lower == "about:blank" || lower.startsWith("blob:")) return true
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
            return false
        }
        val targetHost = extractHost(clean)
        if (targetHost.isBlank()) return false

        val rootHost = extractHost(initialRootUrl)
        if (rootHost.isNotBlank() && (targetHost == rootHost || targetHost.endsWith(".$rootHost") || rootHost.endsWith(".$targetHost"))) {
            return true
        }
        return ALLOWED_EMBED_HOST_SUFFIXES.any { suffix ->
            targetHost == suffix || targetHost.endsWith(".$suffix")
        }
    }

    private fun extractHost(url: String): String {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return ""
        return uri.host?.lowercase(Locale.ENGLISH)?.removePrefix("www.").orEmpty()
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val out = linkedMapOf<String, String>()
        for (pair in rawQuery.split('&')) {
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = pair.substring(0, idx)
                val v = pair.substring(idx + 1)
                out[k] = v
            }
        }
        return out
    }

    private fun sanitizeId(raw: String): String? {
        val cleaned = raw.trim().takeWhile { it.isLetterOrDigit() || it == '_' || it == '-' }
        return cleaned.takeIf { it.isNotBlank() }
    }

    private fun sanitizeDriveId(raw: String): String? {
        val cleaned = raw.trim().takeWhile { it.isLetterOrDigit() || it == '_' || it == '-' }
        return cleaned.takeIf { it.length >= 6 }
    }
}
